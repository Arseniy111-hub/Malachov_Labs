package pr2

data class AssignmentProblem(val cost: Array<DoubleArray>)
data class AssignmentResult(val workFor: IntArray, val value: Double, val examined: Int)

object AssignmentSolver {
    fun solve(problem: AssignmentProblem): AssignmentResult {
        val n = problem.cost.size
        val used = BooleanArray(n)
        val current = IntArray(n)
        var best = Double.POSITIVE_INFINITY
        var result = IntArray(n)
        var examined = 0
        fun search(worker: Int, value: Double) {
            if (worker == n) {
                examined++
                if (value < best - EPS) {
                    best = value
                    result = current.copyOf()
                }
                return
            }
            for (work in 0 until n) if (!used[work]) {
                used[work] = true
                current[worker] = work
                search(worker + 1, value + problem.cost[worker][work])
                used[work] = false
            }
        }
        search(0, 0.0)
        return AssignmentResult(result, best, examined)
    }
}

fun rowMinimumPlan(problem: AssignmentProblem): IntArray {
    val used = BooleanArray(problem.cost.size)
    return IntArray(problem.cost.size) { worker ->
        val work = problem.cost[worker].indices.filter { !used[it] }.minBy { problem.cost[worker][it] }
        used[work] = true
        work
    }
}
