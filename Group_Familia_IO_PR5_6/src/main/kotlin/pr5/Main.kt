package pr5

import java.io.File
import java.util.Locale
import kotlin.math.abs

fun fmt(n: Double) = String.format(Locale.ROOT, "%.10g", n)
fun pair(p: Point) = "(" + fmt(p.x) + "; " + fmt(p.y) + ")"

fun main() {
    val m = Model
    val out = File("out").apply { mkdirs() }
    val e = solveEquality(m)
    val independent = bySubstitution(m)
    val report = StringBuilder()
    fun line(s: String) { report.appendLine(s) }
    line("z=${m.z}, g=${m.group}, V=${m.variant}, r=${m.r}, t=${m.t}")
    line("A,B,k=${m.coefficients}, (p,q)=${pair(m.target)}, b=${fmt(m.rhs)}, Δ=${fmt(m.delta)}")
    fun equalityLine(label: String, result: Equality) {
        line("$label x=${pair(result.point)}, ν=${fmt(result.multiplier)}, f=${fmt(m.value(result.point))}")
    }
    equalityLine("E, Лагранж", e)
    equalityLine("E, подстановка", independent)
    line("Невязки равенства и стационарности: ${fmt(e.feasibility)}, ${fmt(e.stationarity)}")
    check((e.point - independent.point).norm() <= EPS && abs(e.multiplier - independent.multiplier) <= EPS &&
        abs(m.value(e.point) - m.value(independent.point)) <= EPS)
    for ((i, limit) in listOf(m.level - m.delta, m.level, m.level + 0.5).withIndex()) {
        val upper = m.bounds(limit)
        val history = descent(m, upper)
        val last = history.last()
        val exact = project(m.target, upper)
        val reason = if (last.residual <= 1e-5) "достигнут допуск" else "лимит 1000 шагов"
        line("R${i+1}: U=${pair(upper)}, x=${pair(last.x)}, f=${fmt(last.value)}, шагов=${last.number}, $reason")
        line("Точный x=${pair(exact)}, f*=${fmt(m.value(exact))}, расстояние=${fmt((last.x-exact).norm())}, |Δf|=${fmt(abs(last.value-m.value(exact)))}")
        line("||grad||=${fmt(m.gradient(last.x).norm())}, ||G||=${fmt(last.residual)}, активны: ${active(last.x,upper).joinToString { it.name }.ifEmpty { "нет" }}")
        for (bound in slacks(last.x,upper)) line("${bound.name}, координата=${fmt(bound.coordinate)}, граница=${fmt(bound.limit)}, запас=${fmt(bound.slack)}")
        File(out,"run_${i+1}.csv").bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.appendLine("k,x1,x2,y1,y2,projected1,projected2,f,G,trial_violations")
            for (s in history) {
                val violations = slacks(s.trial,upper).filter { it.slack < 0 }.joinToString("|") { it.name }
                writer.appendLine(listOf(s.number,s.x.x,s.x.y,s.trial.x,s.trial.y,s.next.x,s.next.y,s.value,s.residual,violations).joinToString(","))
            }
        }
        if (i == 0) drawFigures(m, e.point, upper, history, out)
    }
    File(out,"result.txt").writeText(report.toString(), Charsets.UTF_8)
    print(report)
}
