package com.healthcon.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.ui.graphics.vector.ImageVector
import com.healthcon.R

enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    Dashboard("dashboard", R.string.nav_dashboard, Icons.Outlined.Home),
    Food("food",           R.string.nav_food,      Icons.Outlined.Restaurant),
    Exercise("exercise",   R.string.nav_exercise,  Icons.Outlined.FitnessCenter),
    Profile("profile",     R.string.nav_profile,   Icons.Outlined.Person),
}
