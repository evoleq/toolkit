package evoleq.toolkit.serialization.graph.typed

internal object Composed : Reader {
    override fun readNoteOnLabel(c: Context, id: String): Reading<NoteOnLabel> =
        readComment(c, id)
            .then { requireLabelSubject(c, it) }
            .then { resolveArrowOwner(c, it) }

    private data class Comment(val id: String, val subject: String)
    private data class LabelSubject(val note: String, val label: String, val owner: String)

    private fun readComment(c: Context, id: String, step: Step = Step.COMMENT): Reading<Comment> =
        c.row(id, step, Kind.COMMENT).then { Read(Comment(id, it.refs[0])) }

    private fun requireLabelSubject(c: Context, comment: Comment): Reading<LabelSubject> =
        c.row(comment.subject, Step.SUBJECT, Kind.LABEL).then {
            Read(LabelSubject(comment.id, comment.subject, it.refs[0]))
        }

    private fun resolveArrowOwner(c: Context, subject: LabelSubject): Reading<NoteOnLabel> =
        c.rowWithReferences(subject.owner, Step.OWNER, Kind.ARROW).then {
            val (source, target) = it.refs
            Read(NoteOnLabel(subject.note, subject.label, Arrow(subject.owner, source, target)))
        }

    override fun readReply(c: Context, id: String): Reading<ReplyOnLabel> =
        readComment(c, id, Step.REPLY).then { reply ->
            readNoteOnLabel(c, reply.subject).then { Read(ReplyOnLabel(reply.id, it)) }
        }

    override fun readInspectedSupply(c: Context, id: String): Reading<InspectedSupply> =
        readInspection(c, id).then { resolveSupply(c, it) }

    private data class Inspection(val id: String, val pipe: String)

    private fun readInspection(c: Context, id: String): Reading<Inspection> =
        c.row(id, Step.INSPECTION, Kind.INSPECTION).then { Read(Inspection(id, it.refs[0])) }

    private fun resolveSupply(c: Context, inspection: Inspection): Reading<InspectedSupply> =
        c.rowWithReferences(inspection.pipe, Step.SUPPLY, Kind.SUPPLY).then {
            val (pump, tank) = it.refs
            Read(InspectedSupply(inspection.id, Supply(inspection.pipe, pump, tank)))
        }
}
