package pr2

import kotlin.math.abs

data class Check(val text: String, val passed: Boolean)

fun verifyProduction(problem: ProductionProblem, primal: ProductionSolution, dual: DualSolution): List<Check> {
    val primalChecks = primal.x.mapIndexed { i, x -> Check("x${i + 1} = ${x.show()} >= 0", x >= -EPS) } +
        primal.slack.mapIndexed { i, s -> Check("остаток ${problem.names[i]} = ${s.show()} >= 0", s >= -EPS) }
    val dualChecks = dual.y.mapIndexed { i, y -> Check("y${i + 1} = ${y.show()} >= 0", y >= -EPS) } +
        dual.differences.mapIndexed { i, d -> Check("двойственная разность d${i + 1} = ${d.show()} >= 0", d >= -EPS) }
    val complementarity = primal.slack.indices.map { i -> Check("y${i + 1}*s${i + 1} = ${(dual.y[i] * primal.slack[i]).show()}", abs(dual.y[i] * primal.slack[i]) <= EPS) } +
        primal.x.indices.map { i -> Check("x${i + 1}*d${i + 1} = ${(primal.x[i] * dual.differences[i]).show()}", abs(primal.x[i] * dual.differences[i]) <= EPS) }
    return primalChecks + dualChecks + complementarity + Check("f = W: ${primal.value.show()} = ${dual.value.show()}", abs(primal.value - dual.value) <= EPS)
}

fun verifyTransport(problem: TransportProblem, plan: TransportPlan, value: Double): List<Check> {
    val rows = DoubleArray(plan.flow.size) { i -> plan.flow[i].sum() }
    val columns = DoubleArray(plan.flow[0].size) { j -> plan.flow.indices.sumOf { i -> plan.flow[i][j] } }
    return plan.flow.flatMapIndexed { i, row -> row.mapIndexed { j, x -> Check("x${i + 1}${j + 1} = ${x.show()} >= 0", x >= -EPS) } } +
        rows.indices.map { i -> Check("сумма строки ${i + 1}: ${rows[i].show()} = ${problem.supply[i].show()}", abs(rows[i] - problem.supply[i]) <= EPS) } +
        columns.indices.map { j -> Check("сумма столбца ${j + 1}: ${columns[j].show()} = ${problem.demand[j].show()}", abs(columns[j] - problem.demand[j]) <= EPS) } +
        Check("стоимость по матрице: ${cost(plan, problem.cost).show()} = ${value.show()}", abs(cost(plan, problem.cost) - value) <= EPS)
}

fun verifyAssignment(problem: AssignmentProblem, result: AssignmentResult): List<Check> {
    val used = IntArray(problem.cost.size)
    result.workFor.forEach { used[it]++ }
    val value = result.workFor.indices.sumOf { i -> problem.cost[i][result.workFor[i]] }
    return result.workFor.indices.map { i -> Check("подрядчик ${i + 1} назначен на одну работу", result.workFor[i] in problem.cost[i].indices) } +
        used.indices.map { j -> Check("помещение ${j + 1} назначено ${used[j]} раз", used[j] == 1) } +
        Check("стоимость выбранных пар: ${value.show()} = ${result.value.show()}", abs(value - result.value) <= EPS)
}
