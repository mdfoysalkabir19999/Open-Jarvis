package com.mdfoysalkabir.openjarvis.skills

sealed class NotesCommand {
    data class AddNote(val text: String) : NotesCommand()
    data class AddTodo(val text: String) : NotesCommand()
    data class CompleteTodo(val index: Int) : NotesCommand()
    object ListItems : NotesCommand()
}

/**
 * Understands simple note / to-do commands in Roman Bangla and English:
 *  - "note rakho: BTC support 47,300"
 *  - "likhe rakho kalke class ache"
 *  - "todo add koro bazar kora"
 *  - "note gula dekhao" / "todo list dekhao"
 *  - "todo 1 done" / "1 number kaj shesh"
 *
 * Returns null for normal chat, so it still goes to the AI.
 */
object NotesParser {

    fun parse(raw: String): NotesCommand? {
        val text = raw.trim()
        val lower = text.lowercase()

        // List
        val listPhrases = listOf(
            "note gula dekhao", "notes dekhao", "note dekhao",
            "todo list dekhao", "todo gula dekhao", "todo dekhao",
            "kaj gula dekhao", "show my notes", "show notes",
            "show my todos", "show todos", "list notes", "list todos"
        )
        if (listPhrases.any { lower.contains(it) }) return NotesCommand.ListItems

        // Complete: "todo 1 done", "1 number kaj shesh"
        Regex("""todo\s*(\d+)\s*(done|shesh|complete)""").find(lower)?.let {
            return NotesCommand.CompleteTodo(it.groupValues[1].toInt())
        }
        Regex("""(\d+)\s*number\s*(kaj|todo)\s*(shesh|done|complete)""").find(lower)?.let {
            return NotesCommand.CompleteTodo(it.groupValues[1].toInt())
        }

        // Add todo
        val todoPrefixes = listOf(
            "todo add koro", "todo add", "add todo", "kaj add koro",
            "to-do add koro", "to-do add"
        )
        for (prefix in todoPrefixes) {
            if (lower.startsWith(prefix)) {
                val item = text.substring(prefix.length).trim(' ', ':', '-')
                if (item.isNotEmpty()) return NotesCommand.AddTodo(item)
            }
        }

        // Add note
        val notePrefixes = listOf(
            "note rakho", "note likho", "likhe rakho", "note:",
            "add note", "save note"
        )
        for (prefix in notePrefixes) {
            if (lower.startsWith(prefix)) {
                val item = text.substring(prefix.length).trim(' ', ':', '-')
                if (item.isNotEmpty()) return NotesCommand.AddNote(item)
            }
        }

        return null
    }
}
