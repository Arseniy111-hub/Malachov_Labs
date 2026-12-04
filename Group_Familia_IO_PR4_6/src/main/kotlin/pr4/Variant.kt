package pr4

private val coefficients = listOf(
    Triple(1.0, 3.0, 0.5), Triple(2.0, 4.0, -0.5), Triple(1.0, 4.0, -0.5),
    Triple(2.0, 3.0, 0.5), Triple(3.0, 4.0, 0.5), Triple(1.0, 2.0, -0.5),
    Triple(2.0, 4.0, 0.5), Triple(2.0, 3.0, -0.5), Triple(3.0, 4.0, -0.5),
    Triple(1.0, 3.0, -0.5)
)

class Variant(val z: Int, val g: Int) {
    init {
        require(z in 0..99 && g >= 1) { "Требуется 0 ≤ z ≤ 99 и g ≥ 1" }
    }

    val number = 1 + (z + (g - 1) % 10) % 10
    val r = z / 10
    val t = 1 + (g - 1) % 5
    val quadratic: Quadratic
        get() {
            val (a, b, c) = coefficients[number - 1]
            return Quadratic(a, b, c, Point(1 + r / 10.0, -1 - t / 5.0))
        }
    val m = (1 + r / 10.0 + number / 20.0) * if (number in setOf(3, 5, 7, 9)) -1 else 1
    val b = 2 + t / 5.0
    val delta = 0.1 + 0.01 * r
    val noise = if (number % 2 == 0) listOf(-1, 2, -1, 1, -2, 1) else listOf(1, -1, 2, -2, 1, -1)
    val data = (-2..3).mapIndexed { i, w -> Observation(w.toDouble(), m * w + b + delta * noise[i]) }
    val predictionAt = listOf(0.5, 1.5, -0.5, 2.5, 0.5, -1.5, 1.5, -0.5, 2.5, -1.5)[number - 1]
}
