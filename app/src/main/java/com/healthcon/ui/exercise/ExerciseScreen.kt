package com.healthcon.ui.exercise

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthcon.data.entity.ExerciseLog
import com.healthcon.domain.ExerciseType
import com.healthcon.domain.Intensity
import com.healthcon.ui.components.CategoryGradients
import com.healthcon.ui.components.GradientCard
import com.healthcon.ui.components.GradientPrimaryButton
import com.healthcon.ui.components.SoftCard
import com.healthcon.ui.components.brandFieldColors
import com.healthcon.ui.theme.Gradients
import kotlin.math.roundToInt

@Composable
fun ExerciseScreen(viewModel: ExerciseViewModel = hiltViewModel()) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val day by viewModel.day.collectAsStateWithLifecycle()
    val previewKcal by viewModel.previewKcal.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ExerciseLog?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Exercise", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { BurnedHeroCard(totalKcal = day.totalKcal, sessions = day.logs.size) }

            item { SectionHeading("Activity") }
            item { ActivityChipRow(selected = form.type, onSelect = viewModel::selectType) }

            item { SectionHeading("Intensity") }
            item { IntensityChipRow(selected = form.intensity, onSelect = viewModel::selectIntensity) }

            if (form.type == ExerciseType.Custom) {
                item {
                    SoftCard(modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedTextField(
                                value = form.customName,
                                onValueChange = viewModel::updateCustomName,
                                label = { Text("What activity?") },
                                placeholder = { Text("e.g. Stair climbing") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = brandFieldColors(),
                            )
                            Text(
                                "Estimated using an average MET (~4) × intensity.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                SoftCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = form.durationText,
                            onValueChange = viewModel::updateDuration,
                            label = { Text("Duration (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = brandFieldColors(),
                        )
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = viewModel::updateNotes,
                            label = { Text("Notes (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = false,
                            shape = RoundedCornerShape(14.dp),
                            colors = brandFieldColors(),
                        )
                    }
                }
            }

            item { SessionPreviewCard(previewKcal = previewKcal, type = form.type, intensity = form.intensity) }

            item {
                GradientPrimaryButton(
                    text = if (form.isSaving) "Saving…" else "Log exercise",
                    enabled = form.canSubmit && previewKcal != null,
                    onClick = viewModel::submit,
                )
            }

            if (day.logs.isNotEmpty()) {
                item { SectionHeading("Today's sessions", topPadding = 16.dp) }
                items(day.logs, key = { it.id }) { log ->
                    SessionRow(
                        log = log,
                        onClick = { editing = log },
                        onDelete = { viewModel.delete(log) },
                    )
                }
            }
        }

        editing?.let { log ->
            EditExerciseDialog(
                log = log,
                onDismiss = { editing = null },
                onSave = { type, intensity, duration, customName ->
                    viewModel.edit(log, type, intensity, duration, customName)
                    editing = null
                },
            )
        }
    }
}

@Composable
private fun BurnedHeroCard(totalKcal: Float, sessions: Int) {
    GradientCard(brush = Gradients.activeKcal(), modifier = Modifier.fillMaxWidth(), corner = 24.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Burned today", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                Text(
                    "${totalKcal.roundToInt()} kcal",
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    "$sessions session${if (sessions == 1) "" else "s"} logged",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun ActivityChipRow(selected: ExerciseType, onSelect: (ExerciseType) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExerciseType.entries.forEach { t ->
            FilterChip(
                selected = t == selected,
                onClick = { onSelect(t) },
                label = { Text(t.displayName) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = Color.White,
                ),
            )
        }
    }
}

@Composable
private fun IntensityChipRow(selected: Intensity, onSelect: (Intensity) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Intensity.entries.forEach { i ->
            FilterChip(
                selected = i == selected,
                onClick = { onSelect(i) },
                label = { Text(i.name) },
                shape = RoundedCornerShape(50),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedLabelColor = Color.White,
                ),
            )
        }
    }
}

@Composable
private fun SessionPreviewCard(previewKcal: Float?, type: ExerciseType, intensity: Intensity) {
    val brush = CategoryGradients.forExerciseType(type.displayName)
    GradientCard(brush = brush, modifier = Modifier.fillMaxWidth(), corner = 20.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("This session", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                Text(
                    "${previewKcal?.roundToInt() ?: "—"} kcal",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    "${type.displayName} · ${intensity.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f),
                )
            }
            if (previewKcal == null) {
                Text(
                    "Set weight\nin Profile",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun SessionRow(log: ExerciseLog, onClick: () -> Unit, onDelete: () -> Unit) {
    val typeDisplay = runCatching { ExerciseType.valueOf(log.type).displayName }.getOrDefault(log.type)
    SoftCard(modifier = Modifier.fillMaxWidth(), corner = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(CategoryGradients.forExerciseType(typeDisplay)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Bolt, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(typeDisplay, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "${log.durationMin} min · ${log.intensity}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!log.notes.isNullOrBlank()) {
                    Text(log.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(
                "${log.kcalBurned.roundToInt()}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                " kcal",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SectionHeading(text: String, topPadding: androidx.compose.ui.unit.Dp = 4.dp) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = topPadding),
    )
}

@Composable
private fun EditExerciseDialog(
    log: ExerciseLog,
    onDismiss: () -> Unit,
    onSave: (ExerciseType, Intensity, Int, String?) -> Unit,
) {
    val knownType = runCatching { ExerciseType.valueOf(log.type) }.getOrNull()
    var type by remember(log) { mutableStateOf(knownType ?: ExerciseType.Custom) }
    var customName by remember(log) { mutableStateOf(if (knownType == null) log.type else "") }
    var intensity by remember(log) {
        mutableStateOf(runCatching { Intensity.valueOf(log.intensity) }.getOrDefault(Intensity.Moderate))
    }
    var durationText by remember(log) { mutableStateOf(log.durationMin.toString()) }
    val durationMin = durationText.toIntOrNull()?.takeIf { it in 1..600 }
    val canSave = durationMin != null && (type != ExerciseType.Custom || customName.isNotBlank())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit session") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExerciseType.entries.forEach { t ->
                        FilterChip(
                            selected = t == type,
                            onClick = { type = t },
                            label = { Text(t.displayName) },
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
                if (type == ExerciseType.Custom) {
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { customName = it.take(40) },
                        label = { Text("Activity name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Intensity.entries.forEach { i ->
                        FilterChip(
                            selected = i == intensity,
                            onClick = { intensity = i },
                            label = { Text(i.name) },
                            shape = RoundedCornerShape(50),
                        )
                    }
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Duration (min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    durationMin?.let {
                        onSave(type, intensity, it, customName.takeIf { type == ExerciseType.Custom })
                    }
                },
                enabled = canSave,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
