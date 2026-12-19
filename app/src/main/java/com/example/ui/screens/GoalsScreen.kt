package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.TactileButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanDeep
import com.example.viewmodel.TrackerUiState
import java.util.Locale

@Composable
fun GoalsScreen(
    state: TrackerUiState.Ready,
    userEmail: String?,
    isSaving: Boolean,
    hasHardwareSensor: Boolean,
    hasSensorPermission: Boolean,
    sensorActive: Boolean,
    onRequestSensorPermission: () -> Unit,
    darkModeEnabled: Boolean = false,
    onToggleDarkMode: (Boolean) -> Unit = {},
    geminiApiKey: String = "",
    onSaveGeminiApiKey: (String) -> Unit = {},
    onOpenWaterSettings: () -> Unit = {},
    waterGoalSummary: String = "2500 ml / gün",
    onSaveGoals: (
        displayName: String,
        heightCm: Double,
        targetWeightKg: Double,
        targetDays: Int,
        dailyStepGoal: Int,
        customCalorieGoal: Int,
        resetStartDate: Boolean
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    var displayName by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
    var heightText by remember(profile) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile?.heightCm ?: 170.0))
    }
    var targetWeightText by remember(profile) {
        mutableStateOf(String.format(Locale.US, "%.1f", profile?.targetWeightKg ?: 68.0))
    }
    var targetDaysText by remember(profile) {
        mutableStateOf((profile?.targetDays ?: 60L).toString())
    }
    var stepGoalText by remember(profile) {
        mutableStateOf((profile?.dailyStepGoal ?: 8000L).toString())
    }
    var customCalorieText by remember(profile) {
        val c = profile?.customCalorieGoal ?: 0L
        mutableStateOf(if (c > 0L) c.toString() else "")
    }
    var resetStartDate by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Hedefim & Profil",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Hedef kilonu, süreni ve günlük kalori/adım planını istediğin zaman güncelle",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RoyalBlue
                    )
                }
            }

            // Editable Goal Form Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it.take(40) },
                            label = { Text(stringResource(R.string.field_display_name)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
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
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = targetWeightText,
                                onValueChange = { targetWeightText = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(5) },
                                label = { Text(stringResource(R.string.field_target_weight_kg)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("goals_target_weight_input")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = targetDaysText,
                                onValueChange = { targetDaysText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Hedef Süre (Gün)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("goals_target_days_input")
                            )
                            OutlinedTextField(
                                value = stepGoalText,
                                onValueChange = { stepGoalText = it.filter { ch -> ch.isDigit() }.take(6) },
                                label = { Text(stringResource(R.string.field_step_goal)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = customCalorieText,
                            onValueChange = { customCalorieText = it.filter { ch -> ch.isDigit() }.take(5) },
                            label = { Text(stringResource(R.string.field_custom_calorie)) },
                            supportingText = {
                                Text("Boş bırakırsan BKİ ve hedef sürene göre otomatik hesaplanır (${state.caloriePlan.dailyTargetKcal} kcal).")
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Checkbox(
                                checked = resetStartDate,
                                onCheckedChange = { resetStartDate = it }
                            )
                            Text(
                                text = "Hedef gün geri sayımını bugünden yeniden başlat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!validationError.isNullOrBlank()) {
                            Text(
                                text = validationError.orEmpty(),
                                color = AlertCrimson,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        TactileButton(
                            text = if (isSaving) "Kaydediliyor…" else "Hedefleri Güncelle",
                            enabled = !isSaving,
                            onClick = {
                                val h = heightText.replace(',', '.').toDoubleOrNull()
                                val tw = targetWeightText.replace(',', '.').toDoubleOrNull()
                                val days = targetDaysText.toIntOrNull()
                                val steps = stepGoalText.toIntOrNull()
                                val cal = customCalorieText.toIntOrNull() ?: 0
                                when {
                                    h == null || h !in 80.0..250.0 -> validationError = "Boy 80-250 cm aralığında olmalı."
                                    tw == null || tw !in 20.0..350.0 -> validationError = "Hedef kilo 20-350 kg aralığında olmalı."
                                    days == null || days !in 1..1095 -> validationError = "Hedef süre 1-1095 gün arasında olmalı."
                                    steps == null || steps !in 500..100000 -> validationError = "Adım hedefi 500-100000 arasında olmalı."
                                    cal != 0 && cal !in 1000..6000 -> validationError = "Özel kalori hedefi 1000-6000 kcal arasında olmalı veya boş bırakılmalı."
                                    else -> {
                                        validationError = null
                                        onSaveGoals(displayName.trim(), h, tw, days, steps, cal, resetStartDate)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goals_save_button")
                        )
                    }
                }
            }

            // Appearance, Water Reminder & AI Settings Card
            item {
                var keyDraft by remember(geminiApiKey) { mutableStateOf(geminiApiKey) }
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.DarkMode, contentDescription = null, tint = NavyPrimary)
                                Column {
                                    Text("Modern Koyu Mod", style = MaterialTheme.typography.titleMedium)
                                    Text("Gece kullanımı için göz yormayan tema", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(checked = darkModeEnabled, onCheckedChange = onToggleDarkMode)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = RoyalBlue)
                                Column {
                                    Text("Su Hatırlatıcı", style = MaterialTheme.typography.titleMedium)
                                    Text(waterGoalSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            OutlinedButton(onClick = onOpenWaterSettings, shape = RoundedCornerShape(12.dp)) {
                                Text("Ayarla")
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = NavyPrimary)
                            Text("AI Yemek Analizi (Gemini API)", style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedTextField(
                            value = keyDraft,
                            onValueChange = { keyDraft = it.trim() },
                            label = { Text("Gemini API Anahtarı (İsteğe Bağlı)") },
                            placeholder = { Text("aistudio.google.com/apikey") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = { onSaveGeminiApiKey(keyDraft) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("API Anahtarını Kaydet")
                        }
                    }
                }
            }

            // Step Sensor Status Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sensors,
                                contentDescription = null,
                                tint = RoyalBlue,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Adım Sensörü Durumu", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = when {
                                        sensorActive -> "Aktif — Cihaz adımlarını otomatik kaydediyor."
                                        !hasHardwareSensor -> "Bu cihazda adım sayar donanımı bulunmuyor; manuel giriş kullanabilirsin."
                                        else -> "İzin bekleniyor — Otomatik takip için aktivite izni ver."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (hasHardwareSensor && !hasSensorPermission) {
                            TactileButton(
                                text = stringResource(R.string.action_enable_sensor),
                                containerColor = SkyCyan,
                                shadowColor = SkyCyanDeep,
                                contentColor = androidx.compose.ui.graphics.Color.White,
                                onClick = onRequestSensorPermission,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Cloud Account & Sign-Out Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountCircle,
                                contentDescription = null,
                                tint = NavyPrimary,
                                modifier = Modifier.size(32.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hesap & Yedekleme", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = userEmail ?: "Cihazda yerel oturum aktif",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AlertCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = AlertCrimson,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(8.dp))
                            Text(
                                text = stringResource(R.string.action_sign_out),
                                color = AlertCrimson,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
