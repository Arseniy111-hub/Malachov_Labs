package pr1

import java.io.File
import kotlin.system.exitProcess

fun main(args: Array<String>) {
    try {
        val recordBook = args.getOrNull(0) ?: ask("Номер зачётной книжки: ")
        val g = (args.getOrNull(1) ?: ask("Номер в списке группы g: ")).trim().toInt()
        solveVariant(recordBook.trim(), g)
    } catch (e: IllegalArgumentException) {
        println("Ошибка входных данных: ${e.message}")
        exitProcess(1)
    }
}

private fun ask(prompt: String): String {
    print(prompt)
    return readlnOrNull() ?: throw IllegalArgumentException("данные не введены")
}

private fun solveVariant(recordBook: String, g: Int) {
    val report = Report()
    val variant = Variant(Variant.lastTwoDigits(recordBook), g)
    val problem = variant.toProblem()
    val outDir = File("out")

    report.line("Kotlin ${KotlinVersion.CURRENT}, JVM ${System.getProperty("java.version")}")
    report.line("Библиотеки: стандартные (kotlin-stdlib, java.awt, javax.imageio)")
    printVariant(report, recordBook, variant)
    printModel(report, problem)

    val graphical = GraphicalSolver(problem)
    printGraphical(report, problem, graphical)

    val simplex = SimplexSolver(problem).solve()
    printSimplex(report, problem, simplex)
    if (!simplex.isOptimal) {
        report.line("Решение не получено: ${simplex.status.text}")
        report.save(File(outDir, "result.txt"))
        exitProcess(2)
    }

    val plan = simplex.final.plan().take(problem.variableCount)
    val profit = simplex.final.f
    val path = simplex.tables.map { it.plan().take(problem.variableCount) }
    printResult(report, problem, simplex)
    printPath(report, problem, graphical, path)

    val checks = verifyPlan(problem, plan.map { it.toDouble() }, profit.toDouble()) +
        compareWithVertices(
            plan.map { it.toDouble() },
            profit.toDouble(),
            graphical.optimalVertices.map { vertex -> vertex.map { it.toDouble() } },
            graphical.optimalValue?.toDouble() ?: Double.NaN,
        )
    printChecks(report, checks)
    printComparison(report, graphical, plan, profit)

    val renderer = PlotRenderer(problem, graphical.vertices, graphical.names, plan, profit)
    val plotFile = File(outDir, "plot.png")
    val pathFile = File(outDir, "simplex_path.png")
    renderer.renderSolution(plotFile, "Вариант ${variant.v}: ${problem.objectiveText(unicode = true)}")
    renderer.renderPath(pathFile, "Вариант ${variant.v}: симплексный путь по вершинам", path)

    val resultFile = File(outDir, "result.txt")
    report.section("Файлы")
    report.line("График решения: ${plotFile.absolutePath}")
    report.line("Симплексный путь: ${pathFile.absolutePath}")
    report.line("Протокол: ${resultFile.absolutePath}")
    report.save(resultFile)
    if (checks.any { !it.passed }) exitProcess(3)
    showPlots("Вариант ${variant.v}: графики", listOf("График решения" to plotFile, "Симплексный путь" to pathFile))
}

private fun printVariant(report: Report, recordBook: String, v: Variant) = with(report) {
    section("Задание 1. Вариант и исходные данные")
    line("Номер зачётной книжки: $recordBook -> z = ${v.z.toString().padStart(2, '0')}, g = ${v.g}")
    line("V = 1 + ((z + g - 1) mod 10) = 1 + ((${v.z} + ${v.g} - 1) mod 10) = ${v.v}")
    line("r = [z / 10] = [${v.z} / 10] = ${v.r}")
    line("t = 1 + ((g - 1) mod 5) = 1 + ((${v.g} - 1) mod 5) = ${v.t}")
    with(v.row) { line("Строка V = ${v.v}: a = $a, b = $b, c1 = $c1, c2 = $c2, P0 = $p0, Q0 = $q0, H0 = $h0") }
    line("P = P0 + r = ${v.row.p0} + ${v.r} = ${v.p}")
    line("Q = Q0 + t = ${v.row.q0} + ${v.t} = ${v.q}")
    line("H = H0 + r + t = ${v.row.h0} + ${v.r} + ${v.t} = ${v.h}")
    line("B1 = aP + Q = ${v.row.a}*${v.p} + ${v.q} = ${v.b1}")
    line("B2 = P + bQ = ${v.p} + ${v.row.b}*${v.q} = ${v.b2}")
    line("B3 = P + Q + H = ${v.p} + ${v.q} + ${v.h} = ${v.b3}")
}

private fun printModel(report: Report, problem: LinearProblem) = with(report) {
    section("Задания 2-3. Постановка задачи и математическая модель")
    table(
        listOf("Показатель", "На 1 ед. А", "На 1 ед. Б", "За сутки"),
        problem.resources.mapIndexed { i, r ->
            listOf("${r.name}, ${r.unit}") + problem.a[i].map { "$it" } + "${problem.b[i]}"
        } + listOf(listOf("Прибыль, ден. ед.") + problem.c.map { "$it" } + "-"),
    )
    line(problem.objectiveText())
    problem.resources.forEachIndexed { i, r ->
        line("(${i + 1}) ${problem.constraintText(i)}   [${r.name.lowercase()}, ${r.unit}]")
    }
    line("x1 >= 0, x2 >= 0")
    line()
    line("Каноническая форма:")
    problem.canonicalLines().forEach { line(it) }
}

private fun printGraphical(report: Report, problem: LinearProblem, solver: GraphicalSolver) = with(report) {
    section("Задание 4. Пересечения граничных прямых и вершины допустимой области")
    table(
        listOf("Прямые", "x1", "x2", "Результат"),
        solver.intersections.map {
            listOf(
                "${it.first.label} и ${it.second.label}",
                "${it.point[0]}",
                "${it.point[1]}",
                if (it.isFeasible) "допустимая точка" else "исключена: ${it.violations.joinToString("; ")}",
            )
        },
    )
    table(
        listOf("Точка", "Какие границы пересеклись", "x1", "x2", "f") + problem.resources.indices.map { "s${it + 1}" },
        solver.vertices.mapIndexed { k, p ->
            listOf(solver.names[k], solver.boundariesOf(p), "${p[0]}", "${p[1]}", "${problem.f(p)}") +
                problem.s(p).map { "$it" }
        },
    )
    val best = solver.optimalVertices.joinToString(", ") { p ->
        "${solver.names[solver.vertices.indexOf(p)]} (${p[0]}; ${p[1]})"
    }
    line("Наибольшая прибыль по вершинам: f = ${solver.optimalValue} в точке $best")
}

private fun printSimplex(report: Report, problem: LinearProblem, result: SimplexResult) = with(report) {
    section("Задание 5. Симплекс-метод (оценки c - z, максимизация f)")
    val names = result.names
    val n = problem.variableCount
    result.tables.forEachIndexed { k, t ->
        val plan = t.plan()
        line()
        line("Таблица $k. Базис: ${t.basis.joinToString(", ") { names[it] }}")
        table(
            listOf("Базис", "cB", "b") + names,
            t.basis.indices.map { i ->
                listOf(names[t.basis[i]], "${t.cB[i]}", "${t.b[i]}") + t.a[i].map { "$it" }
            } + listOf(listOf("c - z", "", "${t.f}") + t.delta.map { "$it" }),
        )
        line("План: (${names.take(n).joinToString("; ")}) = (${plan.take(n).joinToString("; ")}), f = ${t.f}")
        line("Прибыль через небазисные переменные: ${profitThroughNonBasic(t, names)}")
        val step = result.steps.getOrNull(k)
        if (step == null) {
            line("Все оценки c - z <= 0: план оптимален")
            return@forEachIndexed
        }
        val entering = names[step.column]
        val leaving = names[t.basis[step.row]]
        line()
        line("Шаг ${k + 1}: входит $entering (c - z = ${t.delta[step.column]}, наибольшая положительная оценка)")
        table(
            listOf("Строка", "b", "Элемент столбца $entering", "Отношение b / a"),
            t.basis.indices.map { i ->
                val ratio = step.theta[i]?.toString() ?: "не ограничивает"
                listOf(names[t.basis[i]], "${t.b[i]}", "${t.a[i][step.column]}", ratio)
            },
        )
        line("Шаг = min = ${step.theta[step.row]}: выходит $leaving, разрешающий элемент ${step.element}")
        line("Пересчёт: ${rowOperations(t, step).joinToString(", ")}")
    }
}

private fun wrapped(c: Fraction) = if (c.den == 1L) "$c" else "($c)"

private fun coefficientText(c: Fraction) = if (c == Fraction.ONE) "" else wrapped(c)

private fun signedTerm(c: Fraction, name: String) =
    if (c.isNegative) " - ${coefficientText(-c)}$name" else " + ${coefficientText(c)}$name"

private fun profitThroughNonBasic(t: Tableau, names: List<String>): String {
    val terms = names.indices
        .filter { it !in t.basis && !t.delta[it].isZero }
        .joinToString("") { j -> signedTerm(t.delta[j], names[j]) }
    return when {
        !t.f.isZero || terms.isEmpty() -> "f = ${t.f}$terms"
        terms.startsWith(" + ") -> "f = ${terms.removePrefix(" + ")}"
        else -> "f = -${terms.removePrefix(" - ")}"
    }
}

private fun rowOperations(t: Tableau, step: PivotStep): List<String> {
    val order = listOf(step.row) + t.basis.indices.filter { it != step.row }
    return order.map { i -> rowOperation(t, step, i) }
}

private fun rowOperation(t: Tableau, step: PivotStep, i: Int): String {
    val a = t.a[i][step.column]
    val lead = "R${step.row + 1}"
    return when {
        i == step.row && step.element == Fraction.ONE -> "$lead сохраняем"
        i == step.row -> "$lead <- $lead / ${wrapped(step.element)}"
        a.isZero -> "R${i + 1} сохраняем"
        a.isNegative -> "R${i + 1} <- R${i + 1} + ${coefficientText(-a)}$lead"
        else -> "R${i + 1} <- R${i + 1} - ${coefficientText(a)}$lead"
    }
}

private fun printResult(report: Report, problem: LinearProblem, result: SimplexResult) = with(report) {
    section("Задание 6. Программный результат")
    line("Статус решения: ${result.status.text}")
    val values = result.final.plan()
    result.names.forEachIndexed { j, name -> line("$name = ${values[j].pretty()}") }
    line("f = ${result.final.f.pretty()} ден. ед.")
    val plan = values.take(problem.variableCount)
    val usage = problem.ax(plan)
    val rests = problem.s(plan).joinToString(", ")
    line("x = [${plan.joinToString(", ")}], f = ${result.final.f}, остатки: [$rests]")
    table(
        listOf("Ресурс", "Запас", "Расход", "Остаток", "Состояние"),
        problem.resources.mapIndexed { i, r ->
            val rest = problem.b[i] - usage[i]
            listOf(
                "${r.name}, ${r.unit}",
                "${problem.b[i]}",
                usage[i].pretty(),
                rest.pretty(),
                if (rest.isZero) "израсходован полностью" else "есть остаток",
            )
        },
    )
}

private fun printPath(
    report: Report,
    problem: LinearProblem,
    graphical: GraphicalSolver,
    path: List<List<Fraction>>,
) = with(report) {
    section("Симплексный путь по вершинам")
    line(path.joinToString(" -> ") { p ->
        val name = graphical.names.getOrNull(graphical.vertices.indexOf(p)) ?: "?"
        "$name (${p.joinToString("; ")}): f = ${problem.f(p)}"
    })
}

private fun printChecks(report: Report, checks: List<Check>) = with(report) {
    section("Автоматическая проверка (допуск $TOLERANCE)")
    checks.forEach { line("[${if (it.passed) "OK" else "ОШИБКА"}] ${it.description}") }
    line(if (checks.all { it.passed }) "Все проверки пройдены" else "Обнаружены ошибки")
}

private fun printComparison(
    report: Report,
    graphical: GraphicalSolver,
    plan: List<Fraction>,
    profit: Fraction,
) = with(report) {
    section("Сравнение способов решения")
    val vertex = graphical.optimalVertices.firstOrNull()
    table(
        listOf("Способ", "x1", "x2", "f"),
        listOf(
            listOf("Перебор вершин области", "${vertex?.get(0)}", "${vertex?.get(1)}", "${graphical.optimalValue}"),
            listOf("Симплекс-метод", "${plan[0]}", "${plan[1]}", "$profit"),
        ),
    )
}
