package pr2

import java.io.File
import java.io.PrintStream
import java.nio.charset.StandardCharsets
import kotlin.math.abs
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    try {
        System.setOut(PrintStream(System.out, true, StandardCharsets.UTF_8))
        System.setErr(PrintStream(System.err, true, StandardCharsets.UTF_8))
        val recordBook = args.getOrNull(0) ?: "27"
        val g = args.getOrNull(1)?.trim()?.toInt() ?: 9
        solve(recordBook.trim(), g)
    } catch (e: IllegalArgumentException) {
        println("Ошибка входных данных: ${e.message}")
        exitProcess(1)
    }
}

private fun solve(recordBook: String, g: Int) {
    val report = Report()
    val variant = Variant(Variant.lastTwoDigits(recordBook), g)
    report.line("Kotlin ${KotlinVersion.CURRENT}, JVM ${System.getProperty("java.version")}")
    report.line("Библиотеки: только kotlin-stdlib и JDK; готовые функции оптимизации не используются")
    printVariant(report, recordBook, variant)

    val production = variant.production()
    val primal = ProductionSolver.solve(production)
    val dual = DualSolver.solve(production)
    val changedResource = dual.y.indexOfFirst { it > EPS }
    require(changedResource >= 0) { "не найдена положительная двойственная оценка" }
    val changed = production.copy(b = production.b.copyOf())
    changed.b[changedResource] += 1.0
    val changedPlan = ProductionSolver.solve(changed)
    printDual(report, production, primal, dual, changedResource, changedPlan)

    val transport = variant.transportation()
    val transportResult = TransportSolver.solve(transport)
    printTransport(report, transport, transportResult)

    val assignment = variant.assignment()
    val assignmentResult = AssignmentSolver.solve(assignment)
    printAssignment(report, assignment, assignmentResult)

    val checks = verifyProduction(production, primal, dual) +
        verifyTransport(transport, transportResult.optimal, transportResult.optimalCost) +
        verifyAssignment(assignment, assignmentResult)
    report.section("Независимые проверки (допуск $EPS)")
    checks.forEach { report.line("[${if (it.passed) "OK" else "ОШИБКА"}] ${it.text}") }
    report.line(if (checks.all { it.passed }) "Все проверки пройдены" else "Обнаружены ошибки")

    val resultFile = File("out", "result.txt")
    report.section("Файлы")
    report.line("Протокол: ${resultFile.absolutePath}")
    report.save(resultFile)
    if (checks.any { !it.passed }) exitProcess(3)
}

private fun printVariant(report: Report, book: String, v: Variant) = with(report) {
    section("Задание 1. Вариант")
    line("Номер зачётной книжки: $book -> z = ${v.z.toString().padStart(2, '0')}, g = ${v.g}")
    line("V = 1 + ((z + g - 1) mod 10) = ${v.v}")
    line("r = [z / 10] = ${v.r}")
    line("t = 1 + ((g - 1) mod 5) = ${v.t}")
    line("Тройка варианта: (V, r, t) = (${v.v}, ${v.r}, ${v.t})")
}

private fun printDual(report: Report, p: ProductionProblem, primal: ProductionSolution, dual: DualSolution, changed: Int, changedPlan: ProductionSolution) = with(report) {
    section("Задание 2. Двойственная модель и оценки ресурсов")
    line("Исходная задача: f = ${p.c[0].show()}x1 + ${p.c[1].show()}x2 -> max")
    p.a.indices.forEach { i -> line("${p.a[i][0].show()}x1 + ${p.a[i][1].show()}x2 <= ${p.b[i].show()}   [${p.names[i]}]") }
    line("Двойственная задача: W = ${p.b[0].show()}y1 + ${p.b[1].show()}y2 + ${p.b[2].show()}y3 -> min")
    p.c.indices.forEach { j -> line(p.a.indices.joinToString(" + ") { i -> "${p.a[i][j].show()}y${i + 1}" } + " >= ${p.c[j].show()}") }
    line("Оптимальный выпуск: x = (${vector(primal.x)}), f = ${primal.value.show()}")
    line("Остатки ресурсов: s = (${vector(primal.slack)})")
    line("Оценки ресурсов: y = (${vector(dual.y)}), W = ${dual.value.show()}")
    line("Двойственные разности: d = (${vector(dual.differences)})")
    line("Увеличен запас ресурса «${p.names[changed]}» на 1 ${p.units[changed]}")
    line("Прогноз: Δf = y${changed + 1} = ${dual.y[changed].show()}")
    line("Новый план: x = (${vector(changedPlan.x)}), f' = ${changedPlan.value.show()}, Δf = ${(changedPlan.value - primal.value).show()}")
    line("Активные ограничения после пересчёта: " + changedPlan.slack.indices.filter { abs(changedPlan.slack[it]) <= EPS }.joinToString(", ") { p.names[it] })
}

private fun printTransport(report: Report, p: TransportProblem, r: TransportResult) = with(report) {
    section("Задание 3. Транспортная модель и балансировка")
    line("Запасы: (${vector(p.supply)}), потребности: (${vector(p.demand)})")
    table(listOf("Отправитель") + p.destinations + "Запас", p.cost.indices.map { i -> listOf(p.sources[i]) + p.cost[i].map(Double::show) + p.supply[i].show() } + listOf(listOf("Потребность") + p.demand.map(Double::show) + ""))
    line("Начальный план построен методом северо-западного угла:")
    printPlan(this, p, r.initial)
    line("Fнач = ${r.initialCost.show()}")
    r.steps.forEachIndexed { k, step -> line("Метод потенциалов, шаг ${k + 1}: вводится x${step.entering.first + 1}${step.entering.second + 1}, Δ = ${step.delta.show()}, θ = ${step.theta.show()}") }
    line("Оптимальный план:")
    printPlan(this, p, r.optimal)
    line("Fопт = ${r.optimalCost.show()}, экономия = ${(r.initialCost - r.optimalCost).show()}")
    val dummy = p.sources.indexOfFirst { it == "Следующий период" || it == "Дополнительный отправитель" }
    if (dummy >= 0) line("Отложенная поставка: " + p.destinations.indices.filter { r.optimal.flow[dummy][it] > EPS }.joinToString(", ") { "${p.destinations[it]} — ${r.optimal.flow[dummy][it].show()}" })
}

private fun printPlan(report: Report, p: TransportProblem, plan: TransportPlan) {
    report.table(listOf("Отправитель") + p.destinations + "Сумма", plan.flow.indices.map { i -> listOf(p.sources[i]) + plan.flow[i].map(Double::show) + plan.flow[i].sum().show() } + listOf(listOf("Сумма") + p.destinations.indices.map { j -> plan.flow.indices.sumOf { i -> plan.flow[i][j] }.show() } + ""))
}

private fun printAssignment(report: Report, p: AssignmentProblem, r: AssignmentResult) = with(report) {
    section("Задание 4. Задача о назначениях")
    table(listOf("Подрядчик", "Помещение 1", "Помещение 2", "Помещение 3", "Помещение 4"), p.cost.indices.map { i -> listOf("Подрядчик ${i + 1}") + p.cost[i].map(Double::show) })
    val rowMins = DoubleArray(p.cost.size) { p.cost[it].min() }
    val minimaWorks = IntArray(p.cost.size) { p.cost[it].indices.minBy { j -> p.cost[it][j] } }
    line("Минимумы строк: " + rowMins.indices.joinToString(", ") { "подрядчик ${it + 1}: ${rowMins[it].show()} (помещение ${minimaWorks[it] + 1})" })
    line("Нижняя оценка L = ${rowMins.sum().show()}")
    val manual = rowMinimumPlan(p)
    val upper = manual.indices.sumOf { i -> p.cost[i][manual[i]] }
    line("Допустимый ручной план: " + manual.indices.joinToString(", ") { "${it + 1}->${manual[it] + 1}" } + ", U = ${upper.show()}")
    line("Полный перебор ${r.examined} допустимых перестановок дал оптимум:")
    r.workFor.indices.forEach { i -> line("подрядчик ${i + 1} -> помещение ${r.workFor[i] + 1}, стоимость ${p.cost[i][r.workFor[i]].show()}") }
    line("Fопт = ${r.value.show()}")
    val expensive = r.workFor.indices.maxBy { p.cost[it][r.workFor[it]] }
    line("Самый дорогой ремонт: подрядчик ${expensive + 1}, помещение ${r.workFor[expensive] + 1}, доля ${(100.0 * p.cost[expensive][r.workFor[expensive]] / r.value).show()}%")
}
