package pr1

data class VariantRow(val a: Int, val b: Int, val c1: Int, val c2: Int, val p0: Int, val q0: Int, val h0: Int)

val variantTable = mapOf(
    1 to VariantRow(2, 3, 3, 4, 4, 3, 2),
    2 to VariantRow(3, 2, 5, 3, 5, 4, 3),
    3 to VariantRow(2, 4, 4, 5, 6, 3, 4),
    4 to VariantRow(4, 2, 5, 4, 4, 5, 2),
    5 to VariantRow(3, 3, 4, 5, 5, 5, 3),
    6 to VariantRow(2, 5, 3, 6, 7, 4, 4),
    7 to VariantRow(5, 2, 6, 3, 6, 6, 2),
    8 to VariantRow(3, 4, 5, 6, 7, 5, 4),
    9 to VariantRow(4, 3, 6, 5, 8, 5, 3),
    10 to VariantRow(4, 4, 5, 7, 8, 6, 5),
)

class Variant(val z: Int, val g: Int) {
    init {
        require(z in 0..99) { "z должно быть в диапазоне 00..99" }
        require(g >= 1) { "g должно быть не меньше 1" }
    }

    val v = 1 + (z + g - 1) % 10
    val r = z / 10
    val t = 1 + (g - 1) % 5
    val row = variantTable.getValue(v)
    val p = row.p0 + r
    val q = row.q0 + t
    val h = row.h0 + r + t
    val b1 = row.a * p + q
    val b2 = p + row.b * q
    val b3 = p + q + h

    fun toProblem() = LinearProblem(
        c = listOf(row.c1, row.c2).map(Int::toFraction),
        a = listOf(listOf(row.a, 1), listOf(1, row.b), listOf(1, 1)).map { it.map(Int::toFraction) },
        b = listOf(b1, b2, b3).map(Int::toFraction),
        resources = listOf(Resource("Станочное время", "ч"), Resource("Труд", "чел·ч"), Resource("Сырьё", "кг")),
    )

    companion object {
        fun lastTwoDigits(recordBook: String): Int {
            val digits = recordBook.filter { it in '0'..'9' }
            require(digits.isNotEmpty()) { "в номере зачётной книжки нет цифр" }
            return digits.takeLast(2).toInt()
        }
    }
}
