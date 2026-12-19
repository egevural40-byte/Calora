package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.MealPhotoManager
import com.example.data.CaloraExtrasState
import com.example.data.DateKeys
import com.example.data.MealEntry
import com.example.data.MealExtra
import com.example.data.MealType
import com.example.data.WeekDayUtils
import com.example.data.WeeklyMealPlanItem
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
import com.example.viewmodel.TrackerUiState
import kotlin.math.abs

@Composable
fun MealsScreen(
    state: TrackerUiState.Ready,
    extras: CaloraExtrasState,
    onSelectDate: (String) -> Unit,
    onAddMealClick: (openPhotoDirectly: Boolean) -> Unit,
    onEditMealClick: (MealEntry) -> Unit,
    onDeleteMealClick: (String) -> Unit,
    onCompletePlanSlotWithTick: (WeeklyMealPlanItem) -> Unit,
    onCompletePlanSlotWithPhoto: (WeeklyMealPlanItem) -> Unit,
    onSaveMealPlan: (WeeklyMealPlanItem) -> Unit,
    onDeleteMealPlan: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Günlük & Fotoğraflar, 1 = Haftalık Plan
    var planSelectedDay by remember { mutableIntStateOf(WeekDayUtils.todayIsoDayOfWeek()) }
    var editingPlanItem by remember { mutableStateOf<WeeklyMealPlanItem?>(null) }
    var addingPlanType by remember { mutableStateOf<MealType?>(null) }

    val targetKcal = state.caloriePlan.dailyTargetKcal.coerceAtLeast(1)
    val consumed = state.consumedCalories
    val remaining = targetKcal - consumed
    val ratio = (consumed.toFloat() / targetKcal.toFloat()).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = ratio * 240f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "calorie_arc"
    )

    val dayProtein = state.selectedMeals.sumOf { extras.mealExtras[it.id]?.proteinG ?: 0 }
    val dayCarbs = state.selectedMeals.sumOf { extras.mealExtras[it.id]?.carbsG ?: 0 }
    val dayFat = state.selectedMeals.sumOf { extras.mealExtras[it.id]?.fatG ?: 0 }

    val selectedIsoDay = WeekDayUtils.isoDayFromDateKey(state.selectedDateKey)
    val plannedForSelectedDate = extras.plansForDay(selectedIsoDay)
    val completedSlotIds = extras.completedSlotsForDate(state.selectedDateKey)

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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Öğünler & AI Kalori",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = DateKeys.formatReadableTr(state.selectedDateKey),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralEnergy
                            )
                        }
                    }

                    // Segmented Toggle: Günlük & Fotoğraflar | Haftalık Plan
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            listOf("Günlük & Fotoğraf", "Haftalık Plan").forEachIndexed { idx, label ->
                                val active = selectedSection == idx
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (active) 2.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedSection = idx }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (active) CoralEnergy else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedSection == 1) {
                item {
                    WeeklyMealPlanSection(
                        extras = extras,
                        selectedDay = planSelectedDay,
                        onSelectDay = { planSelectedDay = it },
                        onAddPlan = { type ->
                            editingPlanItem = null
                            addingPlanType = type
                        },
                        onEditPlan = { plan ->
                            addingPlanType = null
                            editingPlanItem = plan
                        },
                        onDeletePlan = onDeleteMealPlan
                    )
                }
            } else {
                // Compact 7-day diary date strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.last7DaysChain.forEach { day ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (day.isSelected) CoralEnergy else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (day.isSelected) CoralEnergy else MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectDate(day.dateKey) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = day.shortDayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (day.isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = day.dayNumber,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (day.isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                // Calorie Arc Gauge + Macros Card
                item {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.5.dp, CoralEnergy.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier.size(196.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 17.dp.toPx()
                                    val arcSize = Size(size.width - stroke, size.height - stroke)
                                    val topLeft = Offset(stroke / 2f, stroke / 2f)
                                    drawArc(
                                        color = CoralEnergySoft,
                                        startAngle = 150f,
                                        sweepAngle = 240f,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(
                                            colors = listOf(ElectricGreen, EnergyOrange, CoralEnergy, ElectricGreen)
                                        ),
                                        startAngle = 150f,
                                        sweepAngle = animatedSweep,
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = CoralEnergy,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "$consumed",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "/ $targetKcal kcal",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                CalorieMiniStat(
                                    label = if (remaining >= 0) "Kalan" else "Aşılan",
                                    value = "${abs(remaining)} kcal",
                                    accent = if (remaining >= 0) ElectricGreenDeep else AlertCrimson
                                )
                                CalorieMiniStat(
                                    label = "Protein",
                                    value = "${dayProtein}g",
                                    accent = CoralEnergy
                                )
                                CalorieMiniStat(
                                    label = "Karb",
                                    value = "${dayCarbs}g",
                                    accent = OceanBlue
                                )
                                CalorieMiniStat(
                                    label = "Yağ",
                                    value = "${dayFat}g",
                                    accent = EnergyOrange
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TactileButton(
                                    text = "Fotoğraf / AI Ekle",
                                    containerColor = CoralEnergy,
                                    shadowColor = CoralEnergyDeep,
                                    leadingIcon = {
                                        Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = { onAddMealClick(true) },
                                    modifier = Modifier.weight(1f)
                                )
                                TactileButton(
                                    text = "Manuel",
                                    containerColor = OceanBlue,
                                    shadowColor = OceanBlueDeep,
                                    leadingIcon = {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = { onAddMealClick(false) },
                                    modifier = Modifier
                                        .weight(0.72f)
                                        .testTag("meals_screen_add_button")
                                )
                            }
                        }
                    }
                }

                // Planned Meals Checklist for Selected Date
                if (plannedForSelectedDate.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, OceanBlue.copy(alpha = 0.25f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${WeekDayUtils.fullLabelTr(selectedIsoDay)} Planındaki Öğünler",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OceanBlueDeep
                                )
                                plannedForSelectedDate.forEach { slot ->
                                    val done = completedSlotIds.contains(slot.id)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (done) ElectricGreenSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    if (!done) onCompletePlanSlotWithTick(slot)
                                                },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                    contentDescription = "Öğünü tamamla",
                                                    tint = if (done) ElectricGreenDeep else OceanBlue
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${slot.formattedTime()} • ${slot.mealType.labelTr}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (done) ElectricGreenDeep else OceanBlue
                                                )
                                                Text(
                                                    text = slot.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    textDecoration = if (done) TextDecoration.LineThrough else null,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (slot.estimatedCalories > 0) {
                                                Text(
                                                    text = "${slot.estimatedCalories} kcal",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (!done) {
                                                IconButton(
                                                    onClick = { onCompletePlanSlotWithPhoto(slot) },
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.CameraAlt,
                                                        contentDescription = "Fotoğrafla tamamla",
                                                        tint = CoralEnergy,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Logged Meal Photo Diary
                if (state.selectedMeals.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = CoralEnergySoft,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Restaurant,
                                            contentDescription = null,
                                            tint = CoralEnergy,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Bu güne ait öğün kaydı yok",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Yemeğinin fotoğrafını çek, yapay zeka kalori ve makrolarını otomatik doldursun!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    val grouped = state.selectedMeals.groupBy { it.resolvedMealType() }
                    MealType.entries.forEach { type ->
                        val mealsForType = grouped[type].orEmpty()
                        if (mealsForType.isNotEmpty()) {
                            item(key = "header_${type.name}") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = type.labelTr,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${mealsForType.sumOf { it.calories }} kcal",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = CoralEnergy
                                    )
                                }
                            }
                            items(mealsForType, key = { it.id }) { meal ->
                                MealItemCard(
                                    meal = meal,
                                    extra = extras.mealExtras[meal.id],
                                    onEdit = { onEditMealClick(meal) },
                                    onDelete = { onDeleteMealClick(meal.id) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (addingPlanType != null || editingPlanItem != null) {
        MealPlanEditorSheet(
            dayOfWeek = planSelectedDay,
            initialMealType = addingPlanType ?: editingPlanItem?.mealType ?: MealType.BREAKFAST,
            editingItem = editingPlanItem,
            onDismiss = {
                addingPlanType = null
                editingPlanItem = null
            },
            onSave = onSaveMealPlan
        )
    }
}

@Composable
private fun CalorieMiniStat(
    label: String,
    value: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MealItemCard(
    meal: MealEntry,
    extra: MealExtra?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val thumb = remember(extra?.photoPath) { MealPhotoManager.loadThumbnailBitmap(extra?.photoPath, 200) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("meal_item_${meal.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (thumb != null) {
                Image(
                    bitmap = thumb.asImageBitmap(),
                    contentDescription = meal.contents,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CoralEnergySoft,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Restaurant, contentDescription = null, tint = CoralEnergy, modifier = Modifier.size(22.dp))
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = meal.contents,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val metaParts = buildList {
                    if (!extra?.loggedTimeText.isNullOrBlank()) add(extra!!.loggedTimeText)
                    if (!extra?.portionText.isNullOrBlank()) add(extra!!.portionText)
                }
                if (metaParts.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        Text(
                            text = metaParts.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(50), color = CoralEnergySoft) {
                        Text(
                            text = "${meal.calories} kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralEnergyDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (extra != null && (extra.proteinG > 0 || extra.carbsG > 0 || extra.fatG > 0)) {
                        Surface(shape = RoundedCornerShape(50), color = OceanBlueSoft) {
                            Text(
                                text = "P:${extra.proteinG} K:${extra.carbsG} Y:${extra.fatG}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OceanBlueDeep,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_meal_${meal.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_meal),
                    tint = AlertCrimson
                )
            }
        }
    }
}
