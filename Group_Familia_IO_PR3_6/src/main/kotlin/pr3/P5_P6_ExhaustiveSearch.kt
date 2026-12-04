package pr3

import java.io.File

private data class Plan(val x: List<Int>, val cost: Int, val effect: Int, val budgetOk: Boolean, val logicOk: Boolean) {
    fun vector() = x.joinToString(",", "(", ")")
}

internal fun solve(variant: Variant) {
    val plans = mutableListOf<Plan>()
    val best0 = mutableListOf<Plan>()
    val best1 = mutableListOf<Plan>()
    for (mask in 0 until 16) {
        val x = List(4) { j -> (mask shr (3 - j)) and 1 }
        var cost = 0
        var effect = 0
        for (j in x.indices) {
            cost += variant.costs[j] * x[j]
            effect += variant.effects[j] * x[j]
        }
        val plan = Plan(x, cost, effect, cost <= variant.budget, variant.permits(x))
        plans.add(plan)
        if (plan.budgetOk) {
            updateBest(best0, plan)
            if (plan.logicOk) updateBest(best1, plan)
        }
    }

    val result = buildString {
        appendLine("Практическая работа № 3. Полный перебор булевых планов")
        appendLine("Kotlin ${KotlinVersion.CURRENT}, JVM ${System.getProperty("java.version")}")
        appendLine("z = ${variant.z.toString().padStart(2, '0')}, g = ${variant.g}")
        appendLine("(V, r, t) = (${variant.number}, ${variant.r}, ${variant.t})")
        appendLine("a = ${variant.costs}, c = ${variant.effects}, B = ${variant.budget}")
        appendLine("M0: c·x -> max, a·x <= B, xj ∈ {0, 1}")
        appendLine("M1: M0 с дополнительным условием ${variant.condition}")
        appendLine()
        appendLine("Набор     | Затраты | Эффект | Логика | M0     | M1")
        for (plan in plans) {
            val m0 = if (plan.budgetOk) "да" else "бюджет"
            val reasons = mutableListOf<String>()
            if (!plan.budgetOk) reasons.add("бюджет")
            if (!plan.logicOk) reasons.add("логика")
            val m1 = if (reasons.isEmpty()) "да" else reasons.joinToString(" и ")
            val logic = if (plan.logicOk) "да" else "нет"
            appendLine("${plan.vector()} | ${plan.cost.toString().padStart(7)} | ${plan.effect.toString().padStart(6)} | ${logic.padEnd(6)} | ${m0.padEnd(6)} | $m1")
        }
        appendLine()
        appendLine("Перебрано: ${plans.size}; допустимых в M0: ${plans.count { it.budgetOk }}; в M1: ${plans.count { it.budgetOk && it.logicOk }}")
        appendOptimum("M0", best0, variant, false)
        appendOptimum("M1", best1, variant, true)
        if (best0.isNotEmpty() && best1.isNotEmpty()) {
            appendLine("Потеря эффекта F*(M0) - F*(M1) = ${best0.first().effect - best1.first().effect}")
        }
    }
    File("out/result.txt").apply {
        parentFile.mkdirs()
        writeText(result, Charsets.UTF_8)
    }
    print(result)
}

private fun updateBest(best: MutableList<Plan>, plan: Plan) {
    val incumbent = best.firstOrNull()
    if (incumbent != null && plan.effect < incumbent.effect) return
    if (incumbent != null && plan.effect > incumbent.effect) best.clear()
    best.add(plan)
}

private fun StringBuilder.appendOptimum(name: String, best: List<Plan>, variant: Variant, requireLogic: Boolean) {
    if (best.isEmpty()) {
        appendLine("$name: допустимых наборов нет")
        return
    }
    appendLine("$name: F* = ${best.first().effect}")
    for (plan in best) {
        val selected = plan.x.indices.filter { plan.x[it] == 1 }
        val checkedCost = selected.sumOf { variant.costs[it] }
        val checkedEffect = selected.sumOf { variant.effects[it] }
        check(plan.x.size == 4 && plan.x.all { it == 0 || it == 1 })
        check(checkedCost == plan.cost && checkedCost <= variant.budget && checkedEffect == plan.effect)
        check(!requireLogic || variant.permits(plan.x))
        appendLine("  ${plan.vector()}: затраты $checkedCost, остаток ${variant.budget - checkedCost} [OK]")
    }
}
