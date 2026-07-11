package com.healthcon.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityRepositoryHelpersTest {

    @Test
    fun distance_from_steps_uses_average_stride_762mm() {
        // 10,000 steps × 0.762 m = 7,620 m (7.62 km). Standard fitness-band estimate.
        assertEquals(7620f, ActivityRepository.distanceMetersFromSteps(10_000), 0.001f)
        assertEquals(0f, ActivityRepository.distanceMetersFromSteps(0), 0.001f)
    }

    @Test
    fun active_kcal_scales_linearly_with_weight() {
        // Baseline 70 kg: 10,000 steps × 0.045 × 1.0 = 450 kcal.
        // At 35 kg (half weight) the value halves; at 140 kg it doubles.
        assertEquals(450f,  ActivityRepository.activeKcalFromSteps(10_000, 70f),  0.001f)
        assertEquals(225f,  ActivityRepository.activeKcalFromSteps(10_000, 35f),  0.001f)
        assertEquals(900f,  ActivityRepository.activeKcalFromSteps(10_000, 140f), 0.001f)
    }

    @Test
    fun active_kcal_scales_linearly_with_steps_at_fixed_weight() {
        val per1000 = ActivityRepository.activeKcalFromSteps(1_000, 70f)
        assertEquals(per1000 * 5f, ActivityRepository.activeKcalFromSteps(5_000, 70f), 0.001f)
    }
}
