package pr5

import kotlin.math.hypot

const val EPS = 1e-6
const val STEP = 0.2
data class Point(val x: Double, val y: Double) {
    fun norm() = hypot(x, y)
    operator fun minus(other: Point) = Point(x - other.x, y - other.y)
    operator fun times(scale: Double) = Point(x * scale, y * scale)
    fun finite() = x.isFinite() && y.isFinite()
}
data class Coefficients(val a: Int, val b: Int, val k: Int)
object Model {
    const val z = 27
    const val group = 9
    const val variant = 1 + (z + group - 1) % 10
    const val r = z / 10
    const val t = 1 + (group - 1) % 5
    val target = Point(3 + r / 10.0, 2 + t / 10.0)
    const val delta = 0.8 + 0.1 * (variant % 3)
    val coefficients = Coefficients(a = 2, b = 2, k = -1)
    val rhs = target.x + coefficients.k * target.y - delta
    val level = target.y

    fun bounds(limit: Double) = Point(target.x + 0.5, limit)

    fun value(x: Point): Double {
        val d = x - target
        return coefficients.a * d.x * d.x + coefficients.b * d.y * d.y
    }
    fun gradient(x: Point): Point {
        val d = x - target
        return Point(2 * coefficients.a * d.x, 2 * coefficients.b * d.y)
    }
}
