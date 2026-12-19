package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CaloraExtrasState
import com.example.data.MealType
import com.example.data.WeekDayUtils
import com.example.data.WeeklyMealPlanItem
import com.example.ui.components.TactileButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoralEnergy
import com.example.ui.theme.CoralEnergyDeep
import com.example.ui.theme.CoralEnergySoft
import com.example.ui.theme.ElectricGreenDeep
import com.example.ui.theme.ElectricGreenSoft
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.OceanBlueDeep
import com.example.ui.theme.OceanBlueSoft

@Composable
fun WeeklyMealPlanSection(
    extras: CaloraExtrasState,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onAddPlan: (MealType) -> Unit,
    onEditPlan: (WeeklyMealPlanItem) -> Unit,
    onDeletePlan: (String) -> Unit
) {
    val plansForDay = extras.plansForDay(selectedDay)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Day of week selector
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                WeekDayUtils.isoDays.forEach { day ->
                    val selected = day == selectedDay
                    val hasPlans = extras.mealPlans.any { it.dayOfWeek == day }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            selected -> CoralEnergy
                            hasPlans -> CoralEnergySoft
                            else -> Color.Transparent
                        },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                            .clickable { onSelectDay(day) }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = WeekDayUtils.shortLabelTr(day),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    selected -> Color.White
                                    hasPlans -> CoralEnergyDeep
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "${WeekDayUtils.fullLabelTr(selectedDay)} Yemek Planı",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val plannedTotal = plansForDay.sumOf { it.estimatedCalories }
                Text(
                    text = "${plansForDay.size} öğün • Toplam ~$plannedTotal kcal",
                    style = MaterialTheme.typography.bodySmall,
                    color = OceanBlue
                )
            }
        }

        MealType.entries.forEach { type ->
            val items = plansForDay.filter { it.mealType == type }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = type.labelTr,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = OceanBlueSoft,
                            modifier = Modifier.clickable { onAddPlan(type) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = OceanBlueDeep, modifier = Modifier.size(16.dp))
                                Text("Ekle", style = MaterialTheme.typography.labelMedium, color = OceanBlueDeep, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (items.isEmpty()) {
                        Text(
                            text = "Bu öğün için henüz plan eklenmedi.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        items.forEach { plan ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onEditPlan(plan) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = plan.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.Schedule,
                                                    contentDescription = null,
                                                    tint = OceanBlue,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = plan.formattedTime(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = OceanBlue
                                                )
                                            }
                                            if (plan.estimatedCalories > 0) {
                                                Surface(shape = RoundedCornerShape(50), color = ElectricGreenSoft) {
                                                    Text(
                                                        text = "${plan.estimatedCalories} kcal",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ElectricGreenDeep,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = if (plan.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
                                                contentDescription = null,
                                                tint = if (plan.reminderEnabled) CoralEnergy else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    IconButton(onClick = { onDeletePlan(plan.id) }) {
                                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Planı sil", tint = AlertCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealPlanEditorSheet(
    dayOfWeek: Int,
    initialMealType: MealType,
    editingItem: WeeklyMealPlanItem?,
    onDismiss: () -> Unit,
    onSave: (WeeklyMealPlanItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val defaultTime = WeekDayUtils.defaultMealTime(editingItem?.mealType ?: initialMealType)

    var selectedType by remember { mutableStateOf(editingItem?.mealType ?: initialMealType) }
    var title by remember { mutableStateOf(editingItem?.title.orEmpty()) }
    var kcalText by remember { mutableStateOf(editingItem?.estimatedCalories?.takeIf { it > 0 }?.toString().orEmpty()) }
    var hourText by remember { mutableStateOf(String.format("%02d", editingItem?.reminderHour ?: defaultTime.first)) }
    var minuteText by remember { mutableStateOf(String.format("%02d", editingItem?.reminderMinute ?: defaultTime.second)) }
    var reminderEnabled by remember { mutableStateOf(editingItem?.reminderEnabled ?: true) }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "${WeekDayUtils.fullLabelTr(dayOfWeek)} • ${if (editingItem == null) "Planlanan Öğün Ekle" else "Planı Düzenle"}",
                style = MaterialTheme.typography.headlineMedium
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MealType.entries.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            if (editingItem == null) {
                                val (h, m) = WeekDayUtils.defaultMealTime(type)
                                hourText = String.format("%02d", h)
                                minuteText = String.format("%02d", m)
                            }
                        },
                        label = { Text(type.labelTr) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OceanBlueSoft,
                            selectedLabelColor = OceanBlueDeep
                        )
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(160) },
                label = { Text("Ne yiyeceksin?") },
                placeholder = { Text("Örn: Yulaf, muz, 2 haşlanmış yumurta") },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = kcalText,
                    onValueChange = { kcalText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Tahmini kcal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = hourText,
                    onValueChange = { hourText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Saat (0-23)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
                OutlinedTextField(
                    value = minuteText,
                    onValueChange = { minuteText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Dk (0-59)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(0.75f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bu saatte bildirimle hatırlat", style = MaterialTheme.typography.titleSmall)
                Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
            }

            if (!errorText.isNullOrBlank()) {
                Text(errorText.orEmpty(), color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
            }

            TactileButton(
                text = "Planı Kaydet",
                containerColor = CoralEnergy,
                shadowColor = CoralEnergyDeep,
                onClick = {
                    if (title.trim().isEmpty()) {
                        errorText = "Lütfen öğün adını gir."
                    } else {
                        val h = (hourText.toIntOrNull() ?: 12).coerceIn(0, 23)
                        val m = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
                        onSave(
                            WeeklyMealPlanItem(
                                id = editingItem?.id.orEmpty(),
                                dayOfWeek = dayOfWeek,
                                mealType = selectedType,
                                title = title.trim(),
                                estimatedCalories = (kcalText.toIntOrNull() ?: 0).coerceIn(0, 10000),
                                reminderHour = h,
                                reminderMinute = m,
                                reminderEnabled = reminderEnabled
                            )
                        )
                        onDismiss()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
