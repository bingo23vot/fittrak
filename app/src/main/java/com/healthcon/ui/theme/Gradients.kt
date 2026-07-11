package com.healthcon.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Brand gradient pairs keyed by what they represent. Use these directly with
 * [androidx.compose.foundation.background] / Modifier.background(brush = ...) — the screen-level
 * components in ui/components consume them.
 *
 * Each function returns a fresh [Brush.linearGradient]; gradients are cheap, no need to memoize.
 */
object Gradients {
    fun calories():   Brush = Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6)))   // indigo → violet
    fun protein():    Brush = Brush.linearGradient(listOf(Color(0xFF06B6D4), Color(0xFF0EA5E9)))   // cyan → sky
    fun carbs():      Brush = Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFF97316)))   // amber → orange
    fun fat():        Brush = Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFDB2777)))   // pink → magenta
    fun steps():      Brush = Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF06B6D4)))   // emerald → cyan
    fun distance():   Brush = Brush.linearGradient(listOf(Color(0xFF22D3EE), Color(0xFF3B82F6)))   // cyan → blue
    fun activeKcal(): Brush = Brush.linearGradient(listOf(Color(0xFFFB923C), Color(0xFFEF4444)))   // orange → red
    fun exercise():   Brush = Brush.linearGradient(listOf(Color(0xFFA78BFA), Color(0xFFEC4899)))   // violet → pink
    fun weight():     Brush = Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFFEC4899)))   // violet → pink
    fun heroHeader(): Brush = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF0EA5E9)))   // indigo → sky (top-of-screen hero)
    fun cta():        Brush = Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF8B5CF6)))   // indigo → violet (primary CTA)
}
