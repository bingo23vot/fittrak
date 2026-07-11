package com.healthcon.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class TargetCalculatorTest {

    @Test
    fun maintenance_for_moderately_active_male_lands_in_reasonable_band() {
        val u = TargetCalculator.forProfile(
            name = "Test",
            ageYears = 30,
            gender = "Male",
            heightCm = 175f,
            weightKg = 75f,
            activityLevel = "Moderate",
            dietPreference = "Veg",
            allergies = "None",
            goal = "Maintenance",
            now = Instant.EPOCH,
        )
        // Mifflin-St Jeor: 10*75 + 6.25*175 − 5*30 + 5 = 1698.75 → ×1.55 ≈ 2633 kcal
        assertTrue("expected ~2633 kcal, got ${u.targetKcal}", u.targetKcal in 2600..2670)
        assertEquals(90, u.targetProteinG)  // 1.2 * 75
    }

    @Test
    fun weight_loss_creates_500_kcal_deficit() {
        val maintain = TargetCalculator.forProfile(
            "T", 30, "Female", 165f, 65f, "Light", "Veg", "None", "Maintenance",
        )
        val loss = TargetCalculator.forProfile(
            "T", 30, "Female", 165f, 65f, "Light", "Veg", "None", "WeightLoss",
        )
        assertEquals(maintain.targetKcal - 500, loss.targetKcal)
    }

    @Test
    fun female_iron_rda_is_higher_than_male() {
        val f = TargetCalculator.forProfile("F", 28, "Female", 160f, 55f, "Light", "Veg", "None", "Maintenance")
        val m = TargetCalculator.forProfile("M", 28, "Male",   175f, 75f, "Light", "Veg", "None", "Maintenance")
        assertTrue(f.targetIronMg > m.targetIronMg)
    }

    @Test
    fun muscle_building_male_30y_175cm_72kg_moderate_matches_TCONB003_evidence() {
        // From TestExecutionReport TC-ONB-003: targetKcal=2787, targetProteinG=115.
        // Hand-derivation: Mifflin BMR = 10*72 + 6.25*175 − 5*30 + 5 = 1668.75;
        // TDEE = 1668.75 * 1.55 = 2586.56; MuscleBuilding adds 200 → 2786.56 → 2787 kcal.
        // Protein = 1.6 g/kg * 72 = 115.2 → 115 g.
        val u = TargetCalculator.forProfile(
            name = "Tabrez", ageYears = 30, gender = "Male",
            heightCm = 175f, weightKg = 72f,
            activityLevel = "Moderate", dietPreference = "NonVeg",
            allergies = "None", goal = "MuscleBuilding",
        )
        assertEquals(2787, u.targetKcal)
        assertEquals(115, u.targetProteinG)
        assertEquals(19f, u.targetIronMg, 0.001f)
        assertEquals(1000f, u.targetCalciumMg, 0.001f)
        assertEquals(300f, u.targetFolateUg, 0.001f)
    }

    @Test
    fun macro_split_kcal_balances_within_rounding() {
        val u = TargetCalculator.forProfile(
            "T", 30, "Male", 175f, 72f, "Moderate", "NonVeg", "None", "MuscleBuilding",
        )
        // Protein 4 kcal/g + Carbs 4 kcal/g + Fat 9 kcal/g should approximate total kcal.
        // Rounding can drift by a few kcal; allow ±5.
        val sumKcal = u.targetProteinG * 4 + u.targetCarbsG * 4 + u.targetFatG * 9
        assertTrue("macro-kcal sum $sumKcal too far from target ${u.targetKcal}",
            kotlin.math.abs(sumKcal - u.targetKcal) <= 5)
    }
}
