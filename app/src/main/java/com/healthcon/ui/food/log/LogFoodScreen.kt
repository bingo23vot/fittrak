package com.healthcon.ui.food.log

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthcon.ui.components.CategoryGradients
import com.healthcon.ui.components.GradientCard
import com.healthcon.ui.components.GradientPrimaryButton
import com.healthcon.ui.components.SoftCard
import com.healthcon.ui.components.brandFieldColors
import com.healthcon.ui.theme.Gradients

@Composable
fun LogFoodScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    onViewRecipe: (foodItemId: Int) -> Unit = {},
    viewModel: LogFoodViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LaunchedEffect(ui.savedOk) { if (ui.savedOk) onSaved() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (ui.isEdit) "Edit entry" else "Log food", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { inner ->
        val fi = ui.foodItem
        if (fi == null) {
            Text("Loading…", modifier = Modifier.padding(inner).padding(16.dp))
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                GradientCard(
                    brush = CategoryGradients.forFoodCategory(fi.category),
                    modifier = Modifier.fillMaxWidth(),
                    corner = 24.dp,
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            fi.category.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            fi.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "${fi.cuisine} · ${fi.diet}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${fi.kcal.toInt()} kcal",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "per ${fi.standardServingLabel.ifEmpty { "${fi.standardServingGrams.toInt()} g" }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { onViewRecipe(fi.id) }) {
                                Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = Color.White)
                                Spacer(Modifier.width(4.dp))
                                Text("Recipe", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Meal",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Meal.entries.forEach { m ->
                                FilterChip(
                                    selected = m == ui.meal,
                                    onClick = { viewModel.setMeal(m) },
                                    label = { Text(m.name) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Quantity (g)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold,
                        )
                        OutlinedTextField(
                            value = ui.quantityText,
                            onValueChange = viewModel::onQuantityChange,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = brandFieldColors(),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = viewModel::useStandardServing,
                                label = { Text("Standard (${fi.standardServingGrams.toInt()} g)") },
                                shape = RoundedCornerShape(50),
                                colors = AssistChipDefaults.assistChipColors(),
                            )
                            AssistChip(
                                onClick = { viewModel.setQuantityGrams(fi.standardServingGrams * 0.5f) },
                                label = { Text("½ serving") },
                                shape = RoundedCornerShape(50),
                            )
                            AssistChip(
                                onClick = { viewModel.setQuantityGrams(fi.standardServingGrams * 1.5f) },
                                label = { Text("1½ servings") },
                                shape = RoundedCornerShape(50),
                            )
                            AssistChip(
                                onClick = { viewModel.setQuantityGrams(fi.standardServingGrams * 2f) },
                                label = { Text("2 servings") },
                                shape = RoundedCornerShape(50),
                            )
                        }
                    }
                }
            }

            item {
                GradientCard(brush = Gradients.calories(), modifier = Modifier.fillMaxWidth(), corner = 20.dp) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "For this entry",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                        Text(
                            "${ui.previewKcal ?: "—"} kcal",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            "P ${ui.previewProtein ?: "—"}g  ·  C ${ui.previewCarbs ?: "—"}g  ·  F ${ui.previewFat ?: "—"}g",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                        )
                    }
                }
            }

            item {
                GradientPrimaryButton(
                    text = when {
                        ui.isSaving -> "Saving…"
                        ui.isEdit   -> "Update ${ui.meal.name}"
                        else        -> "Save to ${ui.meal.name}"
                    },
                    enabled = ui.canSubmit,
                    onClick = viewModel::submit,
                )
            }
        }
    }
}

