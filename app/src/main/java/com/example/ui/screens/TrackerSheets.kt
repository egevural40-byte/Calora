package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MealEntry
import com.example.data.MealType
import com.example.ui.components.TactileButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryDeep
import com.example.ui.theme.NavyPrimarySoft
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBlueSoft
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanDeep
import com.example.ui.theme.SkyCyanSoft
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeightLogSheet(
    currentWeightKg: Double,
    targetWeightKg: Double,
    dateLabel: String,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var weightText by remember { mutableStateOf(String.format(Locale.US, "%.1f", currentWeightKg)) }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Güncel Kilo Girişi",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$dateLabel • Hedef kilon: ${String.format(Locale.US, "%.1f", targetWeightKg)} kg",
                style = MaterialTheme.typography.bodyMedium,
                color = RoyalBlue
            )

            OutlinedTextField(
                value = weightText,
                onValueChange = {
                    weightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5)
                },
                label = { Text("Bugünkü Kilon (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_sheet_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-0.5, -0.1, 0.1, 0.5).forEach { delta ->
                    OutlinedButton(
                        onClick = {
                            val current = weightText.replace(',', '.').toDoubleOrNull() ?: currentWeightKg
                            val next = (current + delta).coerceIn(20.0, 350.0)
                            weightText = String.format(Locale.US, "%.1f", next)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(if (delta > 0) "+$delta" else "$delta")
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                Text(errorText.orEmpty(), color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
            }

            TactileButton(
                text = "Kiloyu Kaydet (+25 XP)",
                onClick = {
                    val value = weightText.replace(',', '.').toDoubleOrNull()
                    if (value == null || value !in 20.0..350.0) {
                        errorText = "Lütfen 20 ile 350 kg arası geçerli bir değer gir."
                    } else {
                        onSave(value)
                        onDismiss()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("weight_sheet_save_button")
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealEditorSheet(
    editingMeal: MealEntry?,
    dateLabel: String,
    onDismiss: () -> Unit,
    onSave: (MealType, String, Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedType by remember { mutableStateOf(editingMeal?.resolvedMealType() ?: MealType.BREAKFAST) }
    var contents by remember { mutableStateOf(editingMeal?.contents ?: "") }
    var caloriesText by remember { mutableStateOf(editingMeal?.calories?.toString() ?: "") }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (editingMeal == null) "Öğün ve Kalori Ekle" else "Öğünü Düzenle",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = RoyalBlue
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type.labelTr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlueSoft,
                            selectedLabelColor = RoyalBlueDeep
                        )
                    )
                }
            }

            OutlinedTextField(
                value = contents,
                onValueChange = { contents = it.take(300) },
                label = { Text("Öğün içeriği (Neler yedin?)") },
                placeholder = { Text("Örn: Yulaf, muz, 2 yumurta, badem") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_contents_input")
            )

            OutlinedTextField(
                value = caloriesText,
                onValueChange = { caloriesText = it.filter { ch -> ch.isDigit() }.take(5) },
                label = { Text("Kalori (kcal)") },
                placeholder = { Text("Örn: 450") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_calories_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(150, 300, 450, 650).forEach { preset ->
                    OutlinedButton(
                        onClick = { caloriesText = preset.toString() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("$preset")
                    }
                }
            }

            if (!errorText.isNullOrBlank()) {
                Text(errorText.orEmpty(), color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
            }

            TactileButton(
                text = if (editingMeal == null) "Öğünü Kaydet (+25 XP)" else "Değişiklikleri Kaydet",
                containerColor = RoyalBlue,
                shadowColor = RoyalBlueDeep,
                onClick = {
                    val cal = caloriesText.toIntOrNull()
                    when {
                        contents.trim().isEmpty() -> errorText = "Lütfen öğünde neler yediğini yaz."
                        cal == null || cal !in 0..10000 -> errorText = "Lütfen 0 ile 10000 arası geçerli bir kalori gir."
                        else -> {
                            onSave(selectedType, contents.trim(), cal)
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("meal_save_button")
            )
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkoutLogSheet(
    currentlyCompleted: Boolean,
    currentType: String,
    currentMinutes: Int,
    dateLabel: String,
    onDismiss: () -> Unit,
    onSave: (completed: Boolean, type: String, minutes: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val workoutPresets = listOf("Yürüyüş", "Koşu", "Fitness", "Yoga", "Yüzme", "Bisiklet", "Pilates")
    var selectedType by remember { mutableStateOf(currentType.ifBlank { "Yürüyüş" }) }
    var selectedMinutes by remember { mutableIntStateOf(if (currentMinutes > 0) currentMinutes else 30) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Günlük Spor Durumu",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$dateLabel • Hareketini seç ve günlük serini güçlendir!",
                style = MaterialTheme.typography.bodyMedium,
                color = RoyalBlue
            )

            Text("Spor Türü", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                workoutPresets.forEach { preset ->
                    FilterChip(
                        selected = selectedType == preset,
                        onClick = { selectedType = preset },
                        label = { Text(preset) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimarySoft,
                            selectedLabelColor = NavyPrimary
                        )
                    )
                }
            }

            Text("Süre (Dakika)", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60, 90).forEach { mins ->
                    FilterChip(
                        selected = selectedMinutes == mins,
                        onClick = { selectedMinutes = mins },
                        label = { Text("${mins}dk") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SkyCyanSoft,
                            selectedLabelColor = SkyCyanDeep
                        )
                    )
                }
            }

            TactileButton(
                text = if (currentlyCompleted) "Sporu Güncelle" else stringResource(R.string.action_workout_done) + " (+30 XP)",
                containerColor = if (currentlyCompleted) SkyCyan else NavyPrimary,
                shadowColor = if (currentlyCompleted) SkyCyanDeep else NavyPrimaryDeep,
                contentColor = Color.White,
                leadingIcon = {
                    Icon(
                        imageVector = if (currentlyCompleted) Icons.Filled.CheckCircle else Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    onSave(true, selectedType, selectedMinutes)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("workout_complete_button")
            )

            if (currentlyCompleted) {
                OutlinedButton(
                    onClick = {
                        onSave(false, "", 0)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Spor İşaretini Kaldır", color = AlertCrimson)
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StepsControlSheet(
    totalSteps: Int,
    sensorSteps: Int,
    stepGoal: Int,
    hasHardwareSensor: Boolean,
    hasPermission: Boolean,
    sensorActive: Boolean,
    onRequestPermission: () -> Unit,
    onAdjustDelta: (Int) -> Unit,
    onSetExactSteps: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var exactStepsText by remember(totalSteps) { mutableStateOf(totalSteps.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Adımsayar & Manuel Düzenleme",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Hedef: $stepGoal adım • Sensör: $sensorSteps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoyalBlue
                    )
                }
            }

            // Sensor status banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (sensorActive) SkyCyanSoft else NavyPrimarySoft,
                border = BorderStroke(1.dp, if (sensorActive) SkyCyanDeep else NavyPrimary)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sensors,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                sensorActive -> "Cihaz adım sensörü aktif"
                                !hasHardwareSensor -> "Bu cihazda adım sensörü bulunamadı"
                                else -> "Otomatik adım sayma için izin gerekiyor"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sensör adımlarına istediğin zaman manuel ekleme yapabilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (hasHardwareSensor && !hasPermission) {
                TactileButton(
                    text = stringResource(R.string.action_enable_sensor),
                    containerColor = SkyCyan,
                    shadowColor = SkyCyanDeep,
                    contentColor = Color.White,
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("enable_step_sensor_button")
                )
            }

            // Quick manual adjust buttons
            Text("Hızlı Manuel Ekle / Çıkar", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAdjustDelta(-500) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("steps_minus_500"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("500")
                }
                OutlinedButton(
                    onClick = { onAdjustDelta(500) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("steps_plus_500"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("500")
                }
                OutlinedButton(
                    onClick = { onAdjustDelta(1000) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("steps_plus_1000"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text("1000")
                }
            }

            // Exact manual step input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = exactStepsText,
                    onValueChange = { exactStepsText = it.filter { ch -> ch.isDigit() }.take(6) },
                    label = { Text("Toplam Adım Sayısı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("exact_steps_input")
                )
                TactileButton(
                    text = "Uygula",
                    onClick = {
                        val parsed = exactStepsText.toIntOrNull()
                        if (parsed != null) {
                            onSetExactSteps(parsed)
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .weight(0.65f)
                        .testTag("apply_exact_steps_button")
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}
