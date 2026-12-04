package pr1

import kotlin.math.abs

const val TOLERANCE = 1e-9

class Check(val description: String, val passed: Boolean)

fun Double.format() = "%.6f".format(this)

fun verifyPlan(problem: LinearProblem, plan: List<Double>, profit: Double): List<Check> {
    val usage = problem.a.map { row -> row.zip(plan).sumOf { (a, x) -> a.toDouble() * x } }
    val expected = problem.c.zip(plan).sumOf { (c, x) -> c.toDouble() * x }
    return plan.mapIndexed { j, x -> Check("x${j + 1} = ${x.format()} >= 0", x >= -TOLERANCE) } +
        usage.mapIndexed { i, used ->
            Check(
                "(${i + 1}) ${problem.resources[i].name}: расход ${used.format()} <= запас ${problem.b[i]}",
                used <= problem.b[i].toDouble() + TOLERANCE,
            )
        } +
        Check("f = c1*x1 + c2*x2: ${profit.format()} = ${expected.format()}", abs(profit - expected) <= TOLERANCE)
}

fun compareWithVertices(plan: List<Double>, profit: Double, optimalVertices: List<List<Double>>, best: Double) = listOf(
    Check(
        "f симплекс-метода = максимум f по вершинам: ${profit.format()} = ${best.format()}",
        abs(profit - best) <= TOLERANCE,
    ),
    Check(
        "план симплекс-метода совпадает с оптимальной вершиной области",
        optimalVertices.any { vertex -> vertex.zip(plan).all { (a, b) -> abs(a - b) <= TOLERANCE } },
    ),
)
