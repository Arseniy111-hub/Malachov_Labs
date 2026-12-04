package pr1

class Resource(val name: String, val unit: String)

class LinearProblem(
    val c: List<Fraction>,
    val a: List<List<Fraction>>,
    val b: List<Fraction>,
    val resources: List<Resource>,
) {
    val variableCount get() = c.size
    val constraintCount get() = b.size

    fun f(x: List<Fraction>) = c.dot(x)
    fun ax(x: List<Fraction>) = a.map { it.dot(x) }
    fun s(x: List<Fraction>) = ax(x).zip(b) { used, bi -> bi - used }

    fun objectiveText(unicode: Boolean = false) =
        "f = ${linearForm(c, unicode)} ${if (unicode) "→" else "->"} max"

    fun constraintText(i: Int, unicode: Boolean = false) =
        "${linearForm(a[i], unicode)} ${if (unicode) "≤" else "<="} ${b[i]}"

    fun canonicalLines(): List<String> {
        val negated = c.mapIndexed { j, cj -> (if (cj == Fraction.ONE) "" else "$cj") + "x${j + 1}" }
        val slacks = b.indices.joinToString(" + ") { "0s${it + 1}" }
        val names = c.indices.map { "x${it + 1}" } + b.indices.map { "s${it + 1}" }
        return listOf("F = -f = ${negated.joinToString(" - ", prefix = "-")} + $slacks -> min") +
            a.indices.map { i -> "${linearForm(a[i], false)} + s${i + 1} = ${b[i]}" } +
            "${names.joinToString(", ")} >= 0"
    }
}

fun variableName(j: Int, unicode: Boolean) =
    if (unicode) "x" + (j + 1).toString().map { '₀' + (it - '0') }.joinToString("") else "x${j + 1}"

fun linearForm(coefficients: List<Fraction>, unicode: Boolean) = coefficients.withIndex()
    .filterNot { it.value.isZero }
    .joinToString(" + ") { (j, cj) -> (if (cj == Fraction.ONE) "" else "$cj") + variableName(j, unicode) }
