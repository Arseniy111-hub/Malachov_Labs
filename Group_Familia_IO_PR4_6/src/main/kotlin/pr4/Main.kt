package pr4

import java.io.File
import java.io.PrintStream
import java.util.Locale
import kotlin.math.abs
import kotlin.system.exitProcess
import org.apache.commons.math3.stat.regression.SimpleRegression

fun fmt(value: Double) = String.format(Locale.ROOT, "%.10g", value)
private fun Point.show() = "(${fmt(x)}; ${fmt(y)})"

fun main(args: Array<String>) {
    System.setOut(PrintStream(System.out, true, Charsets.UTF_8))
    System.setErr(PrintStream(System.err, true, Charsets.UTF_8))
    try {
        require(args.isEmpty() || args.size == 2) { "Ожидаются номер зачётной книжки и номер в списке" }
        val digits = (args.getOrNull(0) ?: "27").filter { it in '0'..'9' }.takeLast(2)
        require(digits.isNotEmpty()) { "В номере зачётной книжки нет цифр" }
        solve(Variant(digits.toInt(), args.getOrNull(1)?.trim()?.toInt() ?: 9), File("out"))
    } catch (e: IllegalArgumentException) {
        System.err.println("Ошибка: ${e.message}")
        exitProcess(1)
    }
}

private fun solve(variant: Variant, out: File) {
    val f = variant.quadratic
    val center = f.minimum
    val start = center + Point(2.0, 1.0)
    val runs = listOf(
        descend(f, start, 0.01, 1e-3),
        descend(f, start, 0.1, 1e-3),
        descend(f, start, 0.6, 1e-3),
        descend(f, center + Point(-2.0, 3.0), 0.1, 1e-3),
        descend(f, center + Point(4.0, -2.0), 0.1, 1e-3),
        descend(f, start, 0.1, 1e-5)
    )
    val small = descend(f, start, 1e-12, 1e-3, 1)
    val first = small.history.first()
    val last = small.last
    val distance = (last.point - first.point).norm()
    val change = abs(last.value - first.value)
    val sse = LeastSquares(variant.data)
    val fit = descend(sse, Point(0.0, 0.0), 0.02, 1e-5)
    val regression = SimpleRegression(true)
    for ((w, y) in variant.data) regression.addData(w, y)
    val reference = Point(regression.slope, regression.intercept)

    out.mkdirs()
    runs.forEachIndexed { i, run -> writeHistory(File(out, "run_${i + 1}.csv"), run) }
    writeHistory(File(out, "sse.csv"), fit)
    Plots.contours(File(out, "figure_1.png"), f, runs)
    Plots.progress(File(out, "figure_2.png"), runs)
    Plots.regression(File(out, "figure_3.png"), sse, fit.last.point)

    val report = buildString {
        appendLine("Практическая работа № 4. Численные методы безусловной оптимизации")
        appendLine("Kotlin ${KotlinVersion.CURRENT}, JVM ${System.getProperty("java.version")}")
        appendLine("z=${variant.z}, g=${variant.g}, V=${variant.number}, r=${variant.r}, t=${variant.t}")
        appendLine("A=${fmt(f.a)}, B=${fmt(f.b)}, C=${fmt(f.c)}, AB−C²=${fmt(f.a * f.b - f.c * f.c)}, x*=${center.show()}")
        appendLine("Первые точки базового запуска:")
        runs[1].history.take(3).forEach { appendLine(it.describe()) }
        appendLine()
        appendLine("№ | старт | α | εg | k | x | f | ||∇f|| | ||x−x*|| | остановка")
        runs.forEachIndexed { i, run ->
            val end = run.last
            appendLine("${i + 1} | ${run.history.first().point.show()} | ${run.alpha} | ${run.tolerance} | ${end.k} | " +
                "${end.point.show()} | ${fmt(end.value)} | ${fmt(end.gradientNorm)} | " +
                "${fmt((end.point - center).norm())} | ${run.stop.label}")
        }
        appendLine()
        appendLine("Один шаг при α=10^−12: ||Δx||=${fmt(distance)}; |Δf|=${fmt(change)}; " +
            "||∇f||=${fmt(last.gradientNorm)}; ||x−x*||=${fmt((last.point - center).norm())}")
        appendLine("||Δx|| ≤ 10^−8: ${distance <= 1e-8}; |Δf| ≤ 10^−8: ${change <= 1e-8}")
        appendLine()
        appendLine("Наблюдения: m=${fmt(variant.m)}, b=${fmt(variant.b)}, δ=${fmt(variant.delta)}")
        appendLine("w | η | y | прогноз после первого шага")
        variant.data.forEachIndexed { i, (w, y) ->
            appendLine("${fmt(w)} | ${variant.noise[i]} | ${fmt(y)} | ${fmt(sse.predict(fit.history[1].point, w))}")
        }
        appendLine("Начало спуска по SSE:")
        fit.history.take(2).forEach { appendLine(it.describe()) }
        appendLine("Спуск по SSE: ${fit.last.describe()}; ${fit.stop.label}")
        appendLine("МНК: Apache Commons Math 3.6.1, SimpleRegression(true)")
        appendLine(State(0, reference, sse.value(reference), sse.gradient(reference)).describe().substringAfter("k=0: "))
        appendLine("Прогноз при w=${fmt(variant.predictionAt)}: ${fmt(sse.predict(fit.last.point, variant.predictionAt))}")
        appendLine("Траектории и история записаны в out.")
    }
    File(out, "result.txt").writeText(report, Charsets.UTF_8)
    print(report)
}

private fun State.describe() =
    "k=$k: точка=${point.show()}, функция=${fmt(value)}, ∇=${gradient.show()}, норма=${fmt(gradientNorm)}"

private fun writeHistory(file: File, run: Descent) {
    file.bufferedWriter(Charsets.UTF_8).use { writer ->
        writer.appendLine("k,x1,x2,value,gradient_norm")
        for (state in run.history) {
            writer.appendLine("${state.k},${state.point.x},${state.point.y},${state.value},${state.gradientNorm}")
        }
    }
}
