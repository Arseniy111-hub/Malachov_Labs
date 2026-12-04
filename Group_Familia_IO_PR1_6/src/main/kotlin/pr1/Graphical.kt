package pr1

import kotlin.math.atan2

class Boundary(val label: String, val equation: String, val a1: Fraction, val a2: Fraction, val rhs: Fraction)

class Intersection(val first: Boundary, val second: Boundary, val point: List<Fraction>, val violations: List<String>) {
    val isFeasible get() = violations.isEmpty()
}

class GraphicalSolver(private val problem: LinearProblem) {
    val boundaries = problem.a.mapIndexed { i, row ->
        Boundary("(${i + 1})", "${linearForm(row, false)} = ${problem.b[i]}", row[0], row[1], problem.b[i])
    } + listOf(
        Boundary("x1=0", "x1 = 0", Fraction.ONE, Fraction.ZERO, Fraction.ZERO),
        Boundary("x2=0", "x2 = 0", Fraction.ZERO, Fraction.ONE, Fraction.ZERO),
    )

    val intersections = boundaries.indices.flatMap { i ->
        (i + 1 until boundaries.size).mapNotNull { j -> intersect(boundaries[i], boundaries[j]) }
    }

    val vertices = orderAroundCenter(intersections.filter { it.isFeasible }.map { it.point }.distinct())

    val names = run {
        val letters = ('A'..'Z').filter { it != 'O' }.map { it.toString() }
        if (vertices.firstOrNull()?.all { it.isZero } == true) listOf("O") + letters.take(vertices.size - 1)
        else letters.take(vertices.size)
    }

    val optimalValue = vertices.maxOfOrNull { problem.f(it) }
    val optimalVertices = vertices.filter { problem.f(it) == optimalValue }

    fun boundariesOf(vertex: List<Fraction>) = intersections
        .filter { it.isFeasible && it.point == vertex }
        .flatMap { listOf(it.first, it.second) }
        .distinct()
        .joinToString(", ") { it.equation }

    private fun intersect(p: Boundary, q: Boundary): Intersection? {
        val det = p.a1 * q.a2 - p.a2 * q.a1
        if (det.isZero) return null
        val point = listOf((p.rhs * q.a2 - p.a2 * q.rhs) / det, (p.a1 * q.rhs - p.rhs * q.a1) / det)
        val signViolations = point.withIndex().filter { it.value.isNegative }.map { "x${it.index + 1} < 0" }
        val resourceViolations = problem.ax(point).zip(problem.b).withIndex()
            .filter { (_, pair) -> pair.first > pair.second }
            .map { (i, pair) -> "(${i + 1}): ${pair.first} > ${pair.second}" }
        return Intersection(p, q, point, signViolations + resourceViolations)
    }

    private fun orderAroundCenter(points: List<List<Fraction>>): List<List<Fraction>> {
        if (points.size < 3) return points
        val cx = points.sumOf { it[0].toDouble() } / points.size
        val cy = points.sumOf { it[1].toDouble() } / points.size
        val sorted = points.sortedBy { atan2(it[1].toDouble() - cy, it[0].toDouble() - cx) }
        val start = sorted.indexOf(sorted.minBy { (it[0] + it[1]).toDouble() })
        return sorted.drop(start) + sorted.take(start)
    }
}
