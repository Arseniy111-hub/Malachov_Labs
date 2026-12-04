package pr4

import kotlin.math.hypot

data class Point(val x: Double, val y: Double) {
    operator fun plus(other: Point) = Point(x + other.x, y + other.y)
    operator fun minus(other: Point) = Point(x - other.x, y - other.y)
    operator fun times(scale: Double) = Point(x * scale, y * scale)
    fun norm() = hypot(x, y)
    fun isFinite() = x.isFinite() && y.isFinite()
}

interface Objective {
    fun value(point: Point): Double
    fun gradient(point: Point): Point
}

data class Quadratic(val a: Double, val b: Double, val c: Double, val minimum: Point) : Objective {
    override fun value(point: Point): Double {
        val (u, v) = point - minimum
        return a * u * u + 2 * c * u * v + b * v * v
    }

    override fun gradient(point: Point): Point {
        val (u, v) = point - minimum
        return Point(2 * a * u + 2 * c * v, 2 * c * u + 2 * b * v)
    }
}

data class Observation(val w: Double, val y: Double)

class LeastSquares(val data: List<Observation>) : Objective {
    fun predict(beta: Point, w: Double) = beta.x * w + beta.y

    override fun value(point: Point): Double = data.sumOf { (w, y) ->
        val error = predict(point, w) - y
        error * error
    }

    override fun gradient(point: Point): Point {
        var slope = 0.0
        var intercept = 0.0
        for ((w, y) in data) {
            val error = predict(point, w) - y
            slope += w * error
            intercept += error
        }
        return Point(2 * slope, 2 * intercept)
    }
}

data class State(val k: Int, val point: Point, val value: Double, val gradient: Point) {
    val gradientNorm = gradient.norm()
}

enum class Stop(val label: String) {
    GRADIENT("норма градиента ≤ допуска"),
    LIMIT("лимит шагов"),
    NOT_FINITE("неконечное число"),
    OVERFLOW("значение функции > 10^12")
}

data class Descent(val alpha: Double, val tolerance: Double, val history: List<State>, val stop: Stop) {
    val last get() = history.last()
}

fun descend(objective: Objective, start: Point, alpha: Double, tolerance: Double, limit: Int = 10_000): Descent {
    val history = mutableListOf<State>()
    var point = start
    for (k in 0..limit) {
        val state = State(k, point, objective.value(point), objective.gradient(point))
        history.add(state)
        val stop = when {
            !point.isFinite() || !state.value.isFinite() || !state.gradientNorm.isFinite() -> Stop.NOT_FINITE
            state.value > 1e12 -> Stop.OVERFLOW
            state.gradientNorm <= tolerance -> Stop.GRADIENT
            k == limit -> Stop.LIMIT
            else -> null
        }
        if (stop != null) return Descent(alpha, tolerance, history, stop)
        point -= state.gradient * alpha
    }
    error("Лимит итераций должен быть неотрицательным")
}
