package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.HealthMetricsCalculator
import com.example.ui.components.BmiSpectrumBar
import com.example.ui.components.TactileButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimarySoft
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyCyanDeep
import com.example.ui.theme.SkyCyanSoft
import java.util.Locale

@Composable
fun OnboardingScreen(
    defaultDisplayName: String,
    isSaving: Boolean,
    onSubmit: (
        displayName: String,
        heightCm: Double,
        currentWeightKg: Double,
        targetWeightKg: Double,
        targetDays: Int,
        dailyStepGoal: Int
    ) -> Unit
) {
    var name by remember { mutableStateOf(defaultDisplayName) }
    var heightText by remember { mutableStateOf("172") }
    var currentWeightText by remember { mutableStateOf("78") }
    var targetWeightText by remember { mutableStateOf("70") }
    var targetDaysText by remember { mutableStateOf("60") }
    var stepGoalText by remember { mutableStateOf("8000") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val parsedHeight = heightText.replace(',', '.').toDoubleOrNull() ?: 172.0
    val parsedWeight = currentWeightText.replace(',', '.').toDoubleOrNull() ?: 78.0
    val parsedTarget = targetWeightText.replace(',', '.').toDoubleOrNull() ?: 70.0
    val parsedDays = targetDaysText.toIntOrNull()?.coerceIn(1, 1095) ?: 60

    val previewBmi = HealthMetricsCalculator.calculateBmi(parsedWeight, parsedHeight)
    val previewCategory = HealthMetricsCalculator.bmiCategory(previewBmi)
    val previewPlan = HealthMetricsCalculator.calculateCaloriePlan(
        currentWeightKg = parsedWeight,
        heightCm = parsedHeight,
        targetWeightKg = parsedTarget,
        targetDays = parsedDays,
        customCalorieGoal = 0
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        NavyPrimarySoft.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_mascot_kivilcim_1796842102057),
                    contentDescription = stringResource(R.string.cd_mascot_kivilcim),
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.onboarding_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.onboarding_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live BMI & Calorie Preview Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(2.dp, RoyalBlue.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Boy-Kilo Endeksi (BKİ)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", previewBmi)} • ${previewCategory.labelTr}",
                                style = MaterialTheme.typography.titleLarge,
                                color = NavyPrimary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SkyCyanSoft,
                            border = BorderStroke(1.dp, SkyCyanDeep)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    text = "Günlük Öneri",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${previewPlan.dailyTargetKcal} kcal",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    BmiSpectrumBar(bmi = previewBmi)

                    if (previewPlan.isAggressivePace) {
                        Text(
                            text = "Not: Seçtiğin süre oldukça hızlı bir tempo gerektiriyor; sağlıklı sınır için günlük kalori hedefi dengelendi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCrimson
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        label = { Text(stringResource(R.string.field_display_name)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_name_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) },
                            label = { Text(stringResource(R.string.field_height_cm)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_height_input")
                        )
                        OutlinedTextField(
                            value = currentWeightText,
                            onValueChange = { currentWeightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) },
                            label = { Text(stringResource(R.string.field_current_weight_kg)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_weight_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = targetWeightText,
                            onValueChange = { targetWeightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) },
                            label = { Text(stringResource(R.string.field_target_weight_kg)) },
                            supportingText = { Text("İstediğin zaman değiştirebilirsin") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_target_weight_input")
                        )
                        OutlinedTextField(
                            value = targetDaysText,
                            onValueChange = { targetDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Hedef Gün") },
                            supportingText = { Text("Kaç günde?") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("onboarding_target_days_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(30, 60, 90, 120).forEach { preset ->
                            FilterChip(
                                selected = targetDaysText == preset.toString(),
                                onClick = { targetDaysText = preset.toString() },
                                label = { Text("$preset gün") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimarySoft,
                                    selectedLabelColor = NavyPrimary
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = stepGoalText,
                        onValueChange = { stepGoalText = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text(stringResource(R.string.field_step_goal)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_step_goal_input")
                    )
                }
            }

            if (!validationError.isNullOrBlank()) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AlertCrimson,
                    fontWeight = FontWeight.SemiBold
                )
            }

            TactileButton(
                text = if (isSaving) "Kaydediliyor…" else stringResource(R.string.onboarding_start_button),
                enabled = !isSaving,
                onClick = {
                    val h = heightText.replace(',', '.').toDoubleOrNull()
                    val w = currentWeightText.replace(',', '.').toDoubleOrNull()
                    val tw = targetWeightText.replace(',', '.').toDoubleOrNull()
                    val days = targetDaysText.toIntOrNull()
                    val steps = stepGoalText.toIntOrNull()
                    when {
                        h == null || h !in 80.0..250.0 -> validationError = "Lütfen 80 ile 250 cm arası geçerli bir boy gir."
                        w == null || w !in 20.0..350.0 -> validationError = "Lütfen 20 ile 350 kg arası geçerli bir güncel kilo gir."
                        tw == null || tw !in 20.0..350.0 -> validationError = "Lütfen 20 ile 350 kg arası geçerli bir hedef kilo gir."
                        days == null || days !in 1..1095 -> validationError = "Hedef süresi 1 ile 1095 gün arasında olmalı."
                        steps == null || steps !in 500..100000 -> validationError = "Günlük adım hedefi en az 500 olmalı."
                        else -> {
                            validationError = null
                            onSubmit(name.trim(), h, w, tw, days, steps)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_submit_button")
            )

            Spacer(Modifier.height(16.dp))
        }
    }
}
