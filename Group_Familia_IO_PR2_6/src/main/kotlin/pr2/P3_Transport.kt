package pr2

data class TransportProblem(
    val cost: Array<DoubleArray>,
    val supply: DoubleArray,
    val demand: DoubleArray,
    val sources: List<String>,
    val destinations: List<String>,
    val evenVariant: Boolean,
)

data class TransportPlan(val flow: Array<DoubleArray>, val basic: Array<BooleanArray>) {
    fun copyPlan() = TransportPlan(Array(flow.size) { flow[it].copyOf() }, Array(basic.size) { basic[it].copyOf() })
}

data class TransportStep(val entering: Pair<Int, Int>, val delta: Double, val theta: Double, val u: DoubleArray, val v: DoubleArray)
data class TransportResult(val initial: TransportPlan, val optimal: TransportPlan, val initialCost: Double, val optimalCost: Double, val steps: List<TransportStep>)

object TransportSolver {
    fun solve(problem: TransportProblem): TransportResult {
        val initial = northWest(problem)
        val current = initial.copyPlan()
        val steps = mutableListOf<TransportStep>()
        repeat(100) {
            val (u, v) = potentials(current, problem.cost)
            var entering: Pair<Int, Int>? = null
            var best = 0.0
            for (i in current.flow.indices) for (j in current.flow[i].indices) if (!current.basic[i][j]) {
                val delta = problem.cost[i][j] - u[i] - v[j]
                if (delta < best - EPS) {
                    best = delta
                    entering = i to j
                }
            }
            val cell = entering ?: return TransportResult(initial, current, cost(initial, problem.cost), cost(current, problem.cost), steps)
            val path = pathInBasis(current.basic, cell.first, cell.second)
            val reversed = path.reversed()
            val theta = reversed.filterIndexed { index, _ -> index % 2 == 0 }.minOf { edge -> current.flow[edge.first][edge.second] }
            current.basic[cell.first][cell.second] = true
            current.flow[cell.first][cell.second] += theta
            var removed = false
            reversed.forEachIndexed { index, edge ->
                if (index % 2 == 0) {
                    current.flow[edge.first][edge.second] -= theta
                    if (!removed && current.flow[edge.first][edge.second] <= EPS) {
                        current.flow[edge.first][edge.second] = 0.0
                        current.basic[edge.first][edge.second] = false
                        removed = true
                    }
                } else current.flow[edge.first][edge.second] += theta
            }
            steps += TransportStep(cell, best, theta, u, v)
        }
        error("превышено число итераций метода потенциалов")
    }

    private fun northWest(problem: TransportProblem): TransportPlan {
        val m = problem.supply.size
        val n = problem.demand.size
        val supply = problem.supply.copyOf()
        val demand = problem.demand.copyOf()
        val flow = Array(m) { DoubleArray(n) }
        val basic = Array(m) { BooleanArray(n) }
        var i = 0
        var j = 0
        while (i < m && j < n) {
            val q = minOf(supply[i], demand[j])
            flow[i][j] = q
            basic[i][j] = true
            supply[i] -= q
            demand[j] -= q
            val rowDone = supply[i] <= EPS
            val columnDone = demand[j] <= EPS
            if (rowDone && columnDone) {
                if (i + 1 < m && j + 1 < n) basic[i + 1][j] = true
                i++
                j++
            } else if (rowDone) i++ else if (columnDone) j++
        }
        return TransportPlan(flow, basic)
    }

    private fun potentials(plan: TransportPlan, cost: Array<DoubleArray>): Pair<DoubleArray, DoubleArray> {
        val m = plan.flow.size
        val n = plan.flow[0].size
        val u = arrayOfNulls<Double>(m)
        val v = arrayOfNulls<Double>(n)
        u[0] = 0.0
        while (u.any { it == null } || v.any { it == null }) {
            var changed = true
            while (changed) {
                changed = false
                for (i in 0 until m) for (j in 0 until n) if (plan.basic[i][j]) {
                    if (u[i] != null && v[j] == null) {
                        v[j] = cost[i][j] - u[i]!!
                        changed = true
                    }
                    if (v[j] != null && u[i] == null) {
                        u[i] = cost[i][j] - v[j]!!
                        changed = true
                    }
                }
            }
            if (u.any { it == null }) u[u.indexOfFirst { it == null }] = 0.0 else if (v.any { it == null }) v[v.indexOfFirst { it == null }] = 0.0
        }
        return DoubleArray(m) { u[it]!! } to DoubleArray(n) { v[it]!! }
    }

    private fun pathInBasis(basic: Array<BooleanArray>, startRow: Int, targetColumn: Int): List<Pair<Int, Int>> {
        val m = basic.size
        val n = basic[0].size
        val start = startRow
        val target = m + targetColumn
        val parent = IntArray(m + n) { -1 }
        val edge = arrayOfNulls<Pair<Int, Int>>(m + n)
        val queue = ArrayDeque<Int>()
        queue.addLast(start)
        parent[start] = start
        while (queue.isNotEmpty() && parent[target] == -1) {
            val node = queue.removeFirst()
            if (node < m) {
                for (j in 0 until n) if (basic[node][j] && parent[m + j] == -1) {
                    parent[m + j] = node
                    edge[m + j] = node to j
                    queue.addLast(m + j)
                }
            } else {
                val j = node - m
                for (i in 0 until m) if (basic[i][j] && parent[i] == -1) {
                    parent[i] = node
                    edge[i] = i to j
                    queue.addLast(i)
                }
            }
        }
        require(parent[target] != -1) { "для вводимой клетки не найден цикл" }
        val path = mutableListOf<Pair<Int, Int>>()
        var node = target
        while (node != start) {
            path += requireNotNull(edge[node])
            node = parent[node]
        }
        return path.reversed()
    }
}

fun cost(plan: TransportPlan, prices: Array<DoubleArray>) = plan.flow.indices.sumOf { i -> plan.flow[i].indices.sumOf { j -> plan.flow[i][j] * prices[i][j] } }
