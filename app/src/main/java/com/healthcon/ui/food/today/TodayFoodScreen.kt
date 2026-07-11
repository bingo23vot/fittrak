package com.healthcon.ui.food.today

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.RamenDining
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthcon.R
import com.healthcon.data.dao.FoodLogDao
import com.healthcon.ui.components.CategoryGradients
import com.healthcon.ui.components.CircularProgressRing
import com.healthcon.ui.components.GradientCard
import com.healthcon.ui.components.SoftCard
import com.healthcon.ui.theme.Gradients
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayFoodScreen(
    onAddFood: () -> Unit,
    onOpenDeficiency: () -> Unit = {},
    onEditLog: (foodItemId: Int, logId: Long) -> Unit = { _, _ -> },
    viewModel: TodayFoodViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Today  ·  ${ui.date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                actions = {
                    IconButton(onClick = onOpenDeficiency) {
                        Icon(Icons.Outlined.Analytics, contentDescription = "Nutrient report")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddFood,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                shape = CircleShape,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Log food")
            }
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { CaloriesHero(consumed = ui.totals.kcal, target = ui.targetKcal) }

            if (ui.byMeal.isEmpty()) {
                item { EmptyTodayState() }
            }

            ui.byMeal.forEach { (meal, logs) ->
                val mealTotal = logs.sumOf { it.kcal.toDouble() }.toFloat()
                item { MealHeader(meal = meal, totalKcal = mealTotal, count = logs.size) }
                items(logs, key = { it.id }) { log ->
                    LogRow(
                        log = log,
                        onClick = { onEditLog(log.food_item_id, log.id) },
                        onDelete = { viewModel.delete(log) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CaloriesHero(consumed: Float, target: Int) {
    val realTarget = target.takeIf { it > 0 } ?: 2000
    val pct = (consumed / realTarget).coerceIn(0f, 1f)
    val remaining = (realTarget - consumed).coerceAtLeast(0f).roundToInt()

    GradientCard(brush = Gradients.calories(), modifier = Modifier.fillMaxWidth(), corner = 24.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressRing(
                progress = pct,
                brush = Brush.sweepGradient(listOf(Color.White, Color(0xFFFEC8A1), Color.White)),
                size = 110.dp,
                strokeWidth = 10.dp,
                trackColor = Color.White.copy(alpha = 0.22f),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "${consumed.roundToInt()}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        "kcal",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
            Spacer(Modifier.width(18.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Calories today", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                Text(
                    if (target > 0) "of $realTarget kcal" else "no target set",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (target > 0) "$remaining kcal left" else "${(pct * 100).toInt()}% logged",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun MealHeader(meal: String, totalKcal: Float, count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CategoryGradients.forMeal(meal)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.RamenDining,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(meal, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "$count item${if (count == 1) "" else "s"}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "${totalKcal.roundToInt()} kcal",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LogRow(log: FoodLogDao.LogWithName, onClick: () -> Unit, onDelete: () -> Unit) {
    SoftCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CategoryGradients.forMeal(log.meal)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(log.foodName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "${log.quantityGrams.roundToInt()} g  ·  P ${log.proteinG.roundToInt()}g  ·  C ${log.carbsG.roundToInt()}g  ·  F ${log.fatG.roundToInt()}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "${log.kcal.roundToInt()}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                " kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Outlined.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyTodayState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = painterResource(R.drawable.illus_empty_plate),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(140.dp),
            contentScale = ContentScale.Fit,
        )
        Text(
            "Nothing logged yet",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold,
        )
        Text(
            "Tap the + button to log your first meal of the day.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
