package pr6

fun enumerate(
    items: List<Module>,
    capacity: Int,
    visit: ((IntArray, Long, Long) -> Unit)? = null
): Long {
    require(capacity >= 0)
    val bits = IntArray(items.size)
    var best = 0L
    while (true) {
        var weight = 0L
        var value = 0L
        for (i in bits.indices) {
            if (bits[i] == 1) {
                weight += items[i].weight
                value += items[i].value
            }
        }
        if (weight <= capacity && value > best) best = value
        visit?.invoke(bits, weight, value)
        var i = bits.lastIndex
        while (i >= 0 && bits[i] == 1) {
            bits[i] = 0
            i--
        }
        if (i < 0) return best
        bits[i] = 1
    }
}
