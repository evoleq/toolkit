"""CI-only adaptation of the accepted four-fixture exchange prototype.

The operator owns committing/running the overlay. CI mutates only the separate
candidate checkout's test source. No publication or production edits occur.
Missing reports, skipped tests, wire differences and wrong hosts fail closed.
"""
from pathlib import Path
import hashlib
import json
import os
import platform
import re
import shutil
import subprocess
import xml.etree.ElementTree as ET

CANDIDATE = "3b237c60c532754d93c99cdd3a8c6030ab1d2074"
ROOT = Path.cwd()
PROBE = ROOT / "probe"
EVIDENCE = ROOT / "evidence"
MODULES = ("toolkit-graph", "toolkit-graph-json")
SOURCE = PROBE / MODULES[0] / "src/commonTest/kotlin/evoleq/toolkit/graph/ConsumerExamplesTest.kt"
DEST = PROBE / MODULES[1] / "src/commonTest/kotlin/evoleq/toolkit/graph/ExchangeProbe.kt"


def require(condition, detail):
    if not condition:
        raise RuntimeError(detail)


def git_head(directory):
    return subprocess.check_output(
        ["git", "-C", str(directory), "rev-parse", "HEAD"], text=True
    ).strip()


def generate(original, groups):
    # Keep the original consumer fixtures and assertions; add the prototype's
    # ordered duplicate-reference cycle as the fourth structural document.
    source = original.replace("import kotlin.test.Test", "import evoleq.toolkit.graph.json.*\nimport kotlin.test.Test")
    source = source.replace("class ConsumerExamplesTest", "class ExchangeProbe")
    start = source.index("    private fun graph(")
    end = source.index("    private fun readComment", start)
    received = "".join(
        "            listOf(" + ",".join('"""' + wire + '"""' for wire in group) + "),\n"
        for group in groups
    )
    return source[:start] + '''    @Test fun orderedCycle() {
        val cycle = graph(Element("a", listOf("b","b")),Element("b",listOf("a")))
        assertEquals(listOf("b","b"), cycle["a"])
    }
    private fun graph(vararg rows: Element): Snapshot {
        val expected = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows.toList())).value
        val wire = expected.encodeGraphJson()
        println("WIREBEGIN" + wire + "WIREEND")
        val exchanges: List<List<String>> = listOf(
''' + received + '''        )
        return exchanges.fold(expected) { _, received ->
            val incoming = received.single { it == wire }
            val decoded = assertIs<GraphJsonResult.Success<Snapshot>>(decodeGraphJson(incoming)).value
            assertEquals(expected, decoded)
            assertEquals(incoming, decoded.encodeGraphJson())
            decoded
        }
    }

''' + source[end:]


def simulator_device():
    # Inspect the selected Xcode installation; let Kotlin's standalone test task
    # manage execution instead of booting or creating a simulator ourselves.
    commands = {
        "xcode-version.txt": ["xcodebuild", "-version"],
        "xcode-path.txt": ["xcode-select", "-p"],
        "simulator-runtimes.json": ["xcrun", "simctl", "list", "runtimes", "--json"],
        "simulator-devices.json": ["xcrun", "simctl", "list", "devices", "available", "--json"],
    }
    outputs = {}
    for filename, command in commands.items():
        result = subprocess.run(command, capture_output=True, text=True)
        (EVIDENCE / filename).write_text(result.stdout, encoding="utf-8")
        (EVIDENCE / (filename + ".stderr")).write_text(result.stderr, encoding="utf-8")
        require(result.returncode == 0, f"Simulator metadata command failed: {command}")
        outputs[filename] = result.stdout
    runtimes = json.loads(outputs["simulator-runtimes.json"])["runtimes"]
    devices = json.loads(outputs["simulator-devices.json"])["devices"]
    available = [
        (runtime, device)
        for runtime in runtimes
        if runtime.get("isAvailable") is True
        and runtime["identifier"].startswith("com.apple.CoreSimulator.SimRuntime.iOS-")
        for device in devices.get(runtime["identifier"], [])
        if device.get("isAvailable") is True and device["name"].startswith("iPhone")
    ]
    require(available, "No installed available iPhone simulator with an available iOS runtime")
    runtime, device = sorted(available, key=lambda pair: (
        tuple(int(part) for part in pair[0]["version"].split(".")),
        pair[1]["name"], pair[1]["udid"],
    ))[-1]
    selection = {"runtime": runtime, "device": device}
    (EVIDENCE / "selected-simulator.json").write_text(json.dumps(selection, indent=2), encoding="utf-8")
    return device["udid"]


def run_stage(name, target, modules, exchange=False, device=None):
    stage = EVIDENCE / name
    stage.mkdir()
    # Remove stale output before every invocation, then preserve it before the
    # next invocation can overwrite it. Rerun tasks without build/config caches.
    for module in MODULES:
        for subdir in ("test-results", "reports/tests"):
            shutil.rmtree(PROBE / module / "build" / subdir, ignore_errors=True)
    tasks = []
    for module in modules:
        tasks.append(f":{module}:{target}")
        if device is not None:
            require(target in ("iosSimulatorArm64Test", "iosX64Test"),
                    "Simulator option on a non-simulator task")
            tasks.extend(["--device", device])
    executable = shutil.which("gradle.bat" if os.name == "nt" else "gradle")
    require(executable, "Gradle executable missing")
    # All arguments are fixed task/option tokens; no shell expressions or paths
    # are interpolated into a Windows command string.
    command = [executable, "--no-daemon", "--console=plain", "--info",
               "--max-workers=1", "--rerun-tasks", "--no-build-cache",
               "--no-configuration-cache", *tasks]
    (stage / "command.json").write_text(json.dumps(command[1:], indent=2), encoding="utf-8")
    with (stage / "gradle.log").open("w", encoding="utf-8") as log:
        try:
            result = subprocess.run(command, cwd=PROBE, stdout=log, stderr=subprocess.STDOUT, text=True)
        finally:
            for module in modules:
                for subdir in ("test-results", "reports/tests"):
                    source = PROBE / module / "build" / subdir
                    if source.exists():
                        shutil.copytree(source, stage / module / subdir)
    require(result.returncode == 0, f"{name}: Gradle exit {result.returncode}")
    probe_cases = []
    probe_xml = []
    counts = {}
    for module in modules:
        reports = list((stage / module / "test-results" / target).glob("*.xml"))
        require(reports, f"{name}: absent {module}:{target} XML")
        cases = []
        for report in reports:
            tree = ET.parse(report)
            current = list(tree.getroot().iter("testcase"))
            cases.extend(current)
            if any("ExchangeProbe" in case.get("classname", "") for case in current):
                probe_cases.extend(current)
                probe_xml.append("\n".join(tree.getroot().itertext()))
        require(cases, f"{name}: empty {module} suite")
        require(all(not any(case.find(tag) is not None for tag in ("skipped", "failure", "error"))
                    for case in cases), f"{name}: skipped/failed tests in {module}")
        counts[module] = len(cases)
    (stage / "executed-tests.json").write_text(json.dumps(counts, indent=2), encoding="utf-8")
    if not exchange:
        return None
    require(len(probe_cases) == 3, f"{name}: expected three executed ExchangeProbe tests")
    raw = "\n".join(probe_xml) + "\n" + (stage / "gradle.log").read_text(encoding="utf-8", errors="replace")
    rows = sorted(set(re.findall(r"WIREBEGIN(\{.*?\})WIREEND", raw)))
    require(len(rows) == 4, f"{name}: expected four actual wire outputs, got {len(rows)}")
    for wire in rows:
        document = json.loads(wire)
        require(document["version"] == 1, "Unexpected structural wire version")
    (stage / "wires.json").write_text(json.dumps(rows, indent=2), encoding="utf-8")
    return rows


def main():
    EVIDENCE.mkdir(exist_ok=False)
    target = os.environ["EXCHANGE_TARGET"]
    metadata = {"candidate": CANDIDATE, "overlay": os.environ["OVERLAY_SHA"],
                "target": target, "system": platform.system(), "machine": platform.machine(),
                "python": platform.python_version(), "status": "failed"}
    try:
        require(git_head(PROBE) == CANDIDATE, "Candidate checkout mismatch")
        require(git_head(ROOT / "overlay") == metadata["overlay"], "Overlay checkout mismatch")
        hosts = {"mingwX64Test": ("Windows", {"amd64", "x86_64"}),
                 "macosX64Test": ("Darwin", {"x86_64"}),
                 "iosX64Test": ("Darwin", {"x86_64"}),
                 "macosArm64Test": ("Darwin", {"arm64", "aarch64"}),
                 "iosSimulatorArm64Test": ("Darwin", {"arm64", "aarch64"})}
        system, machines = hosts[target]
        require(platform.system() == system and platform.machine().lower() in machines,
                "Actual host architecture cannot execute requested native target")
        if target in ("macosX64Test", "iosX64Test"):
            # Intel has no translation key; -i ignores an absent key. A
            # translated process reports 1 and must never count as Intel evidence.
            translated = subprocess.run(["sysctl", "-in", "sysctl.proc_translated"],
                                        capture_output=True, text=True, check=True)
            metadata["sysctl.proc_translated"] = translated.stdout.strip()
            require(metadata["sysctl.proc_translated"] in ("", "0"),
                    "Rosetta cannot provide native Intel evidence")
        device = simulator_device() if target in ("iosSimulatorArm64Test", "iosX64Test") else None
        if device is not None:
            metadata["simulator_device"] = device
        require(not DEST.exists(), "Probe would overwrite existing candidate source")
        original = SOURCE.read_text(encoding="utf-8")
        (EVIDENCE / "ConsumerExamplesTest.kt").write_text(original, encoding="utf-8")
        # Unmodified candidate suites first, then three real producer/consumer stages.
        run_stage("candidate-jvm", "jvmTest", MODULES)
        run_stage("candidate-native", target, MODULES, device=device)
        groups = []
        for name, runtime in (("jvm-emit", "jvmTest"), ("native-exchange", target), ("jvm-return", "jvmTest")):
            generated = generate(original, groups)
            DEST.write_text(generated, encoding="utf-8")
            (EVIDENCE / (name + ".kt")).write_text(generated, encoding="utf-8")
            wires = run_stage(name, runtime, ("toolkit-graph-json",), exchange=True,
                              device=device if runtime == target else None)
            if groups:
                require(wires == groups[0], f"{name}: wire bytes differ across runtimes")
            groups.append(wires)
        metadata["status"] = "passed"
    except Exception as error:
        metadata["error"] = str(error)
        raise
    finally:
        (EVIDENCE / "host.json").write_text(json.dumps(metadata, indent=2), encoding="utf-8")
        hashes = {str(path.relative_to(EVIDENCE)).replace(os.sep, "/"):
                  hashlib.sha256(path.read_bytes()).hexdigest()
                  for path in sorted(EVIDENCE.rglob("*")) if path.is_file()}
        (EVIDENCE / "sha256.json").write_text(json.dumps(hashes, indent=2), encoding="utf-8")


if __name__ == "__main__":
    main()
