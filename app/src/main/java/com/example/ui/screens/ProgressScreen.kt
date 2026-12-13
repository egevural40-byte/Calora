package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.DateKeys
import com.example.ui.components.BmiSpectrumBar
import com.example.ui.components.FlameStreakPill
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.FlameOrangeDeep
import com.example.ui.theme.FlameOrangeSoft
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldDeep
import com.example.viewmodel.TrackerUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    state: TrackerUiState.Ready,
    modifier: Modifier = Modifier
) {
    val profile = state.profile
    val startWeight = profile?.startWeightKg ?: state.latestWeightKg
    val targetWeight = profile?.targetWeightKg ?: 68.0
    val stepGoal = (profile?.dailyStepGoal ?: 8000L).toInt().coerceAtLeast(500)
    val weightPoints = state.allLogs
        .filter { it.weightKg != null }
        .sortedBy { it.dateKey }
        .takeLast(14)

    val totalWorkouts = state.allLogs.count { it.workoutCompleted }
    val maxStepsDay = state.allLogs.maxOfOrNull { it.totalSteps } ?: 0
    val weightDiffFromStart = state.latestWeightKg - startWeight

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "İlerleme & Çizgi Grafiği",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Kilo çizgin, BKİ endeksin ve alevli serin",
                            style = MaterialTheme.typography.bodyMedium,
                            color = FlameOrange
                        )
                    }
                    FlameStreakPill(streakDays = state.streakDays)
                }
            }

            // 1. Target Countdown & Weight Summary Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ProgressHighlightTile(
                        label = "Hedefe Kalan",
                        value = "${state.remainingGoalDays} gün",
                        sub = "${profile?.targetDays ?: 60} günlük plan",
                        accent = FlameOrange,
                        modifier = Modifier.weight(1f)
                    )
                    ProgressHighlightTile(
                        label = "Hedef Kilo",
                        value = "${String.format(Locale.US, "%.1f", targetWeight)} kg",
                        sub = "${String.format(Locale.US, "%.1f", abs(state.latestWeightKg - targetWeight))} kg fark",
                        accent = CoralFlame,
                        modifier = Modifier.weight(1f)
                    )
                    ProgressHighlightTile(
                        label = "Değişim",
                        value = "${if (weightDiffFromStart > 0) "+" else ""}${String.format(Locale.US, "%.1f", weightDiffFromStart)} kg",
                        sub = "Başlangıç: ${String.format(Locale.US, "%.1f", startWeight)}",
                        accent = SunGoldDeep,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Weight Trend Line Chart with Dashed Target Goal Line
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, FlameOrange.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Kilo Trend Çizgisi",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Kesikli çizgi hedef kilonu (${String.format(Locale.US, "%.1f", targetWeight)} kg) gösterir",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (weightPoints.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Kilo grafiğinin çizilmesi için Bugün sekmesinden güncel kilonu gir!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            WeightTrendLineChart(
                                points = weightPoints.map { it.dateKey to (it.weightKg ?: state.latestWeightKg) },
                                targetWeightKg = targetWeight
                            )
                        }
                    }
                }
            }

            // 3. BMI (Boy-Kilo Endeksi) Gauge Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, SunGold.copy(alpha = 0.65f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Boy-Kilo Endeksi (BKİ)",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Boy: ${(profile?.heightCm ?: 170.0).toInt()} cm • Hedef BKİ: ${String.format(Locale.US, "%.1f", state.targetBmi)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = FlameOrangeSoft,
                                border = BorderStroke(1.dp, FlameOrange)
                            ) {
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", state.currentBmi)} • ${state.bmiCategory.labelTr}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FlameOrangeDeep,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        BmiSpectrumBar(bmi = state.currentBmi)

                        Text(
                            text = state.bmiCategory.tipTr,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 4. Weekly Steps Bar Chart
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Son 7 Gün Adım Performansı",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val logsByDate = state.allLogs.associateBy { it.dateKey }
                        val barItems = (-6..0).map { offset ->
                            val key = DateKeys.offsetFromToday(offset)
                            DateKeys.shortWeekdayTr(key) to (logsByDate[key]?.totalSteps ?: 0)
                        }
                        val maxVal = max(stepGoal, barItems.maxOfOrNull { it.second } ?: stepGoal)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            barItems.forEach { (label, steps) ->
                                val fraction = (steps.toFloat() / maxVal.coerceAtLeast(1)).coerceIn(0.06f, 1f)
                                val hitGoal = steps >= stepGoal
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (steps >= 1000) "${steps / 1000}b" else "$steps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hitGoal) FlameOrange else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .height((84 * fraction).dp)
                                            .widthIn(min = 20.dp, max = 28.dp)
                                            .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                                            .background(
                                                if (hitGoal) Brush.verticalGradient(listOf(SunGold, FlameOrange))
                                                else Brush.verticalGradient(listOf(FlameOrange.copy(alpha = 0.5f), CoralFlame.copy(alpha = 0.4f)))
                                            )
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Milestone Badges
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Alev Rozetlerin",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MilestoneBadge(
                                title = "İlk Kıvılcım",
                                unlocked = weightPoints.isNotEmpty(),
                                icon = Icons.Filled.Scale
                            )
                            MilestoneBadge(
                                title = "3 Gün Seri",
                                unlocked = state.streakDays >= 3,
                                icon = Icons.Filled.LocalFireDepartment
                            )
                            MilestoneBadge(
                                title = "7 Gün Alev",
                                unlocked = state.streakDays >= 7,
                                icon = Icons.Filled.EmojiEvents
                            )
                            MilestoneBadge(
                                title = "Spor Tutkunu",
                                unlocked = totalWorkouts >= 1,
                                icon = Icons.Filled.FitnessCenter
                            )
                            MilestoneBadge(
                                title = "Adım Şampiyonu",
                                unlocked = maxStepsDay >= stepGoal,
                                icon = Icons.AutoMirrored.Filled.DirectionsWalk
                            )
                            MilestoneBadge(
                                title = "Tam Gün 4/4",
                                unlocked = state.missionProgress.completedCount == 4,
                                icon = Icons.Filled.Star
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ProgressHighlightTile(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun WeightTrendLineChart(
    points: List<Pair<String, Double>>,
    targetWeightKg: Double
) {
    val allValues = points.map { it.second } + targetWeightKg
    val minVal = (allValues.minOrNull() ?: 60.0) - 1.5
    val maxVal = (allValues.maxOrNull() ?: 85.0) + 1.5
    val range = (maxVal - minVal).coerceAtLeast(2.0)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                val width = size.width
                val height = size.height

                fun yFor(weight: Double): Float {
                    val norm = ((weight - minVal) / range).toFloat().coerceIn(0f, 1f)
                    return height - (norm * height)
                }

                // Dashed target weight line
                val targetY = yFor(targetWeightKg)
                drawLine(
                    color = CoralFlame,
                    start = Offset(0f, targetY),
                    end = Offset(width, targetY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )

                val coords = points.mapIndexed { idx, (_, w) ->
                    val x = if (points.size == 1) width / 2f else (idx.toFloat() / (points.size - 1)) * width
                    Offset(x, yFor(w))
                }

                if (coords.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 1 until coords.size) {
                            val prev = coords[i - 1]
                            val curr = coords[i]
                            val midX = (prev.x + curr.x) / 2f
                            cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(coords.last().x, height)
                        lineTo(coords.first().x, height)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                FlameOrange.copy(alpha = 0.28f),
                                FlameOrange.copy(alpha = 0.02f)
                            )
                        )
                    )

                    drawPath(
                        path = linePath,
                        brush = Brush.horizontalGradient(listOf(SunGold, FlameOrange, CoralFlame)),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                coords.forEach { pt ->
                    drawCircle(color = Color.White, radius = 7.dp.toPx(), center = pt)
                    drawCircle(color = FlameOrange, radius = 4.5.dp.toPx(), center = pt)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val first = points.first()
            val last = points.last()
            Text(
                text = "${DateKeys.formatShortTr(first.first)}: ${String.format(Locale.US, "%.1f", first.second)} kg",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Hedef: ${String.format(Locale.US, "%.1f", targetWeightKg)} kg",
                style = MaterialTheme.typography.labelSmall,
                color = CoralFlame,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${DateKeys.formatShortTr(last.first)}: ${String.format(Locale.US, "%.1f", last.second)} kg",
                style = MaterialTheme.typography.labelSmall,
                color = FlameOrange,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun MilestoneBadge(
    title: String,
    unlocked: Boolean,
    icon: ImageVector
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (unlocked) SunGold.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.5.dp, if (unlocked) SunGoldDeep else MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) FlameOrange else MaterialTheme.colorScheme.outline),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (unlocked) EspressoInk else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
