package pr2

data class VariantRow(val a: Int, val b: Int, val c1: Int, val c2: Int, val p0: Int, val q0: Int, val h0: Int)

private val variantTable = mapOf(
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

    fun production() = ProductionProblem(
        c = doubleArrayOf(row.c1.toDouble(), row.c2.toDouble()),
        a = arrayOf(doubleArrayOf(row.a.toDouble(), 1.0), doubleArrayOf(1.0, row.b.toDouble()), doubleArrayOf(1.0, 1.0)),
        b = doubleArrayOf(b1.toDouble(), b2.toDouble(), b3.toDouble()),
        names = listOf("Станочное время", "Труд", "Сырьё"),
        units = listOf("ч", "чел·ч", "кг"),
    )

    fun transportation(): TransportProblem {
        val s = intArrayOf(16 + r, 20 + t, 24 + v)
        val d = intArrayOf(10 + t, 15 + r, 16 + v + v % 3)
        val k = intArrayOf(3, 2, 4)
        val base = Array(3) { i -> DoubleArray(3) { j -> (k[i] * (3 - j) + 2 * (j + 1) + v + r + t).toDouble() } }
        val even = v % 2 == 0
        val costs = if (even) Array(3) { i -> DoubleArray(3) { j -> base[j][i] } } else base
        val supply = (if (even) d else s).map(Int::toDouble).toMutableList()
        val demand = (if (even) s else d).map(Int::toDouble).toMutableList()
        val sources = MutableList(3) { "Хранилище ${it + 1}" }
        val destinations = MutableList(3) { "Лаборатория ${it + 1}" }
        val sumSupply = supply.sum()
        val sumDemand = demand.sum()
        val balanced = when {
            sumSupply + EPS < sumDemand -> {
                supply += sumDemand - sumSupply
                sources += if (even) "Следующий период" else "Дополнительный отправитель"
                Array(costs.size + 1) { i -> if (i < costs.size) costs[i].copyOf() else DoubleArray(costs[0].size) }
            }
            sumDemand + EPS < sumSupply -> {
                demand += sumSupply - sumDemand
                destinations += "Резерв"
                Array(costs.size) { i -> costs[i] + 0.0 }
            }
            else -> costs
        }
        return TransportProblem(balanced, supply.toDoubleArray(), demand.toDoubleArray(), sources, destinations, even)
    }

    fun assignment(): AssignmentProblem {
        val base = arrayOf(
            intArrayOf(12, 19, 13, 5), intArrayOf(9, 9, 4, 4), intArrayOf(12, 4, 16, 19), intArrayOf(19, 7, 4, 13),
            intArrayOf(18, 19, 15, 8), intArrayOf(4, 5, 19, 17), intArrayOf(4, 18, 7, 5), intArrayOf(11, 9, 18, 11),
            intArrayOf(5, 18, 8, 15), intArrayOf(18, 18, 14, 18), intArrayOf(4, 14, 9, 11), intArrayOf(10, 13, 15, 4),
            intArrayOf(8, 13, 11, 17), intArrayOf(19, 10, 6, 7), intArrayOf(14, 19, 15, 8), intArrayOf(15, 11, 4, 16),
            intArrayOf(17, 9, 5, 6), intArrayOf(9, 6, 10, 19), intArrayOf(5, 16, 11, 19), intArrayOf(12, 19, 10, 13),
            intArrayOf(11, 6, 17, 12), intArrayOf(10, 6, 4, 19), intArrayOf(4, 8, 6, 14), intArrayOf(6, 11, 17, 11),
            intArrayOf(11, 12, 5, 5), intArrayOf(18, 5, 16, 8), intArrayOf(6, 13, 7, 15), intArrayOf(13, 7, 18, 14),
            intArrayOf(19, 11, 13, 15), intArrayOf(18, 17, 16, 7), intArrayOf(17, 19, 19, 5), intArrayOf(13, 19, 16, 17),
            intArrayOf(10, 19, 18, 19), intArrayOf(11, 13, 5, 13), intArrayOf(19, 4, 8, 10), intArrayOf(6, 11, 13, 10),
            intArrayOf(7, 18, 11, 12), intArrayOf(16, 12, 8, 12), intArrayOf(10, 4, 17, 18), intArrayOf(4, 7, 17, 19),
        )
        val matrix = Array(4) { i -> base[(v - 1) * 4 + i].map(Int::toDouble).toDoubleArray() }
        matrix[0].indices.forEach { j -> matrix[0][j] += r }
        matrix.indices.forEach { i -> matrix[i][3] += t }
        return AssignmentProblem(matrix)
    }

    companion object {
        fun lastTwoDigits(recordBook: String): Int {
            val digits = recordBook.filter { it in '0'..'9' }
            require(digits.isNotEmpty()) { "в номере зачётной книжки нет цифр" }
            return digits.takeLast(2).toInt()
        }
    }
}
