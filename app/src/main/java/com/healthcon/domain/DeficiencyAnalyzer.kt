package com.healthcon.domain

import com.healthcon.data.dao.FoodLogDao
import com.healthcon.data.entity.User

/**
 * Pure domain logic: given a [User] (targets) and today's intake (macro + micro totals),
 * produce a per-nutrient delta report (FR-6.x).
 *
 * Severity buckets:
 *   - Critical (< 50% target)
 *   - Low      (50–80%)
 *   - OK       (80–110%)
 *   - Excess   (sodium / sat fat / sugar over upper limit) — flagged separately when relevant
 */
object DeficiencyAnalyzer {

    enum class Severity { Critical, Low, OK, Excess }

    data class Item(
        val nutrient: Nutrient,
        val target: Float,
        val actual: Float,
        val severity: Severity,
    ) {
        val pct: Int = if (target <= 0f) 0 else ((actual / target) * 100f).toInt().coerceIn(0, 999)
    }

    data class Report(
        val items: List<Item>,
        val sodiumActualMg: Float,
        val sodiumLimitMg: Float,
        val sodiumExcess: Boolean,
    ) {
        val deficits: List<Item> = items.filter { it.severity == Severity.Critical || it.severity == Severity.Low }
        val deficitsBySeverity: List<Item> = deficits.sortedBy { it.pct }
    }

    fun analyze(
        user: User,
        macroTotals: FoodLogDao.DailyTotals,
        microTotals: FoodLogDao.MicroTotals,
    ): Report {
        val items = listOf(
            item(Nutrient.Protein, user.targetProteinG.toFloat(), macroTotals.proteinG),
            item(Nutrient.Fiber, user.targetFiberG.toFloat(), macroTotals.fiberG),
            item(Nutrient.Iron, user.targetIronMg, microTotals.ironMg),
            item(Nutrient.Calcium, user.targetCalciumMg, microTotals.calciumMg),
            item(Nutrient.VitA, user.targetVitAUg, microTotals.vitAUg),
            item(Nutrient.VitC, user.targetVitCMg, microTotals.vitCMg),
            item(Nutrient.VitD, user.targetVitDUg, microTotals.vitDUg),
            item(Nutrient.VitB12, user.targetVitB12Ug, microTotals.vitB12Ug),
            item(Nutrient.Folate, user.targetFolateUg, microTotals.folateUg),
            item(Nutrient.Zinc, user.targetZincMg, microTotals.zincMg),
            item(Nutrient.Potassium, user.targetPotassiumMg, microTotals.potassiumMg),
        )

        return Report(
            items = items,
            sodiumActualMg = microTotals.sodiumMg,
            sodiumLimitMg = user.targetSodiumMaxMg,
            sodiumExcess = microTotals.sodiumMg > user.targetSodiumMaxMg,
        )
    }

    private fun item(nutrient: Nutrient, target: Float, actual: Float): Item {
        val pct = if (target <= 0f) 0f else actual / target
        val severity = when {
            pct < 0.5f -> Severity.Critical
            pct < 0.8f -> Severity.Low
            else -> Severity.OK
        }
        return Item(nutrient = nutrient, target = target, actual = actual, severity = severity)
    }
}
