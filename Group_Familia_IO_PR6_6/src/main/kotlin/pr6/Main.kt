package pr6

import java.io.File
import java.io.PrintStream
import java.util.Locale

fun main() {
    System.setOut(PrintStream(System.out, true, Charsets.UTF_8))
    val out = File("out").apply { mkdirs() }
    val items = Stand.modules
    val w = Stand.capacity
    val report = Report()
    report.line("ЛР 6. Динамическое программирование")
    report.section("Задание 1. Вариант и модель выставочного стенда")
    report.line("z = ${Stand.z}, g = ${Stand.g}, V = ${Stand.variant}, r = ${Stand.r}, t = ${Stand.t}")
    report.line("Доступная площадь W = $w, каждый модуль можно выбрать один раз.")
    report.table(listOf("Модуль", "Площадь", "Ценность"), items.mapIndexed { i, item ->
        listOf((i + 1).toString(), item.weight.toString(), item.value.toString())
    })

    report.section("Задание 2. Таблица Беллмана")
    val j = buildTable(items, w)
    report.line("J(i, c) — наибольшая ценность модулей с номера i при остатке площади c.")
    report.table(listOf("i / c") + (0..w).map(Int::toString), j.indices.reversed().map { i ->
        listOf((i + 1).toString()) + j[i].map(Long::toString)
    })
    report.line("Оптимальная ценность J(1, $w) = ${j[0][w]}.")

    report.section("Задание 3. Проверка табличного алгоритма")
    val hand = listOf(Triple(4, 1, 0L), Triple(3, 7, 34L), Triple(1, 8, 34L))
    report.table(listOf("Ячейка", "Вручную", "Программа"), hand.map { (i, c, expected) ->
        val actual = j[i - 1][c]
        check(actual == expected)
        listOf("J($i, $c)", expected.toString(), actual.toString())
    })
    val totalWeight = items.sumOf { it.weight }
    val totalValue = items.sumOf { it.value.toLong() }
    check(buildTable(items, 0)[0][0] == 0L)
    check(buildTable(items, totalWeight)[0][totalWeight] == totalValue)
    report.line("При W = 0 ценность равна 0. При W = $totalWeight помещаются все модули, ценность = $totalValue.")

    report.section("Задание 4. Восстановление оптимального набора")
    val selected = restore(items, w, j)
    val chosen = selected.bits.indices.filter { selected.bits[it] == 1 }
    check(chosen.distinct().size == chosen.size)
    val vector = selected.bits.joinToString("")
    report.line("Выбраны: " + chosen.joinToString { "демонстрационный модуль ${it + 1}" })
    report.line("Вектор $vector, занято ${selected.weight} из $w, свободно ${w - selected.weight}.")
    report.line("Ценность набора F = ${selected.value} совпадает с J(1, $w).")

    report.section("Задание 5. Проверка полным перебором")
    val combinations = mutableListOf<List<String>>()
    val vectors = mutableListOf<String>()
    var highest = -1L
    val best = enumerate(items, w) { bits, weight, value ->
        val x = bits.joinToString("")
        val feasible = weight <= w
        combinations.add(listOf(x, weight.toString(), value.toString(), if (feasible) "да" else "нет"))
        if (feasible && value >= highest) {
            if (value > highest) vectors.clear()
            highest = value
            vectors.add(x)
        }
    }
    check(combinations.size == 16 && best == j[0][w] && vector in vectors)
    report.table(listOf("Вектор", "Площадь", "Ценность", "Допустим"), combinations)
    report.line("Оптимум перебора F = $best, наборы: ${vectors.joinToString()}. Результаты совпали.")

    report.section("Задание 6. Эксперименты по времени и памяти")
    report.line("Kotlin ${KotlinVersion.CURRENT}, JVM ${System.getProperty("java.runtime.version")}, ${System.getProperty("os.name")}")
    val rows = experiments()
    report.line("Медианы семи замеров после прогрева, время одного запуска в микросекундах.")
    report.table(listOf("n", "W", "Наборов", "Состояний", "Ячеек", "Байт", "F*", "ДП, мкс", "Перебор, мкс"),
        rows.map { r ->
            listOf(r.n, r.capacity, r.subsets, r.states, r.cells, r.bytes, r.best).map { it.toString() } +
                listOf(String.format(Locale.ROOT, "%.3f", r.dpUs), String.format(Locale.ROOT, "%.3f", r.bruteUs))
        })
    report.line("F* совпадает для обоих методов во всех пяти случаях.")

    report.section("Задание 7. Анализ результатов")
    report.line("Модули ${chosen.joinToString { (it + 1).toString() }} дают $best балла. Свободная площадь: ${w - selected.weight}.")
    report.line("С ростом W ширина таблицы увеличивается, а число наборов перебора при том же n остаётся равным 2ⁿ.")
    report.line("При росте n количество строк таблицы растёт линейно, а число наборов удваивается на каждом шаге.")

    report.section("Сохранённые файлы")
    report.line("out/result.txt — протокол, out/experiments.csv — замеры и размеры пакетов")
    report.line("out/figure_1.png — сравнение по n, out/figure_2.png — время и память по W")
    saveBenchmarks(File(out, "experiments.csv"), rows)
    report.save(File(out, "result.txt"))
    drawPlots(rows, out)
}
