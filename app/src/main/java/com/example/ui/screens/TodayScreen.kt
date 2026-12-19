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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.DateKeys
import com.example.data.DayChainItem
import com.example.ui.components.FlameStreakPill
import com.example.ui.components.XpPill
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CoralEnergy
import com.example.ui.theme.ElectricGreen
import com.example.ui.theme.EnergyOrange
import com.example.ui.theme.IceOutline
import com.example.ui.theme.NavyInk
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyPrimaryDeep
import com.example.ui.theme.NavyPrimarySoft
import com.example.ui.theme.OceanBlue
import com.example.ui.theme.OceanBlueDeep
import com.example.ui.theme.OceanBlueSoft
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDeep
import com.example.ui.theme.RoyalBlueSoft
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyCyanDeep
import com.example.ui.theme.SkyCyanSoft
import com.example.viewmodel.TrackerUiState
import java.util.Locale
import kotlin.math.abs

@Composable
fun TodayScreen(
    state: TrackerUiState.Ready,
    sensorActive: Boolean,
    waterMl: Int = 0,
    waterGoalMl: Int = 2500,
    glassSizeMl: Int = 250,
    onAddWater: (Int) -> Unit = {},
    onOpenWaterSettings: () -> Unit = {},
    onSelectDate: (String) -> Unit,
    onOpenWeightSheet: () -> Unit,
    onOpenMealSheet: () -> Unit,
    onOpenWorkoutSheet: () -> Unit,
    onOpenStepsSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    val stepGoal = (profile?.dailyStepGoal ?: 8000L).toInt().coerceAtLeast(500)
    val todaySteps = state.selectedLog?.totalSteps ?: 0
    val targetWeight = profile?.targetWeightKg ?: 68.0
    val kgToGoal = state.latestWeightKg - targetWeight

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
            // 1. Top Bar: App Title, Date, Flame Streak & XP
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = DateKeys.formatReadableTr(state.selectedDateKey),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Hedefe ${state.remainingGoalDays} gün • BKİ ${String.format(Locale.US, "%.1f", state.currentBmi)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalBlue
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlameStreakPill(streakDays = state.streakDays)
                            XpPill(xp = state.missionProgress.xpEarned)
                        }
                    }

                    // 7-Day Connected Streak Chain Line ("Seri ve Çizgi Sistemi")
                    StreakChainStrip(
                        days = state.last7DaysChain,
                        onSelectDate = onSelectDate
                    )
                }
            }

            // 2. Dynamic Mascot Motivation Card ("Kıvılcım")
            item {
                MascotMotivationCard(
                    title = state.mascotTitle,
                    message = state.mascotMessage,
                    completedMissions = state.missionProgress.completedCount
                )
            }

            // 3. Vibrant Daily Metrics Summary Row (Calories, Weight, Steps)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactMetricCard(
                        title = "Kalori",
                        value = "${state.consumedCalories}",
                        subtitle = "/ ${state.caloriePlan.dailyTargetKcal} kcal",
                        progress = (state.consumedCalories.toFloat() / state.caloriePlan.dailyTargetKcal.coerceAtLeast(1)).coerceIn(0f, 1f),
                        accent = RoyalBlue,
                        onClick = onOpenMealSheet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_calorie_card")
                    )
                    CompactMetricCard(
                        title = "Güncel Kilo",
                        value = "${String.format(Locale.US, "%.1f", state.latestWeightKg)} kg",
                        subtitle = if (abs(kgToGoal) < 0.1) "Hedeftesin!"
                        else "${String.format(Locale.US, "%.1f", abs(kgToGoal))} kg kaldı",
                        progress = if (state.missionProgress.weightDone) 1f else 0.25f,
                        accent = NavyPrimary,
                        onClick = onOpenWeightSheet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_weight_card")
                    )
                    CompactMetricCard(
                        title = if (sensorActive) "Adım • Canlı" else "Adım",
                        value = "$todaySteps",
                        subtitle = "/ $stepGoal",
                        progress = (todaySteps.toFloat() / stepGoal).coerceIn(0f, 1f),
                        accent = SkyCyanDeep,
                        onClick = onOpenStepsSheet,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_steps_card")
                    )
                }
            }

            // 3b. Water Tracker Card (Su Takibi)
            item {
                WaterTrackerCard(
                    waterMl = waterMl,
                    goalMl = waterGoalMl,
                    glassSizeMl = glassSizeMl,
                    onAddWater = onAddWater,
                    onOpenSettings = onOpenWaterSettings
                )
            }

            // 4. Duolingo-Style Winding Daily Mission Path ("Günlük Görev Yolu")
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = stringResource(R.string.mission_path_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${state.missionProgress.completedCount}/4 görev tamamlandı",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (state.missionProgress.completedCount == 4) SkyCyanSoft else NavyPrimarySoft
                            ) {
                                Text(
                                    text = if (state.missionProgress.completedCount == 4) "TAM SERİ!" else "GÖREV YOLU",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.missionProgress.completedCount == 4) SkyCyanDeep else NavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        // Node 1: Weight
                        MissionPathNodeRow(
                            stepIndex = 1,
                            alignStart = true,
                            title = stringResource(R.string.mission_weight_title),
                            subtitle = if (state.selectedLog?.weightKg != null)
                                "${String.format(Locale.US, "%.1f", state.selectedLog.weightKg)} kg kaydedildi"
                            else "Bugünkü kilonu gir (+25 XP)",
                            icon = Icons.Filled.Scale,
                            completed = state.missionProgress.weightDone,
                            accent = NavyPrimary,
                            shadowAccent = NavyPrimaryDeep,
                            onClick = onOpenWeightSheet,
                            tag = "mission_weight_node"
                        )

                        PathConnectorCurve(
                            fromLeft = true,
                            isLit = state.missionProgress.weightDone
                        )

                        // Node 2: Meals & Calories
                        MissionPathNodeRow(
                            stepIndex = 2,
                            alignStart = false,
                            title = stringResource(R.string.mission_meals_title),
                            subtitle = if (state.selectedMeals.isNotEmpty())
                                "${state.selectedMeals.size} öğün • ${state.consumedCalories} kcal"
                            else "Öğün içeriğini ve kalorisini yaz (+25 XP)",
                            icon = Icons.Filled.Restaurant,
                            completed = state.missionProgress.mealsDone,
                            accent = RoyalBlue,
                            shadowAccent = RoyalBlueDeep,
                            onClick = onOpenMealSheet,
                            tag = "mission_meals_node"
                        )

                        PathConnectorCurve(
                            fromLeft = false,
                            isLit = state.missionProgress.mealsDone
                        )

                        // Node 3: Daily Workout
                        MissionPathNodeRow(
                            stepIndex = 3,
                            alignStart = true,
                            title = stringResource(R.string.mission_workout_title),
                            subtitle = if (state.selectedLog?.workoutCompleted == true) {
                                val type = state.selectedLog.workoutType.ifBlank { "Spor" }
                                val mins = state.selectedLog.workoutMinutes
                                if (mins > 0) "$type • $mins dk tamamlandı!" else "$type tamamlandı!"
                            } else "Bugün spor yaptın mı? (+30 XP)",
                            icon = Icons.Filled.FitnessCenter,
                            completed = state.missionProgress.workoutDone,
                            accent = NavyPrimary,
                            shadowAccent = NavyPrimaryDeep,
                            onClick = onOpenWorkoutSheet,
                            tag = "mission_workout_node"
                        )

                        PathConnectorCurve(
                            fromLeft = true,
                            isLit = state.missionProgress.workoutDone
                        )

                        // Node 4: Steps / Pedometer
                        MissionPathNodeRow(
                            stepIndex = 4,
                            alignStart = false,
                            title = stringResource(R.string.mission_steps_title),
                            subtitle = if (state.missionProgress.stepsDone)
                                "$todaySteps adım ile hedef geçildi!"
                            else "$todaySteps / $stepGoal adım • Sensör & manuel",
                            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                            completed = state.missionProgress.stepsDone,
                            accent = SkyCyan,
                            shadowAccent = SkyCyanDeep,
                            onClick = onOpenStepsSheet,
                            tag = "mission_steps_node"
                        )
                    }
                }
            }

            // 5. Sensor indicator footnote
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenStepsSheet)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Sensors,
                            contentDescription = null,
                            tint = if (sensorActive) RoyalBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (sensorActive)
                                "Adım sensörü aktif — adımların otomatik sayılıyor, istediğin zaman manuel düzenleyebilirsin."
                            else
                                "Adım sensörünü açmak veya manuel adım eklemek için buraya dokun.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun StreakChainStrip(
    days: List<DayChainItem>,
    onSelectDate: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp)
        ) {
            // Connecting streak line behind the 7 day nodes
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 15.dp)
            ) {
                val count = days.size.coerceAtLeast(2)
                val stepX = size.width / (count - 1)
                for (i in 0 until count - 1) {
                    val bothLit = days[i].hasStreakActivity && days[i + 1].hasStreakActivity
                    drawLine(
                        color = if (bothLit) RoyalBlue else IceOutline,
                        start = Offset(i * stepX, size.height / 2f),
                        end = Offset((i + 1) * stepX, size.height / 2f),
                        strokeWidth = if (bothLit) 5.dp.toPx() else 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEach { day ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectDate(day.dateKey) }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                            .testTag("day_chain_${day.dateKey}")
                    ) {
                        Text(
                            text = day.shortDayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day.isSelected) NavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (day.isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        val bg = when {
                            day.isFullFireDay -> SkyCyan
                            day.hasStreakActivity -> NavyPrimary
                            day.isSelected -> NavyPrimarySoft
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val border = when {
                            day.isSelected -> BorderStroke(2.5.dp, RoyalBlue)
                            day.hasStreakActivity -> BorderStroke(1.5.dp, NavyPrimaryDeep)
                            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        }
                        Surface(
                            shape = CircleShape,
                            color = bg,
                            border = border,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (day.isFullFireDay) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (day.hasStreakActivity) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = day.dayNumber,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (day.isSelected) NavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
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

@Composable
private fun MascotMotivationCard(
    title: String,
    message: String,
    completedMissions: Int
) {
    val mascotRes = if (completedMissions == 4) {
        R.drawable.img_mascot_celebrate_1796842104491
    } else {
        R.drawable.img_mascot_kivilcim_1796842102057
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.5.dp, RoyalBlue.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.White,
                            NavyPrimarySoft.copy(alpha = 0.72f)
                        )
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                border = BorderStroke(2.dp, RoyalBlue),
                modifier = Modifier.size(72.dp)
            ) {
                Image(
                    painter = painterResource(id = mascotRes),
                    contentDescription = stringResource(R.string.cd_mascot_kivilcim),
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun WaterTrackerCard(
    waterMl: Int,
    goalMl: Int,
    glassSizeMl: Int,
    onAddWater: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    val safeGoal = goalMl.coerceAtLeast(500)
    val ratio = (waterMl.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val glasses = waterMl / glassSizeMl.coerceAtLeast(100)
    val animatedWater by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "water_progress"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, OceanBlue.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = OceanBlueSoft,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.WaterDrop, contentDescription = null, tint = OceanBlue, modifier = Modifier.size(20.dp))
                        }
                    }
                    Column {
                        Text("Su Takibi", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(
                            text = "$waterMl / $safeGoal ml • $glasses bardak",
                            style = MaterialTheme.typography.labelMedium,
                            color = OceanBlueDeep
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = "Su hatırlatıcı ayarları", tint = OceanBlue)
                }
            }

            // Smooth ocean-blue -> aqua -> emerald gradient progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(OceanBlueSoft)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedWater)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(listOf(OceanBlue, AquaCyan, ElectricGreen))
                        )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .clickable { onAddWater(-glassSizeMl) }
                        .padding(vertical = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Remove, contentDescription = "Azalt", modifier = Modifier.size(16.dp))
                        Text("$glassSizeMl ml", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OceanBlue,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAddWater(glassSizeMl) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("1 Bardak ($glassSizeMl ml)", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = OceanBlueSoft,
                    modifier = Modifier.clickable { onAddWater(500) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("+500", style = MaterialTheme.typography.labelMedium, color = OceanBlueDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricCard(
    title: String,
    value: String,
    subtitle: String,
    progress: Float,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "metric_progress"
    )
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = accent,
                trackColor = accent.copy(alpha = 0.16f)
            )
        }
    }
}

@Composable
private fun MissionPathNodeRow(
    stepIndex: Int,
    alignStart: Boolean,
    title: String,
    subtitle: String,
    icon: ImageVector,
    completed: Boolean,
    accent: Color,
    shadowAccent: Color,
    onClick: () -> Unit,
    tag: String
) {
    val nodeBg = if (completed) SkyCyan else accent
    val nodeShadow = if (completed) SkyCyanDeep else shadowAccent
    val iconTint = Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignStart) Arrangement.Start else Arrangement.End
    ) {
        if (!alignStart) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 14.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$stepIndex. $title",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (completed) SkyCyanDeep else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Tactile 3D circular mission node
        Box(modifier = Modifier.size(width = 72.dp, height = 76.dp)) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.BottomCenter)
                    .clip(CircleShape)
                    .background(nodeShadow)
            )
            Surface(
                shape = CircleShape,
                color = nodeBg,
                border = BorderStroke(3.dp, if (completed) Color.White else RoyalBlueSoft),
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.TopCenter)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (completed) Icons.Filled.Check else icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            if (completed) {
                Surface(
                    shape = CircleShape,
                    color = NavyPrimary,
                    border = BorderStroke(1.5.dp, Color.White),
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        if (alignStart) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 14.dp)
            ) {
                Text(
                    text = "$stepIndex. $title",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (completed) SkyCyanDeep else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PathConnectorCurve(
    fromLeft: Boolean,
    isLit: Boolean
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 36.dp)
    ) {
        val startX = if (fromLeft) 0f else size.width
        val endX = if (fromLeft) size.width else 0f
        val path = Path().apply {
            moveTo(startX, 0f)
            cubicTo(
                startX, size.height * 0.65f,
                endX, size.height * 0.35f,
                endX, size.height
            )
        }
        drawPath(
            path = path,
            color = if (isLit) SkyCyan else IceOutline,
            style = Stroke(width = if (isLit) 7.dp.toPx() else 5.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
