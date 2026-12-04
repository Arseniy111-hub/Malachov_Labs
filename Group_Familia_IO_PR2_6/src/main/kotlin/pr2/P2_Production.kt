package pr2

data class ProductionProblem(
    val c: DoubleArray,
    val a: Array<DoubleArray>,
    val b: DoubleArray,
    val names: List<String>,
    val units: List<String>,
)

data class ProductionSolution(val x: DoubleArray, val value: Double, val slack: DoubleArray)
data class DualSolution(val y: DoubleArray, val value: Double, val differences: DoubleArray)

object ProductionSolver {
    fun solve(problem: ProductionProblem): ProductionSolution {
        val boundaries = problem.a.toMutableList()
        boundaries += doubleArrayOf(1.0, 0.0)
        boundaries += doubleArrayOf(0.0, 1.0)
        val values = problem.b.toMutableList()
        values += 0.0
        values += 0.0
        var best: ProductionSolution? = null
        for (i in boundaries.indices) for (j in i + 1 until boundaries.size) {
            val det = boundaries[i][0] * boundaries[j][1] - boundaries[i][1] * boundaries[j][0]
            if (kotlin.math.abs(det) <= EPS) continue
            val x = doubleArrayOf(
                (values[i] * boundaries[j][1] - boundaries[i][1] * values[j]) / det,
                (boundaries[i][0] * values[j] - values[i] * boundaries[j][0]) / det,
            )
            if (x.any { it < -EPS }) continue
            val slack = DoubleArray(problem.b.size) { k -> problem.b[k] - dot(problem.a[k], x) }
            if (slack.any { it < -EPS }) continue
            val candidate = ProductionSolution(x, dot(problem.c, x), slack)
            if (best == null || candidate.value > best.value + EPS) best = candidate
        }
        return requireNotNull(best) { "допустимый план не найден" }
    }
}

object DualSolver {
    fun solve(problem: ProductionProblem): DualSolution {
        val equations = ArrayList<Pair<DoubleArray, Double>>()
        for (j in problem.c.indices) equations += DoubleArray(problem.a.size) { i -> problem.a[i][j] } to problem.c[j]
        for (i in problem.b.indices) equations += DoubleArray(problem.b.size) { j -> if (i == j) 1.0 else 0.0 } to 0.0
        var best: DualSolution? = null
        for (i in equations.indices) for (j in i + 1 until equations.size) for (k in j + 1 until equations.size) {
            val y = solveSystem(arrayOf(equations[i].first, equations[j].first, equations[k].first), doubleArrayOf(equations[i].second, equations[j].second, equations[k].second)) ?: continue
            if (y.any { it < -EPS }) continue
            val diff = DoubleArray(problem.c.size) { column -> sum(problem.a.indices.map { row -> problem.a[row][column] * y[row] }) - problem.c[column] }
            if (diff.any { it < -EPS }) continue
            val candidate = DualSolution(y, dot(problem.b, y), diff)
            if (best == null || candidate.value < best.value - EPS) best = candidate
        }
        return requireNotNull(best) { "допустимый двойственный план не найден" }
    }
}

fun solveSystem(matrix: Array<DoubleArray>, rhs: DoubleArray): DoubleArray? {
    val n = rhs.size
    val a = Array(n) { i -> DoubleArray(n + 1) { j -> if (j < n) matrix[i][j] else rhs[i] } }
    for (column in 0 until n) {
        val pivot = (column until n).maxByOrNull { kotlin.math.abs(a[it][column]) } ?: return null
        if (kotlin.math.abs(a[pivot][column]) <= EPS) return null
        val temp = a[column]
        a[column] = a[pivot]
        a[pivot] = temp
        val divisor = a[column][column]
        for (j in column..n) a[column][j] /= divisor
        for (row in 0 until n) if (row != column) {
            val factor = a[row][column]
            for (j in column..n) a[row][j] -= factor * a[column][j]
        }
    }
    return DoubleArray(n) { a[it][n] }
}

fun dot(a: DoubleArray, b: DoubleArray) = a.indices.sumOf { a[it] * b[it] }
fun sum(values: List<Double>) = values.sum()
