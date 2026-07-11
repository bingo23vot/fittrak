package com.healthcon.ui.dashboard

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EggAlt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthcon.R
import com.healthcon.ui.components.CircularProgressRing
import com.healthcon.ui.components.GradientCard
import com.healthcon.ui.components.MacroBar
import com.healthcon.ui.components.SoftCard
import com.healthcon.ui.components.Sparkline
import com.healthcon.ui.components.StatTile
import com.healthcon.ui.theme.Gradients
import com.healthcon.ui.theme.Macro_Carbs
import com.healthcon.ui.theme.Macro_Fat
import com.healthcon.ui.theme.Macro_Protein
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var showWeight by remember { mutableStateOf(false) }
    var showActivity by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Hi, ${ui.user?.name?.takeWhile { it != ' ' } ?: "there"} 👋",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { inner ->
        if (ui.loading) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { HeroCaloriesCard(ui) }
            item { StatTileRow(ui, onLogActivity = { showActivity = true }) }
            item { MacrosCard(ui) }
            item { StepsChartCard(ui) }
            item { WeightCard(ui, onAdd = { showWeight = true }) }
        }

        if (showWeight) {
            WeightDialog(
                onDismiss = { showWeight = false },
                onSubmit = { kg ->
                    viewModel.logWeight(kg)
                    showWeight = false
                },
            )
        }

        if (showActivity) {
            ActivityDialog(
                onDismiss = { showActivity = false },
                onSubmit = { steps, distanceKm, activeKcal ->
                    viewModel.logActivity(steps, distanceKm, activeKcal)
                    showActivity = false
                },
            )
        }
    }
}

@Composable
private fun HeroCaloriesCard(ui: DashboardUi) {
    val target = ui.targetKcal.takeIf { it > 0 } ?: 2000
    val pct = (ui.kcalIn / target).coerceIn(0f, 1f)
    val kcalOut = (ui.activeKcal + ui.exerciseKcal).roundToInt()
    val net = ui.kcalNet
    val today = ui.date.format(DateTimeFormatter.ofPattern("EEEE, d MMM"))

    GradientCard(brush = Gradients.heroHeader(), modifier = Modifier.fillMaxWidth(), corner = 28.dp) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Decorative overlay (translucent blobs + dots)
            Image(
                painter = painterResource(R.drawable.bg_dashboard_decor),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(280.dp),
                contentScale = ContentScale.Crop,
            )

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    today,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.85f),
                )
                Spacer(Modifier.height(4.dp))

                CircularProgressRing(
                    progress = pct,
                    brush = Brush.sweepGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFEC8A1), Color(0xFFFFFFFF))),
                    size = 196.dp,
                    strokeWidth = 14.dp,
                    trackColor = Color.White.copy(alpha = 0.18f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "${ui.kcalIn.roundToInt()}",
                            style = MaterialTheme.typography.displayMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "of $target kcal",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${(pct * 100).toInt()}% in",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.75f),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    HeroChip(label = "Burned", value = "$kcalOut kcal")
                    HeroChip(label = "Net", value = "$net kcal")
                }
            }
        }
    }
}

@Composable
private fun HeroChip(label: String, value: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.18f))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                value,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StatTileRow(ui: DashboardUi, onLogActivity: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                icon = Icons.AutoMirrored.Outlined.DirectionsWalk,
                value = formatThousands(ui.steps),
                label = "Steps",
                brush = Gradients.steps(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = Icons.Outlined.Route,
                value = "${"%.1f".format(ui.distanceKm)} km",
                label = "Distance",
                brush = Gradients.distance(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(
                icon = Icons.Outlined.Bolt,
                value = "${ui.activeKcal.roundToInt()}",
                label = "Active kcal",
                brush = Gradients.activeKcal(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                icon = Icons.Outlined.FitnessCenter,
                value = "${ui.exerciseKcal.roundToInt()}",
                label = "Exercise kcal",
                brush = Gradients.exercise(),
                modifier = Modifier.weight(1f),
            )
        }
        TextButton(
            onClick = onLogActivity,
            modifier = Modifier.align(Alignment.End),
        ) { Text("Log activity") }
    }
}

@Composable
private fun MacrosCard(ui: DashboardUi) {
    val u = ui.user ?: return
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Macronutrients", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(
                    "today",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MacroBar(
                icon = Icons.Outlined.EggAlt,
                label = "Protein",
                actual = ui.proteinG,
                target = u.targetProteinG.toFloat(),
                brush = Gradients.protein(),
                accentColor = Macro_Protein,
            )
            MacroBar(
                icon = Icons.Outlined.Grain,
                label = "Carbohydrates",
                actual = ui.carbsG,
                target = u.targetCarbsG.toFloat(),
                brush = Gradients.carbs(),
                accentColor = Macro_Carbs,
            )
            MacroBar(
                icon = Icons.Outlined.WaterDrop,
                label = "Fat",
                actual = ui.fatG,
                target = u.targetFatG.toFloat(),
                brush = Gradients.fat(),
                accentColor = Macro_Fat,
            )
        }
    }
}

@Composable
private fun StepsChartCard(ui: DashboardUi) {
    val series = ui.weeklySteps
    val max = series.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val total = series.sumOf { it.second }
    val avg = if (series.isNotEmpty()) total / series.size else 0

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Gradients.steps()),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        Icons.AutoMirrored.Outlined.DirectionsRun,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Steps · last 7 days", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Daily avg ${formatThousands(avg)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                series.forEach { (date, steps) ->
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val ratio = (steps.toFloat() / max).coerceAtLeast(0.04f)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((110 * ratio).dp.coerceAtLeast(6.dp))
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(Gradients.steps()),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            date.format(DateTimeFormatter.ofPattern("E")).take(1),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightCard(ui: DashboardUi, onAdd: () -> Unit) {
    val history = ui.weightHistory
    val latest = history.lastOrNull()
    val first = history.firstOrNull()
    val delta = if (latest != null && first != null) latest.weightKg - first.weightKg else 0f

    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Gradients.weight()),
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(
                        Icons.Outlined.MonitorWeight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Weight", style = MaterialTheme.typography.titleMedium)
                    Text(
                        latest?.let { "${"%.1f".format(it.weightKg)} kg" } ?: "Not logged yet",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
                TextButton(onClick = onAdd) { Text("Log") }
            }

            if (history.size >= 2) {
                val min = history.minOf { it.weightKg }
                val max = history.maxOf { it.weightKg }
                val deltaSign = if (delta > 0) "+" else ""
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Range ${"%.1f".format(min)}–${"%.1f".format(max)} kg",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "$deltaSign${"%.1f".format(delta)} kg",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (delta <= 0f) Color(0xFF10B981) else MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Sparkline(
                    values = history.map { it.weightKg },
                    lineBrush = Gradients.weight(),
                    fillBrush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFEC4899).copy(alpha = 0.25f),
                            Color(0xFFEC4899).copy(alpha = 0f),
                        ),
                    ),
                    modifier = Modifier.fillMaxWidth().height(72.dp),
                )
            } else {
                Text(
                    "Log a weight to see your trend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WeightDialog(onDismiss: () -> Unit, onSubmit: (Float) -> Unit) {
    var text by remember { mutableStateOf("") }
    val kg = text.toFloatOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log weight") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                label = { Text("Weight (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
            )
        },
        confirmButton = {
            Button(
                onClick = { kg?.let { onSubmit(it) } },
                enabled = kg != null && kg in 30f..250f,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ActivityDialog(
    onDismiss: () -> Unit,
    onSubmit: (steps: Int, distanceKm: Float?, activeKcal: Float?) -> Unit,
) {
    var stepsText by remember { mutableStateOf("") }
    var distanceText by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }

    val steps = stepsText.toIntOrNull()
    val distance = distanceText.toFloatOrNull()
    val kcal = kcalText.toFloatOrNull()
    val canSave = steps != null && steps in 0..200_000

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log today's activity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter { c -> c.isDigit() }.take(6) },
                    label = { Text("Steps") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = distanceText,
                    onValueChange = { distanceText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Distance (km, optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                    label = { Text("Active kcal (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "If distance or active kcal are left blank, we estimate them from steps × your weight.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Start,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { steps?.let { onSubmit(it, distance, kcal) } },
                enabled = canSave,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun formatThousands(n: Int): String =
    if (n >= 1000) "${"%.1f".format(n / 1000f)}k" else n.toString()
