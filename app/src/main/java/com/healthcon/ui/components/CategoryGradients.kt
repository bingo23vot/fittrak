package com.healthcon.ui.components

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.healthcon.ui.theme.Gradients

/**
 * Brand-consistent gradient mapping for category-coded data. Centralizing this so every screen
 * shows the same colour for "Breakfast" or "Dal" or "Strength".
 */
object CategoryGradients {

    fun forMeal(meal: String): Brush = when (meal.lowercase()) {
        "breakfast"        -> Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFF97316))) // amber → orange (sunrise)
        "lunch"            -> Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF06B6D4))) // emerald → cyan (midday)
        "snack", "snacks"  -> Brush.linearGradient(listOf(Color(0xFFFB923C), Color(0xFFEC4899))) // coral → pink
        "dinner"           -> Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))) // indigo → violet (evening)
        else               -> Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF334155))) // slate
    }

    fun forFoodCategory(category: String): Brush = when (category.lowercase()) {
        "breakfast"                  -> Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFF97316)))
        "dal", "lentil", "lentils"   -> Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFDC2626)))
        "sabzi", "vegetable", "vegetables" -> Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF059669)))
        "rice"                       -> Brush.linearGradient(listOf(Color(0xFF818CF8), Color(0xFF6366F1)))
        "roti", "bread"              -> Brush.linearGradient(listOf(Color(0xFFD97706), Color(0xFFB45309)))
        "nonveg", "non-veg", "meat", "chicken" -> Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))
        "salad"                      -> Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF10B981)))
        "soup"                       -> Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF0EA5E9)))
        "snack", "snacks"            -> Brush.linearGradient(listOf(Color(0xFFFB923C), Color(0xFFEC4899)))
        "sweet", "dessert"           -> Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFF8B5CF6)))
        else                         -> Gradients.heroHeader()
    }

    fun forExerciseType(type: String): Brush = when (type.lowercase()) {
        "walking"          -> Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF06B6D4)))
        "running"          -> Brush.linearGradient(listOf(Color(0xFFF97316), Color(0xFFEF4444)))
        "cycling"          -> Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF6366F1)))
        "yoga"             -> Brush.linearGradient(listOf(Color(0xFFA78BFA), Color(0xFFEC4899)))
        "strength / gym", "strength" -> Brush.linearGradient(listOf(Color(0xFF64748B), Color(0xFF0F172A)))
        "swimming"         -> Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF3B82F6)))
        "skipping"         -> Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFF97316)))
        "cricket"          -> Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF065F46)))
        "badminton"        -> Brush.linearGradient(listOf(Color(0xFFA3E635), Color(0xFF10B981)))
        "football"         -> Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF1E40AF)))
        else               -> Gradients.exercise()
    }

    /** Severity colour for deficiency analyser cards/bars. */
    fun forSeverity(severity: String): Pair<Color, Brush> = when (severity.lowercase()) {
        "critical" -> Color(0xFFDC2626) to Brush.linearGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))
        "low"      -> Color(0xFFD97706) to Brush.linearGradient(listOf(Color(0xFFFBBF24), Color(0xFFD97706)))
        "ok"       -> Color(0xFF059669) to Brush.linearGradient(listOf(Color(0xFF34D399), Color(0xFF059669)))
        "excess"   -> Color(0xFFEC4899) to Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFDB2777)))
        else       -> Color(0xFF64748B) to Brush.linearGradient(listOf(Color(0xFF94A3B8), Color(0xFF64748B)))
    }
}
