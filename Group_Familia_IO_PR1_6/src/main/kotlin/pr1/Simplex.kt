package pr1

enum class SimplexStatus(val text: String) {
    OPTIMAL("найден оптимальный план"),
    UNBOUNDED("целевая функция не ограничена сверху"),
    INFEASIBLE_START("начальный план недопустим: есть отрицательный запас"),
    ITERATION_LIMIT("превышено число итераций"),
}

class Tableau(
    val basis: List<Int>,
    val a: List<List<Fraction>>,
    val b: List<Fraction>,
    val c: List<Fraction>,
) {
    val cB = basis.map { c[it] }
    val z = c.indices.map { j -> cB.dot(a.map { it[j] }) }
    val delta = c.zip(z) { cj, zj -> cj - zj }
    val f = cB.dot(b)

    fun plan() = c.indices.map { j -> basis.indexOf(j).let { i -> if (i >= 0) b[i] else Fraction.ZERO } }

    fun pivot(row: Int, column: Int): Tableau {
        val element = a[row][column]
        val leadRow = a[row].map { it / element }
        val leadB = b[row] / element
        val newA = a.mapIndexed { i, ai ->
            if (i == row) leadRow else ai.zip(leadRow) { aij, lj -> aij - ai[column] * lj }
        }
        val newB = b.mapIndexed { i, bi -> if (i == row) leadB else bi - a[i][column] * leadB }
        return Tableau(basis.mapIndexed { i, j -> if (i == row) column else j }, newA, newB, c)
    }
}

class PivotStep(val column: Int, val theta: List<Fraction?>, val row: Int, val element: Fraction)

class SimplexResult(
    val status: SimplexStatus,
    val names: List<String>,
    val tables: List<Tableau>,
    val steps: List<PivotStep>,
) {
    val final get() = tables.last()
    val isOptimal get() = status == SimplexStatus.OPTIMAL
}

class SimplexSolver(private val problem: LinearProblem, private val maxIterations: Int = 100) {
    fun solve(): SimplexResult {
        val n = problem.variableCount
        val m = problem.constraintCount
        val names = (1..n).map { "x$it" } + (1..m).map { "s$it" }
        val c = problem.c + List(m) { Fraction.ZERO }
        val a = problem.a.mapIndexed { i, ai ->
            ai + List(m) { k -> if (k == i) Fraction.ONE else Fraction.ZERO }
        }
        val tables = mutableListOf(Tableau(List(m) { n + it }, a, problem.b, c))
        val steps = mutableListOf<PivotStep>()
        fun result(status: SimplexStatus) = SimplexResult(status, names, tables, steps)

        if (problem.b.any { it.isNegative }) return result(SimplexStatus.INFEASIBLE_START)
        repeat(maxIterations) {
            val t = tables.last()
            val column = t.delta.indices
                .filter { t.delta[it].isPositive }
                .maxByOrNull { t.delta[it] }
                ?: return result(SimplexStatus.OPTIMAL)
            val theta = t.a.indices.map { i ->
                t.a[i][column].takeIf { it.isPositive }?.let { t.b[i] / it }
            }
            val row = theta.indices
                .filter { theta[it] != null }
                .minWithOrNull(compareBy<Int>({ theta[it] }, { t.basis[it] }))
                ?: return result(SimplexStatus.UNBOUNDED)
            steps += PivotStep(column, theta, row, t.a[row][column])
            tables += t.pivot(row, column)
        }
        return result(SimplexStatus.ITERATION_LIMIT)
    }
}
