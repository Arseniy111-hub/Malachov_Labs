package pr3

private data class Base(val costs: List<Int>, val effects: List<Int>, val budget: Int)

private val variants = listOf(
    Base(listOf(5, 2, 6, 2), listOf(13, 4, 7, 12), 14),
    Base(listOf(5, 2, 2, 3), listOf(12, 7, 4, 8), 9),
    Base(listOf(7, 3, 4, 4), listOf(7, 6, 14, 5), 16),
    Base(listOf(7, 6, 4, 2), listOf(5, 8, 4, 6), 17),
    Base(listOf(7, 5, 2, 5), listOf(11, 12, 10, 13), 10),
    Base(listOf(6, 6, 6, 3), listOf(8, 5, 13, 4), 19),
    Base(listOf(2, 2, 5, 3), listOf(12, 8, 13, 12), 10),
    Base(listOf(3, 6, 3, 7), listOf(12, 9, 7, 11), 10),
    Base(listOf(5, 3, 4, 3), listOf(8, 14, 14, 5), 13),
    Base(listOf(3, 5, 4, 2), listOf(8, 13, 11, 10), 12),
)

class Variant(val z: Int, val g: Int) {
    init {
        require(z in 0..99 && g >= 1) { "Требуется 0 ≤ z ≤ 99 и g ≥ 1" }
    }

    val number = 1 + (z + (g - 1) % 10) % 10
    val r = z / 10
    val t = 1 + (g - 1) % 5
    private val base = variants[number - 1]
    val costs = base.costs.map { t * it }
    val effects = base.effects.map { (r + 1) * it }
    val budget = t * base.budget

    val condition = when (number) {
        1 -> "x3 <= x2"
        2 -> "x1 + x3 <= 1"
        3 -> "x1 + x3 = 1"
        4 -> "x1 + x3 >= 1"
        5 -> "x2 = x4"
        6 -> "x1 + x2 + x3 + x4 <= 2"
        7 -> "x1 + x2 + x3 + x4 >= 2"
        8 -> "x1 + x2 + x3 + x4 = 2"
        9 -> "x1 <= x2 + x4"
        else -> "x1 + x3 <= 1 + x2"
    }

    fun permits(x: List<Int>): Boolean = when (number) {
        1 -> x[2] <= x[1]
        2 -> x[0] + x[2] <= 1
        3 -> x[0] + x[2] == 1
        4 -> x[0] + x[2] >= 1
        5 -> x[1] == x[3]
        6 -> x.sum() <= 2
        7 -> x.sum() >= 2
        8 -> x.sum() == 2
        9 -> x[0] <= x[1] + x[3]
        else -> x[0] + x[2] <= 1 + x[1]
    }
}
