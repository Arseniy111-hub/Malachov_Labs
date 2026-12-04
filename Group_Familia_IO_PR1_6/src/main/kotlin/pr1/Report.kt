package pr1

import java.io.File

class Report {
    private val text = StringBuilder()
    private val numericCell = Regex("[-0-9/,.() F=]*")

    fun line(value: String = "") {
        println(value)
        text.appendLine(value)
    }

    fun section(title: String) {
        line()
        line(title)
        line("-".repeat(title.length))
    }

    fun table(header: List<String>, rows: List<List<String>>) {
        val widths = header.indices.map { j -> (rows.map { it[j] } + header[j]).maxOf { it.length } }
        val numeric = header.indices.map { j -> rows.all { it[j].matches(numericCell) } }
        fun format(cells: List<String>) = cells.mapIndexed { j, cell ->
            if (numeric[j]) cell.padStart(widths[j]) else cell.padEnd(widths[j])
        }.joinToString(" | ", "| ", " |")
        val border = widths.joinToString("-+-", "+-", "-+") { "-".repeat(it) }
        line(border)
        line(format(header))
        line(border)
        rows.forEach { line(format(it)) }
        line(border)
    }

    fun save(file: File) {
        file.parentFile?.mkdirs()
        file.writeText(text.toString(), Charsets.UTF_8)
    }
}
