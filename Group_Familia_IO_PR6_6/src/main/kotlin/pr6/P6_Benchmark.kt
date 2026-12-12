package pr6

import java.io.File

private const val SAMPLES = 7
private const val DP_BATCH = 256
@Volatile private var sink = 0L

data class Measurement(val n: Int, val capacity: Int, val bruteBatch: Int,
                       val best: Long, val dpUs: Double, val bruteUs: Double) {
    val subsets = 1L shl n
    val states = n * (capacity + 1)
    val cells = (n + 1) * (capacity + 1)
    val bytes = 8L * cells
}

private fun medianMicros(batch: Int, solve: () -> Long): Double {
    repeat(batch) { sink = solve() }
    val durations = DoubleArray(SAMPLES)
    for (sample in durations.indices) {
        var sum = 0L
        val start = System.nanoTime()
        repeat(batch) { sum += solve() }
        val elapsed = System.nanoTime() - start
        sink = sum
        durations[sample] = elapsed.toDouble() / batch / 1000
    }
    durations.sort()
    return durations[SAMPLES / 2]
}

fun experiments(): List<Measurement> {
    val sizes = listOf(8 to 100, 12 to 100, 16 to 100, 12 to 50, 12 to 200)
    return sizes.map { (n, capacity) ->
        val items = (1..n).map { i ->
            Module(1 + (17 * i + Stand.variant + Stand.r) % 50,
                   1 + (13 * i + 3 * Stand.variant + 2 * Stand.r + Stand.t) % 100)
        }
        val best = buildTable(items, capacity)[0][capacity]
        check(best == enumerate(items, capacity))
        val batch = 65536 / (1 shl n)
        val dpUs = medianMicros(DP_BATCH) { buildTable(items, capacity)[0][capacity] }
        val bruteUs = medianMicros(batch) { enumerate(items, capacity) }
        Measurement(n, capacity, batch, best, dpUs, bruteUs)
    }
}

fun saveBenchmarks(file: File, rows: List<Measurement>) {
    file.bufferedWriter(Charsets.UTF_8).use { writer ->
        writer.appendLine("n,W,subsets,states,cells,bytes,best,dp_us,brute_us,dp_batch,brute_batch,samples")
        for (r in rows) writer.appendLine(listOf(r.n, r.capacity, r.subsets, r.states, r.cells, r.bytes,
            r.best, r.dpUs, r.bruteUs, DP_BATCH, r.bruteBatch, SAMPLES).joinToString(","))
    }
}
