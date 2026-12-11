package pr5

import kotlin.math.abs

data class Equality(val point: Point, val multiplier: Double, val feasibility: Double, val stationarity: Double)

fun solveEquality(m: Model): Equality {
    val (a, b, k) = m.coefficients
    val denominator = 1.0 / (2 * a) + k * k / (2.0 * b)
    require(denominator.isFinite() && denominator != 0.0)
    val nu = (m.target.x + k * m.target.y - m.rhs) / denominator
    val x = Point(m.target.x - nu / (2 * a), m.target.y - k * nu / (2 * b))
    val g = m.gradient(x)
    val stationarity = Point(g.x + nu, g.y + k * nu).norm()
    val residual = abs(x.x + k * x.y - m.rhs)
    check(x.finite() && nu.isFinite() && m.value(x).isFinite() && residual <= EPS && stationarity <= EPS)
    return Equality(x, nu, residual, stationarity)
}

fun bySubstitution(m: Model): Equality {
    val (a, b, k) = m.coefficients
    val s = (a * k * (m.rhs - m.target.x) + b * m.target.y) / (a * k * k + b)
    val x = Point(m.rhs - k * s, s)
    val nu = -m.gradient(x).x
    val g = m.gradient(x)
    return Equality(x, nu, abs(x.x + k * x.y - m.rhs), Point(g.x + nu, g.y + k * nu).norm())
}
