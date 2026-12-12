package pr6

data class Module(val weight: Int, val value: Int) {
    init { require(weight > 0 && value > 0) }
}

object Stand {
    const val z = 27
    const val g = 9
    const val variant = 1 + (z + g - 1) % 10
    const val r = z / 10
    const val t = 1 + (g - 1) % 5
    const val capacity = 7 + (t - 1) / 2
    val modules = listOf(
        Module(3, 8 + r), Module(4, 12 + t),
        Module(5, 13 + r + t), Module(2, 7 + 2 * r + t)
    )
}
