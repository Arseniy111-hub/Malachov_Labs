package pr6

import java.io.File

fun main() {
    val out = File("out").apply { mkdirs() }
    val items = Stand.modules
    val w = Stand.capacity
    val j = buildTable(items, w)
    val selected = restore(items, w, j)
    val vectors = mutableListOf<String>()
    var highest = -1L
    var count = 0
    val log = buildString {
        appendLine("ПР 6. Выставочный стенд. z=${Stand.z}, g=${Stand.g}, V=${Stand.variant}, r=${Stand.r}, t=${Stand.t}, W=$w")
        for ((i, item) in items.withIndex()) appendLine("Модуль ${i+1}: площадь ${item.weight}, ценность ${item.value}")
        appendLine("i / c: " + (0..w).joinToString(" "))
        for (i in j.indices.reversed()) appendLine("${i+1}: " + j[i].joinToString(" "))
        appendLine("J(1,$w) = ${j[0][w]}")
        val hand = listOf(Triple(4, 1, 0L), Triple(3, 7, 34L), Triple(1, 8, 34L))
        for ((i,c,expected) in hand) {
            check(j[i-1][c] == expected)
            appendLine("J($i,$c) = ${j[i-1][c]}, ручной расчёт $expected")
        }
        val totalWeight = items.sumOf { it.weight }
        val totalValue = items.sumOf { it.value.toLong() }
        check(buildTable(items, 0)[0][0] == 0L)
        check(buildTable(items, totalWeight)[0][totalWeight] == totalValue)
        appendLine("Граничные проверки: W=0, J=0; W=$totalWeight, J=$totalValue.")
        val chosen = selected.bits.indices.filter { selected.bits[it] == 1 }
        check(chosen.distinct().size == chosen.size)
        appendLine(chosen.joinToString { "демонстрационный модуль ${it + 1}" })
        val vector = selected.bits.joinToString("")
        appendLine("x=$vector, площадь=${selected.weight}, F=${selected.value}, свободно=${w-selected.weight}")
        appendLine("Вектор | площадь | ценность | допустим")
        val best = enumerate(items,w) { bits, weight, value ->
            count++
            val x = bits.joinToString("")
            appendLine("$x | $weight | $value | " + if (weight <= w) "да" else "нет")
            if (weight <= w && value >= highest) {
                if (value > highest) vectors.clear()
                highest = value
                vectors.add(x)
            }
        }
        check(count == 16 && best == j[0][w] && vector in vectors)
        appendLine("Оптимальные наборы перебора: ${vectors.joinToString()}, F=$best")
        appendLine("Проверены допустимость, уникальность номеров и совпадение обоих методов.")
    }
    val rows = experiments()
    saveBenchmarks(File(out, "experiments.csv"), rows)
    val report = log + "Kotlin ${KotlinVersion.CURRENT}, JVM ${System.getProperty("java.runtime.version")}, ${System.getProperty("os.name")}\n" +
        File(out,"experiments.csv").readText()
    File(out,"result.txt").writeText(report, Charsets.UTF_8)
    print(report)
    drawPlots(rows, out)
}
