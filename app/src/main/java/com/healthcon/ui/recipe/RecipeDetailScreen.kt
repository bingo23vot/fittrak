package com.healthcon.ui.recipe

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthcon.data.entity.FoodItem
import com.healthcon.ui.components.CategoryGradients
import com.healthcon.ui.components.GradientCard
import com.healthcon.ui.components.GradientPrimaryButton
import com.healthcon.ui.components.SoftCard
import com.healthcon.ui.theme.Gradients
import kotlin.math.roundToInt

@Composable
fun RecipeDetailScreen(
    onBack: () -> Unit,
    viewModel: RecipeDetailViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(ui.logged) {
        if (ui.logged) snackbar.showSnackbar("Logged one serving")
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Recipe", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) { Snackbar(it) } },
    ) { inner ->
        if (ui.loading) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val fi = ui.foodItem
        if (fi == null) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                Text("Recipe not found")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { RecipeHeroCard(fi) }
            item { MetaChipRow(ui) }
            item { NutritionCard(fi) }

            if (ui.ingredients.isNotEmpty()) {
                item { SectionHeading("Ingredients") }
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ui.ingredients.forEach { ing ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ing.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        if (ing.quantity.isNotBlank()) {
                                            Text(
                                                ing.quantity,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (ui.steps.isNotEmpty()) {
                item { SectionHeading("Method") }
                itemsIndexed(ui.steps, key = { _, s -> s.id }) { idx, step ->
                    StepCard(idx = idx + 1, instruction = step.instruction)
                }
            }

            if (ui.ingredients.isEmpty() && ui.steps.isEmpty()) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Detailed recipe steps are not yet structured for this dish.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                GradientPrimaryButton(
                    text = when {
                        ui.logging -> "Logging…"
                        ui.logged  -> "Logged ✓"
                        else       -> "Log this recipe (1 serving)"
                    },
                    enabled = !ui.logging && !ui.logged,
                    onClick = viewModel::logOneServing,
                )
            }
        }
    }
}

@Composable
private fun RecipeHeroCard(fi: FoodItem) {
    GradientCard(
        brush = CategoryGradients.forFoodCategory(fi.category),
        modifier = Modifier.fillMaxWidth(),
        corner = 28.dp,
    ) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                fi.category.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                fi.name,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Black,
            )
            Text(
                "${fi.cuisine} · ${fi.diet}",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
    }
}

@Composable
private fun MetaChipRow(ui: RecipeDetailUi) {
    val chips = buildList {
        if (ui.difficulty.isNotBlank()) add(ui.difficulty)
        if (ui.prepTimeMin > 0) add("Prep ${ui.prepTimeMin} min")
        if (ui.cookTimeMin > 0) add("Cook ${ui.cookTimeMin} min")
        if (ui.servings > 0) {
            val label = if (ui.servingLabel.isNotBlank()) "Serves ${ui.servings} (${ui.servingLabel})" else "Serves ${ui.servings}"
            add(label)
        }
    }
    if (chips.isEmpty()) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        chips.forEach { label ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun NutritionCard(fi: FoodItem) {
    GradientCard(brush = Gradients.calories(), modifier = Modifier.fillMaxWidth(), corner = 24.dp) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                "Per serving · ${fi.standardServingLabel.ifEmpty { "${fi.standardServingGrams.roundToInt()} g" }}",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White.copy(alpha = 0.85f),
            )
            Text(
                "${fi.kcal.roundToInt()} kcal",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Black,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MacroPill("P", fi.proteinG.roundToInt())
                MacroPill("C", fi.carbsG.roundToInt())
                MacroPill("F", fi.fatG.roundToInt())
                MacroPill("Fb", fi.fiberG.roundToInt())
            }
            val micros = buildList {
                fi.ironMg?.let     { add("Iron ${"%.1f".format(it)} mg") }
                fi.calciumMg?.let  { add("Calcium ${it.roundToInt()} mg") }
                fi.vitCMg?.let     { add("Vit C ${it.roundToInt()} mg") }
                fi.vitAUg?.let     { add("Vit A ${it.roundToInt()} µg") }
                fi.folateUg?.let   { add("Folate ${it.roundToInt()} µg") }
                fi.zincMg?.let     { add("Zinc ${"%.1f".format(it)} mg") }
                fi.sodiumMg?.let   { add("Sodium ${it.roundToInt()} mg") }
                fi.potassiumMg?.let { add("Potassium ${it.roundToInt()} mg") }
            }
            if (micros.isNotEmpty()) {
                Text(
                    micros.joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            if (fi.allergens.isNotBlank() && !fi.allergens.equals("None", ignoreCase = true)) {
                Text(
                    "Allergens: ${fi.allergens}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun MacroPill(label: String, value: Int) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.22f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.width(4.dp))
            Text(
                "${value}g",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun StepCard(idx: Int, instruction: String) {
    SoftCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Gradients.cta()),
                contentAlignment = Alignment.Center,
            ) {
                Text("$idx", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Black)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                instruction,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp),
    )
}

