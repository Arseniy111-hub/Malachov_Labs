package pr4

object Variant {
    const val z = 27
    const val g = 9
    const val number = 1 + (z + g - 1) % 10
    const val r = z / 10
    const val t = 1 + (g - 1) % 5

    val quadratic = Quadratic(
        a = 1.0, b = 2.0, c = -0.5,
        minimum = Point(1 + r / 10.0, -1 - t / 5.0)
    )

    const val m = 1 + r / 10.0 + number / 20.0
    const val b = 2 + t / 5.0
    const val delta = 0.1 + 0.01 * r
    const val predictionAt = -1.5
    val noise = listOf(-1, 2, -1, 1, -2, 1)
    val data = (-2..3).mapIndexed { i, w ->
        Observation(w.toDouble(), m * w + b + delta * noise[i])
    }
}
