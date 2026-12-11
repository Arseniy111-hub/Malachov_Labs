package pr5

import kotlin.math.abs

fun clip(value: Double, upper: Double): Double = when {
    value < 0 -> 0.0
    value > upper -> upper
    else -> value
}
fun project(x: Point, upper: Point) = Point(clip(x.x, upper.x), clip(x.y, upper.y))
data class Bound(val name: String, val coordinate: Double, val limit: Double, val slack: Double)
fun slacks(x: Point, upper: Point) = listOf(
    Bound("x1 >= 0", x.x, 0.0, x.x), Bound("x1 <= U1", x.x, upper.x, upper.x - x.x),
    Bound("x2 >= 0", x.y, 0.0, x.y), Bound("x2 <= U2", x.y, upper.y, upper.y - x.y)
)
fun active(x: Point, upper: Point): List<Bound> {
    val bounds = slacks(x, upper)
    require(bounds.all { it.slack >= -EPS })
    return bounds.filter { abs(it.slack) <= EPS }
}
data class Step(val number: Int, val x: Point, val trial: Point, val next: Point, val value: Double, val residual: Double)
fun descent(m: Model, upper: Point): List<Step> {
    val history = mutableListOf<Step>()
    var x = upper
    for (number in 0..1000) {
        val trial = x - m.gradient(x) * STEP
        val next = project(trial, upper)
        val residual = (x - next).norm() / STEP
        val value = m.value(x)
        check(x.finite() && trial.finite() && value.isFinite() && residual.isFinite())
        history.add(Step(number, x, trial, next, value, residual))
        if (residual <= 1e-5 && slacks(x, upper).all { it.slack >= -EPS }) break
        x = next
    }
    return history
}
