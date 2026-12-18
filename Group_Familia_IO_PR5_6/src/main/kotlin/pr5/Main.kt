package pr5

import java.io.File
import java.io.PrintStream
import java.util.Locale
import kotlin.math.abs

private fun fmt(n: Double): String {
    val parts = String.format(Locale.ROOT, "%.10g", n).split('e')
    val number = if ('.' in parts[0]) parts[0].trimEnd('0').trimEnd('.') else parts[0]
    return if (parts.size == 2) "${number}e${parts[1].toInt()}" else number
}

private fun pair(p: Point) = "(${fmt(p.x)}; ${fmt(p.y)})"

fun main() {
    System.setOut(PrintStream(System.out, true, Charsets.UTF_8))
    val m = Model
    val out = File("out").apply { mkdirs() }
    val report = Report()
    report.line("ЛР 5. Оптимизация с ограничениями")
    report.section("Задание 1. Вариант и постановка задачи")
    report.line("z = ${m.z}, g = ${m.group}, V = ${m.variant}, r = ${m.r}, t = ${m.t}")
    val (a, b, k) = m.coefficients
    val initialUpper = m.bounds(m.level - m.delta)
    report.line("Желаемые команды (p; q) = ${pair(m.target)}, Δ = ${fmt(m.delta)}")
    report.line("Цель: f = $a(x1 - ${fmt(m.target.x)})² + $b(x2 - ${fmt(m.target.y)})² → минимум")
    report.line("Модель E: x1 + k·x2 = b, где k = $k и b = 0 с учётом допуска. Команды равны.")
    report.line("Модель R: 0 ≤ x1 ≤ ${fmt(initialUpper.x)}, 0 ≤ x2 ≤ ${fmt(initialUpper.y)}")
    report.line("Точка ${pair(m.target)} даёт f = 0 без ограничений и нарушает условия обеих моделей.")

    report.section("Задание 2. Модель E — решение методом Лагранжа")
    val e = solveEquality(m)
    report.line("Условный минимум x* = ${pair(e.point)}, f* = ${fmt(m.value(e.point))}")
    report.line("Множитель Лагранжа ν = ${fmt(e.multiplier)}")

    report.section("Задание 3. Модель E — проверка решения")
    val independent = bySubstitution(m)
    check((e.point - independent.point).norm() <= EPS && abs(e.multiplier - independent.multiplier) <= EPS &&
        abs(m.value(e.point) - m.value(independent.point)) <= EPS)
    report.line("Проверка подстановкой x1 = x2: x* = ${pair(independent.point)}, ν = ${fmt(independent.multiplier)}, f* = ${fmt(m.value(independent.point))}")
    report.table(listOf("Проверка", "Невязка", "Допуск"), listOf(
        listOf("Равенство команд", fmt(e.feasibility), fmt(EPS)),
        listOf("Стационарность", fmt(e.stationarity), fmt(EPS))
    ))

    report.section("Задание 4. Модель R — проекционный градиентный спуск")
    val uppers = listOf(initialUpper, m.bounds(m.level), m.bounds(m.level + 0.5))
    val histories = uppers.map { descent(m, it) }
    val initial = histories.first()
    report.line("Старт x = ${pair(initial.first().x)}, шаг α = ${fmt(STEP)}")
    report.table(listOf("Шаг", "Текущая x", "Градиент", "Пробная y", "Проекция", "f после шага", "||G|| после шага"),
        initial.zipWithNext().map { (before, after) ->
            listOf(after.number.toString(), pair(before.x), pair(m.gradient(before.x)), pair(before.trial),
                pair(after.x), fmt(after.value), fmt(after.residual))
        })
    val last = initial.last()
    val exact = project(m.target, initialUpper)
    val reason = if (last.residual <= 1e-5) "достигнут допуск" else "лимит 1000 шагов"
    report.line("Итог спуска: x = ${pair(last.x)}, f = ${fmt(last.value)}, шагов: ${last.number}, $reason")
    report.line("Точный минимум: x* = ${pair(exact)}, f* = ${fmt(m.value(exact))}")
    report.line("Расстояние до x*: ${fmt((last.x - exact).norm())}, разница по f: ${fmt(abs(last.value - m.value(exact)))}")
    report.line("Обычная норма градиента: ${fmt(m.gradient(last.x).norm())}")
    report.line("Проекционная невязка: ${fmt(last.residual)}, допуск: 1e-5")

    report.section("Задание 5. Активность ограничений и изменение границы")
    report.line("Запасы в итоговой точке базового запуска")
    val activeBounds = active(last.x, initialUpper)
    report.table(listOf("Ограничение", "Координата", "Граница", "Запас", "Активно"),
        slacks(last.x, initialUpper).map { bound ->
            listOf(bound.name, fmt(bound.coordinate), fmt(bound.limit), fmt(bound.slack),
                if (bound in activeBounds) "да" else "нет")
        })
    report.line()
    report.table(listOf("U2", "Точка спуска", "Точный минимум", "f*", "||G||", "Шаги", "Активны"),
        uppers.zip(histories).map { (upper, history) ->
            val end = history.last()
            val minimum = project(m.target, upper)
            listOf(fmt(upper.y), pair(end.x), pair(minimum), fmt(m.value(minimum)), fmt(end.residual),
                end.number.toString(), active(end.x, upper).joinToString { it.name }.ifEmpty { "нет" })
        })

    report.section("Задание 6. Анализ результатов")
    report.line("В модели E оптимальная общая команда равна ${fmt(e.point.x)}.")
    report.line("В модели R проекция удерживает второй привод на границе ${fmt(initialUpper.y)}.")
    report.line("Когда U2 достигает ${fmt(m.level)}, оба привода получают желаемые команды и f* = 0.")

    report.section("Сохранённые файлы")
    report.line("out/result.txt — протокол, out/run_1.csv–out/run_3.csv — шаги спуска")
    report.line("out/figure_1.png — модель E, out/figure_2.png — модель R")
    report.save(File(out, "result.txt"))
    for ((i, upper) in uppers.withIndex()) {
        val history = histories[i]
        File(out, "run_${i + 1}.csv").bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine("k,x1,x2,y1,y2,projected1,projected2,f,G,trial_violations")
            for (s in history) {
                val violations = slacks(s.trial,upper).filter { it.slack < 0 }.joinToString("|") { it.name }
                writer.appendLine(listOf(s.number,s.x.x,s.x.y,s.trial.x,s.trial.y,s.next.x,s.next.y,s.value,s.residual,violations).joinToString(","))
            }
        }
    }
    drawFigures(m, e.point, initialUpper, initial, out)
}
