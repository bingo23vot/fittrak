package com.healthcon.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.healthcon.data.entity.User
import com.healthcon.ui.components.GradientCard
import com.healthcon.ui.components.GradientPrimaryButton
import com.healthcon.ui.components.SoftCard
import com.healthcon.ui.components.brandFieldColors
import com.healthcon.ui.onboarding.ActivityLevel
import com.healthcon.ui.onboarding.DietPreference
import com.healthcon.ui.onboarding.Gender
import com.healthcon.ui.onboarding.Goal
import com.healthcon.ui.theme.Gradients

@Composable
fun ProfileScreen(viewModel: ProfileViewModel = hiltViewModel()) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> uri?.let(viewModel::export) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let(viewModel::restore) }

    LaunchedEffect(form.backupMessage) {
        form.backupMessage?.let {
            snackbar.showSnackbar(it)
            viewModel.clearBackupMessage()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Profile", style = MaterialTheme.typography.titleLarge) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) { Snackbar(it) } },
    ) { inner ->
        if (form.loading) {
            Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(inner),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            form.current?.let { user ->
                item { TargetsHeroCard(user, form.bmi) }
            }

            item { AboutYouCard(form, viewModel) }
            item { LifestyleCard(form, viewModel) }
            item { AllergiesCard(form, viewModel) }

            item {
                GradientPrimaryButton(
                    text = when {
                        form.isSaving -> "Saving…"
                        form.saved    -> "Saved ✓ · Update"
                        else          -> "Save"
                    },
                    enabled = form.canSubmit,
                    onClick = viewModel::save,
                )
            }

            item {
                BackupRestoreRow(
                    onBackup = {
                        val filename = "healthcon-backup-${java.time.LocalDate.now()}.json"
                        exportLauncher.launch(filename)
                    },
                    onRestore = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                )
            }
        }
    }
}

@Composable
private fun TargetsHeroCard(user: User, bmi: Float?) {
    GradientCard(brush = Gradients.heroHeader(), modifier = Modifier.fillMaxWidth(), corner = 24.dp) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Outlined.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Daily targets", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                    Text(
                        "${user.targetKcal} kcal",
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                    )
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TargetPill("Protein ${user.targetProteinG}g")
                TargetPill("Carbs ${user.targetCarbsG}g")
                TargetPill("Fat ${user.targetFatG}g")
                TargetPill("Fiber ${user.targetFiberG}g")
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TargetPill("Iron ${"%.0f".format(user.targetIronMg)} mg")
                TargetPill("Calcium ${"%.0f".format(user.targetCalciumMg)} mg")
                TargetPill("Vit C ${"%.0f".format(user.targetVitCMg)} mg")
            }
            bmi?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("BMI", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "%.1f".format(it),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(8.dp))
                    TargetPill(bmiCategory(it))
                }
            }
        }
    }
}

@Composable
private fun TargetPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.20f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AboutYouCard(form: ProfileForm, vm: ProfileViewModel) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionHeading("About you")
            OutlinedTextField(
                value = form.name,
                onValueChange = vm::updateName,
                label = { Text("Name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = brandFieldColors(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = form.ageText,
                    onValueChange = vm::updateAge,
                    label = { Text("Age") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = brandFieldColors(),
                )
                OutlinedTextField(
                    value = form.heightCmText,
                    onValueChange = vm::updateHeight,
                    label = { Text("Height cm") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = brandFieldColors(),
                )
                OutlinedTextField(
                    value = form.weightKgText,
                    onValueChange = vm::updateWeight,
                    label = { Text("Weight kg") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = brandFieldColors(),
                )
            }
        }
    }
}

@Composable
private fun LifestyleCard(form: ProfileForm, vm: ProfileViewModel) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SectionHeading("Lifestyle")
            ChipRow("Gender",   Gender.entries,         form.gender,         vm::updateGender)
            ChipRow("Activity", ActivityLevel.entries,  form.activityLevel,  vm::updateActivity)
            ChipRow("Diet",     DietPreference.entries, form.dietPreference, vm::updateDiet)
            ChipRow("Goal",     Goal.entries,           form.goal,           vm::updateGoal)
        }
    }
}

@Composable
private fun AllergiesCard(form: ProfileForm, vm: ProfileViewModel) {
    SoftCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading("Allergies")
            OutlinedTextField(
                value = form.allergiesCsv,
                onValueChange = vm::updateAllergies,
                placeholder = { Text("Peanut, Dairy, …") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = brandFieldColors(),
            )
        }
    }
}

@Composable
private fun BackupRestoreRow(onBackup: () -> Unit, onRestore: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BackupTile(
            icon = Icons.Outlined.CloudUpload,
            label = "Backup",
            description = "Export to a JSON file",
            onClick = onBackup,
            modifier = Modifier.weight(1f),
        )
        BackupTile(
            icon = Icons.Outlined.CloudDownload,
            label = "Restore",
            description = "Import from a JSON file",
            onClick = onRestore,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun BackupTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SoftCard(modifier = modifier.clickable(onClick = onClick), corner = 18.dp) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeading(text: String, topPadding: Dp = 0.dp) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = topPadding),
    )
}

@Composable
private fun <T : Enum<T>> ChipRow(
    label: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { opt ->
                FilterChip(
                    selected = opt == selected,
                    onClick = { onSelect(opt) },
                    label = { Text(opt.name) },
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

private fun bmiCategory(bmi: Float): String = when {
    bmi < 18.5f -> "Underweight"
    bmi < 25f   -> "Normal"
    bmi < 30f   -> "Overweight"
    else        -> "Obese"
}
