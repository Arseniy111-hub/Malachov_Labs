package pr6

fun buildTable(items: List<Module>, capacity: Int): Array<LongArray> {
    require(capacity >= 0)
    val table = Array(items.size + 1) { LongArray(capacity + 1) }
    for (i in items.indices.reversed()) {
        val item = items[i]
        val next = table[i + 1]
        for (c in 0..capacity) {
            var best = next[c]
            if (item.weight <= c) {
                val take = item.value + next[c - item.weight]
                if (take > best) best = take
            }
            table[i][c] = best
        }
    }
    return table
}
