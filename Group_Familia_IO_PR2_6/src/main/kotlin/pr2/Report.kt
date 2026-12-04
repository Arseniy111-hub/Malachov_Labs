package pr2

import java.io.File

class Report {
    private val text = StringBuilder()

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
        val widths = header.indices.map { j -> (rows.map { it[j] } + header[j]).maxOf(String::length) }
        fun row(cells: List<String>) = cells.mapIndexed { j, cell -> cell.padEnd(widths[j]) }.joinToString(" | ", "| ", " |")
        val border = widths.joinToString("-+-", "+-", "-+") { "-".repeat(it) }
        line(border)
        line(row(header))
        line(border)
        rows.forEach { line(row(it)) }
        line(border)
    }

    fun save(file: File) {
        file.parentFile?.mkdirs()
        file.writeText(text.toString(), Charsets.UTF_8)
    }
}

const val EPS = 1e-9
fun Double.show() = if (kotlin.math.abs(this - kotlin.math.round(this)) < EPS) kotlin.math.round(this).toLong().toString() else "%.6f".format(this)
fun vector(values: DoubleArray) = values.joinToString(", ") { it.show() }
