plugins {
    kotlin("jvm") version "2.3.20"
    application
}

dependencies {
    implementation("com.github.evoleq.mathcat:toolkit-graph:v0.0.0-smoke")
    implementation("com.github.evoleq.mathcat:toolkit-graph-json:v0.0.0-smoke")
}

application { mainClass.set("smoke.ConsumerKt") }
