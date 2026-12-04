package pr3

import kotlin.system.exitProcess

fun main(args: Array<String>) {
    try {
        require(args.isEmpty() || args.size == 2) { "Укажите два аргумента: номер зачётной книжки и номер в списке" }
        val digits = (args.getOrNull(0) ?: "27").filter { it in '0'..'9' }.takeLast(2)
        require(digits.isNotEmpty()) { "В номере зачётной книжки нет цифр" }
        solve(Variant(digits.toInt(), args.getOrNull(1)?.toInt() ?: 9))
    } catch (e: IllegalArgumentException) {
        System.err.println("Ошибка ввода: ${e.message}")
        exitProcess(1)
    }
}
