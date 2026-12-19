package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CaloraExtrasState
import com.example.data.PlannedExercise
import com.example.data.WeekDayUtils
import com.example.data.WorkoutDayPlan
import com.example.ui.components.TactileButton
import com.example.ui.theme.AlertCrimson
import com.example.ui.theme.CoralEnergy
import com.example.ui.theme.CoralEnergyDeep
import com.example.ui.theme.CoralEnergySoft
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.ElectricGreenDeep
import com.example.ui.theme.ElectricGreenSoft
import com.example.ui.theme.EnergyOrange
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.OceanBlueDeep
import com.example.ui.theme.OceanBlueSoft
import java.util.UUID

@Composable
fun WorkoutPlanScreen(
    extras: CaloraExtrasState,
    initialDay: Int = WeekDayUtils.todayIsoDayOfWeek(),
    onSaveDayPlan: (WorkoutDayPlan) -> Unit,
    onStartWorkout: (WorkoutDayPlan) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDay by remember(initialDay) { mutableIntStateOf(initialDay) }
    val dayPlan = extras.workoutForDay(selectedDay)

    var titleDraft by remember(selectedDay, dayPlan.title) { mutableStateOf(dayPlan.title) }
    var hourDraft by remember(selectedDay, dayPlan.reminderHour) {
        mutableStateOf(String.format("%02d", dayPlan.reminderHour))
    }
    var minuteDraft by remember(selectedDay, dayPlan.reminderMinute) {
        mutableStateOf(String.format("%02d", dayPlan.reminderMinute))
    }
    var reminderDraft by remember(selectedDay, dayPlan.reminderEnabled) {
        mutableStateOf(dayPlan.reminderEnabled)
    }

    var showExerciseSheet by remember { mutableStateOf(false) }
    var editingExercise by remember { mutableStateOf<PlannedExercise?>(null) }

    val totalSets = dayPlan.exercises.sumOf { it.sets }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Antrenman Programım",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Kendi programını gir, saatinde bildirim al ve interaktif set/mola moduyla çalış!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CoralEnergy
                    )
                }
            }

            // Day-of-week selector strip
            item {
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
                            val hasWorkout = extras.workoutForDay(day).exercises.isNotEmpty()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = when {
                                    selected -> CoralEnergy
                                    hasWorkout -> ElectricGreenSoft
                                    else -> Color.Transparent
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clickable { selectedDay = day }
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
                                            hasWorkout -> ElectricGreenDeep
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Start Active Workout Big Gradient Card
            if (dayPlan.exercises.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(26.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(CoralEnergy, EnergyOrange)
                                    )
                                )
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dayPlan.title.ifBlank { "${WeekDayUtils.fullLabelTr(selectedDay)} Antrenmanı" },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${dayPlan.exercises.size} hareket • $totalSets toplam set • Bildirim: ${dayPlan.formattedTime()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = Color.White)
                                    }
                                }
                            }
                            Button(
                                onClick = { onStartWorkout(dayPlan) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = CoralEnergyDeep, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Aktif Antrenman Modunu Başlat",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CoralEnergyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Day Settings (Title + Reminder Time + Switch)
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${WeekDayUtils.fullLabelTr(selectedDay)} Ayarları",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedTextField(
                            value = titleDraft,
                            onValueChange = { titleDraft = it.take(60) },
                            label = { Text("Antrenman Adı") },
                            placeholder = { Text("Örn: Bacak & Kardiyo / Full Body") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = hourDraft,
                                onValueChange = { hourDraft = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("Saat") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = minuteDraft,
                                onValueChange = { minuteDraft = it.filter { ch -> ch.isDigit() }.take(2) },
                                label = { Text("Dakika") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = if (reminderDraft) CoralEnergy else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Switch(
                                    checked = reminderDraft,
                                    onCheckedChange = { enabled ->
                                        reminderDraft = enabled
                                        onSaveDayPlan(
                                            dayPlan.copy(
                                                title = titleDraft.trim(),
                                                reminderHour = (hourDraft.toIntOrNull() ?: 18).coerceIn(0, 23),
                                                reminderMinute = (minuteDraft.toIntOrNull() ?: 30).coerceIn(0, 59),
                                                reminderEnabled = enabled
                                            )
                                        )
                                    }
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                onSaveDayPlan(
                                    dayPlan.copy(
                                        title = titleDraft.trim(),
                                        reminderHour = (hourDraft.toIntOrNull() ?: 18).coerceIn(0, 23),
                                        reminderMinute = (minuteDraft.toIntOrNull() ?: 30).coerceIn(0, 59),
                                        reminderEnabled = reminderDraft
                                    )
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, OceanBlue),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Gün Ayarlarını Kaydet", color = OceanBlueDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Exercises List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hareket Listesi (${dayPlan.exercises.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = CoralEnergy,
                        modifier = Modifier.clickable {
                            editingExercise = null
                            showExerciseSheet = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Hareket Ekle", style = MaterialTheme.typography.labelLarge, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (dayPlan.exercises.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.FitnessCenter, contentDescription = null, tint = CoralEnergy, modifier = Modifier.size(36.dp))
                            Text(
                                text = "Bu gün için hareket eklemedin",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "\"Hareket Ekle\" butonuna basarak Squat Jump, Plank, Şınav gibi kendi set, tekrar ve mola sürelerini oluştur!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(dayPlan.exercises, key = { _, ex -> ex.id }) { index, ex ->
                    ExercisePlanCard(
                        order = index + 1,
                        exercise = ex,
                        canMoveUp = index > 0,
                        canMoveDown = index < dayPlan.exercises.lastIndex,
                        onMoveUp = {
                            val list = dayPlan.exercises.toMutableList()
                            val temp = list[index - 1]
                            list[index - 1] = list[index]
                            list[index] = temp
                            onSaveDayPlan(dayPlan.copy(exercises = list))
                        },
                        onMoveDown = {
                            val list = dayPlan.exercises.toMutableList()
                            val temp = list[index + 1]
                            list[index + 1] = list[index]
                            list[index] = temp
                            onSaveDayPlan(dayPlan.copy(exercises = list))
                        },
                        onEdit = {
                            editingExercise = ex
                            showExerciseSheet = true
                        },
                        onDelete = {
                            val updated = dayPlan.exercises.filterNot { it.id == ex.id }
                            onSaveDayPlan(dayPlan.copy(exercises = updated))
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showExerciseSheet) {
        ExerciseEditorSheet(
            editing = editingExercise,
            onDismiss = {
                showExerciseSheet = false
                editingExercise = null
            },
            onSave = { saved ->
                val list = dayPlan.exercises.toMutableList()
                val idx = list.indexOfFirst { it.id == saved.id }
                if (idx >= 0) {
                    list[idx] = saved
                } else {
                    list.add(saved)
                }
                onSaveDayPlan(
                    dayPlan.copy(
                        title = titleDraft.trim(),
                        reminderHour = (hourDraft.toIntOrNull() ?: 18).coerceIn(0, 23),
                        reminderMinute = (minuteDraft.toIntOrNull() ?: 30).coerceIn(0, 59),
                        reminderEnabled = reminderDraft,
                        exercises = list
                    )
                )
            }
        )
    }
}

@Composable
private fun ExercisePlanCard(
    order: Int,
    exercise: PlannedExercise,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = CoralEnergySoft,
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$order",
                        style = MaterialTheme.typography.titleMedium,
                        color = CoralEnergyDeep,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = ElectricGreenSoft) {
                        Text(
                            text = "${exercise.sets} Set × ${exercise.targetLabel()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricGreenDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(50), color = OceanBlueSoft) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, tint = OceanBlueDeep, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${exercise.restSeconds} sn mola",
                                style = MaterialTheme.typography.labelSmall,
                                color = OceanBlueDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Row {
                    if (canMoveUp) {
                        IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = "Yukarı", modifier = Modifier.size(16.dp))
                        }
                    }
                    if (canMoveDown) {
                        IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = "Aşağı", modifier = Modifier.size(16.dp))
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Düzenle", tint = OceanBlue, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Sil", tint = AlertCrimson, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ExerciseEditorSheet(
    editing: PlannedExercise?,
    onDismiss: () -> Unit,
    onSave: (PlannedExercise) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(editing?.name.orEmpty()) }
    var setsText by remember { mutableStateOf((editing?.sets ?: 3).toString()) }
    var targetText by remember { mutableStateOf((editing?.targetValue ?: 10).toString()) }
    var isTimed by remember { mutableStateOf(editing?.isTimedSeconds ?: false) }
    var restText by remember { mutableStateOf((editing?.restSeconds ?: 45).toString()) }
    var error by remember { mutableStateOf<String?>(null) }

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
                text = if (editing == null) "Yeni Hareket Ekle" else "Hareketi Düzenle",
                style = MaterialTheme.typography.headlineMedium
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text("Hareket Adı") },
                placeholder = { Text("Örn: Squat Jump, Şınav, Plank") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isTimed,
                    onClick = { isTimed = false },
                    label = { Text("Tekrar Sayısı") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricGreenSoft,
                        selectedLabelColor = ElectricGreenDeep
                    )
                )
                FilterChip(
                    selected = isTimed,
                    onClick = { isTimed = true },
                    label = { Text("Süre (Saniye)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = OceanBlueSoft,
                        selectedLabelColor = OceanBlueDeep
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = setsText,
                    onValueChange = { setsText = it.filter { ch -> ch.isDigit() }.take(2) },
                    label = { Text("Set Sayısı") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text(if (isTimed) "Süre (sn)" else "Tekrar") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = restText,
                    onValueChange = { restText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Mola (sn)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Text("Hızlı Dinlenme Süresi", style = MaterialTheme.typography.titleSmall)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 30, 45, 60, 90, 120).forEach { sec ->
                    FilterChip(
                        selected = restText == sec.toString(),
                        onClick = { restText = sec.toString() },
                        label = { Text("${sec} sn") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralEnergySoft,
                            selectedLabelColor = CoralEnergyDeep
                        )
                    )
                }
            }

            if (!error.isNullOrBlank()) {
                Text(error.orEmpty(), color = AlertCrimson, style = MaterialTheme.typography.bodySmall)
            }

            TactileButton(
                text = if (editing == null) "Hareketi Ekle" else "Değişiklikleri Kaydet",
                containerColor = CoralEnergy,
                shadowColor = CoralEnergyDeep,
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Lütfen hareket adını yaz."
                    } else {
                        onSave(
                            PlannedExercise(
                                id = editing?.id ?: "ex_${UUID.randomUUID().toString().take(8)}",
                                name = name.trim(),
                                sets = (setsText.toIntOrNull() ?: 3).coerceIn(1, 20),
                                targetValue = (targetText.toIntOrNull() ?: 10).coerceIn(1, 600),
                                isTimedSeconds = isTimed,
                                restSeconds = (restText.toIntOrNull() ?: 45).coerceIn(5, 600)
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
