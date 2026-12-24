package evoleq.toolkit.serialization.graph.typed

internal object Direct : Reader {
    override fun readNoteOnLabel(c: Context, id: String): Reading<NoteOnLabel> {
        val label = when (val comment = c.row(id, Step.COMMENT, Kind.COMMENT)) {
            is Rejected -> return comment
            is Read -> comment.value.refs[0]
        }
        val owner = when (val subject = c.row(label, Step.SUBJECT, Kind.LABEL)) {
            is Rejected -> return subject
            is Read -> subject.value.refs[0]
        }
        return when (val arrow = c.rowWithReferences(owner, Step.OWNER, Kind.ARROW)) {
            is Rejected -> arrow
            is Read -> {
                val (source, target) = arrow.value.refs
                Read(NoteOnLabel(id, label, Arrow(owner, source, target)))
            }
        }
    }

    override fun readReply(c: Context, id: String): Reading<ReplyOnLabel> {
        val note = when (val reply = c.row(id, Step.REPLY, Kind.COMMENT)) {
            is Rejected -> return reply
            is Read -> reply.value.refs[0]
        }
        return when (val result = readNoteOnLabel(c, note)) {
            is Rejected -> result
            is Read -> Read(ReplyOnLabel(id, result.value))
        }
    }

    override fun readInspectedSupply(c: Context, id: String): Reading<InspectedSupply> {
        val pipe = when (val inspection = c.row(id, Step.INSPECTION, Kind.INSPECTION)) {
            is Rejected -> return inspection
            is Read -> inspection.value.refs[0]
        }
        return when (val supply = c.rowWithReferences(pipe, Step.SUPPLY, Kind.SUPPLY)) {
            is Rejected -> supply
            is Read -> {
                val (pump, tank) = supply.value.refs
                Read(InspectedSupply(id, Supply(pipe, pump, tank)))
            }
        }
    }
}
