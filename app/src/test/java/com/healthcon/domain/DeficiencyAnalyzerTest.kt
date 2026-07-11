package com.healthcon.domain

import com.healthcon.data.dao.FoodLogDao
import com.healthcon.data.entity.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class DeficiencyAnalyzerTest {

    private val baselineUser = TargetCalculator.forProfile(
        name = "T", ageYears = 30, gender = "Male",
        heightCm = 175f, weightKg = 72f,
        activityLevel = "Moderate", dietPreference = "Veg",
        allergies = "None", goal = "MuscleBuilding",
        now = Instant.EPOCH,
    )

    private fun macros(
        kcal: Float = 0f, proteinG: Float = 0f, carbsG: Float = 0f, fatG: Float = 0f, fiberG: Float = 0f,
    ) = FoodLogDao.DailyTotals(kcal, proteinG, carbsG, fatG, fiberG)

    private fun micros(
        ironMg: Float = 0f, calciumMg: Float = 0f, vitAUg: Float = 0f, vitCMg: Float = 0f,
        vitDUg: Float = 0f, vitB12Ug: Float = 0f, folateUg: Float = 0f, zincMg: Float = 0f,
        potassiumMg: Float = 0f, sodiumMg: Float = 0f,
    ) = FoodLogDao.MicroTotals(ironMg, calciumMg, vitAUg, vitCMg, vitDUg, vitB12Ug, folateUg, zincMg, potassiumMg, sodiumMg)

    @Test
    fun severity_critical_below_50_percent() {
        // Iron target 19 mg (male); actual 5 mg = 26% → Critical.
        val r = DeficiencyAnalyzer.analyze(baselineUser, macros(), micros(ironMg = 5f))
        val iron = r.items.first { it.nutrient == Nutrient.Iron }
        assertEquals(DeficiencyAnalyzer.Severity.Critical, iron.severity)
        assertEquals(26, iron.pct)
    }

    @Test
    fun severity_low_between_50_and_80_percent() {
        // Iron 12 mg / 19 mg = 63% → Low (>=50, <80).
        val r = DeficiencyAnalyzer.analyze(baselineUser, macros(), micros(ironMg = 12f))
        val iron = r.items.first { it.nutrient == Nutrient.Iron }
        assertEquals(DeficiencyAnalyzer.Severity.Low, iron.severity)
        assertEquals(63, iron.pct)
    }

    @Test
    fun severity_ok_at_or_above_80_percent() {
        // Iron 16 mg / 19 mg = 84% → OK.
        val r = DeficiencyAnalyzer.analyze(baselineUser, macros(), micros(ironMg = 16f))
        val iron = r.items.first { it.nutrient == Nutrient.Iron }
        assertEquals(DeficiencyAnalyzer.Severity.OK, iron.severity)
    }

    @Test
    fun pct_is_coerced_to_max_999() {
        // VitC target 80 mg; actual 10000 mg should clamp at 999%.
        val r = DeficiencyAnalyzer.analyze(baselineUser, macros(), micros(vitCMg = 10000f))
        val vitC = r.items.first { it.nutrient == Nutrient.VitC }
        assertEquals(999, vitC.pct)
    }

    @Test
    fun sodium_excess_flagged_separately() {
        val r = DeficiencyAnalyzer.analyze(baselineUser, macros(), micros(sodiumMg = 2500f))
        assertTrue(r.sodiumExcess)
        assertEquals(2500f, r.sodiumActualMg, 0.001f)
        assertEquals(2000f, r.sodiumLimitMg, 0.001f)
    }

    @Test
    fun sodium_under_limit_not_flagged() {
        val r = DeficiencyAnalyzer.analyze(baselineUser, macros(), micros(sodiumMg = 1500f))
        assertFalse(r.sodiumExcess)
    }

    @Test
    fun deficits_are_only_critical_and_low_not_OK() {
        val r = DeficiencyAnalyzer.analyze(
            baselineUser,
            macros(proteinG = 50f, fiberG = 20f),   // protein 43%, fiber ~51%
            micros(ironMg = 4f, calciumMg = 1100f), // iron 21%, calcium 110%
        )
        // Both protein (Critical) and iron (Critical), fiber (Low) appear; calcium (OK) does not.
        val deficitNutrients = r.deficits.map { it.nutrient }.toSet()
        assertTrue(Nutrient.Protein in deficitNutrients)
        assertTrue(Nutrient.Iron in deficitNutrients)
        assertFalse(Nutrient.Calcium in deficitNutrients)
    }

    @Test
    fun deficitsBySeverity_orders_lowest_pct_first() {
        // Pin all OTHER micros at-target so only Iron/Protein/Fiber land in deficits.
        // Then by pct ascending the order is Iron (21%), Protein (43%), Fiber (~51%).
        val r = DeficiencyAnalyzer.analyze(
            baselineUser,
            macros(proteinG = 50f, fiberG = 20f),
            micros(
                ironMg = 4f,
                calciumMg = baselineUser.targetCalciumMg,
                vitAUg = baselineUser.targetVitAUg,
                vitCMg = baselineUser.targetVitCMg,
                vitDUg = baselineUser.targetVitDUg,
                vitB12Ug = baselineUser.targetVitB12Ug,
                folateUg = baselineUser.targetFolateUg,
                zincMg = baselineUser.targetZincMg,
                potassiumMg = baselineUser.targetPotassiumMg,
            ),
        )
        val ordered = r.deficitsBySeverity.map { it.nutrient }
        assertEquals(listOf(Nutrient.Iron, Nutrient.Protein, Nutrient.Fiber), ordered)
        assertTrue(r.deficitsBySeverity.zipWithNext().all { (a, b) -> a.pct <= b.pct })
    }
}
