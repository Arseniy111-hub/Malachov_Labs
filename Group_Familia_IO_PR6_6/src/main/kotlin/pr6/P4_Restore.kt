package pr6

data class Selection(val bits: IntArray, val weight: Int, val value: Long)

fun restore(items: List<Module>, capacity: Int, table: Array<LongArray>): Selection {
    val bits = IntArray(items.size)
    var c = capacity
    for (i in items.indices) {
        if (items[i].weight <= c && table[i][c] > table[i + 1][c]) {
            bits[i] = 1
            c -= items[i].weight
        }
    }
    var weight = 0
    var value = 0L
    for (i in bits.indices) {
        if (bits[i] == 1) {
            weight += items[i].weight
            value += items[i].value
        }
    }
    check(weight <= capacity && capacity - weight == c && value == table[0][capacity])
    return Selection(bits, weight, value)
}
