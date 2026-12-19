package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.WorkoutDayPlan
import com.example.notifications.WorkoutAlertFeedback
import com.example.ui.theme.AquaCyan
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
import com.example.workout.ActiveWorkoutEngine
import com.example.workout.WorkoutSessionState
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun ActiveWorkoutScreen(
    dayPlan: WorkoutDayPlan,
    onClose: () -> Unit,
    onWorkoutFinished: (title: String, elapsedMinutes: Int) -> Unit
) {
    val context = LocalContext.current
    val exercises = dayPlan.exercises
    val totalSetsAll = remember(exercises) { ActiveWorkoutEngine.totalSets(exercises).coerceAtLeast(1) }
    val startedAtMillis = remember { mutableLongStateOf(System.currentTimeMillis()) }
    var sessionState by remember(exercises) { mutableStateOf(ActiveWorkoutEngine.initialState(exercises)) }
    var finishReported by remember { mutableStateOf(false) }

    // Timed exercise helper countdown inside ActiveSet
    var timedExerciseRunning by remember { mutableStateOf(false) }
    var timedRemainingSec by remember { mutableIntStateOf(0) }

    fun elapsedMinutesNow(): Int =
        ((System.currentTimeMillis() - startedAtMillis.longValue) / 60_000L).toInt().coerceAtLeast(1)

    // Rest countdown ticker with audio + vibration cue at 0
    LaunchedEffect(sessionState) {
        val current = sessionState
        if (current is WorkoutSessionState.Resting) {
            delay(1000L)
            val next = ActiveWorkoutEngine.tickRest(exercises, current)
            if (next is WorkoutSessionState.ActiveSet) {
                WorkoutAlertFeedback.playRestDoneAlert(context)
            }
            sessionState = next
        } else if (current is WorkoutSessionState.Completed && !finishReported && exercises.isNotEmpty()) {
            finishReported = true
            WorkoutAlertFeedback.playRestDoneAlert(context)
            onWorkoutFinished(dayPlan.title.ifBlank { "Antrenman" }, current.elapsedMinutes)
        }
    }

    // Optional timed-exercise countdown
    LaunchedEffect(timedExerciseRunning, timedRemainingSec) {
        if (timedExerciseRunning && timedRemainingSec > 0) {
            delay(1000L)
            timedRemainingSec--
            if (timedRemainingSec == 0) {
                timedExerciseRunning = false
                WorkoutAlertFeedback.playRestDoneAlert(context)
            }
        }
    }

    val completedSets = ActiveWorkoutEngine.completedSetsCount(exercises, sessionState)
    val overallProgress by animateFloatAsState(
        targetValue = (completedSets.toFloat() / totalSetsAll.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 350, easing = LinearEasing),
        label = "workout_overall_progress"
    )

    val bgBrush = when (sessionState) {
        is WorkoutSessionState.Resting -> Brush.verticalGradient(listOf(OceanBlueSoft, Color.White))
        is WorkoutSessionState.Completed -> Brush.verticalGradient(listOf(ElectricGreenSoft, Color.White))
        else -> Brush.verticalGradient(listOf(CoralEnergySoft, Color.White))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar with close button + overall progress
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dayPlan.title.ifBlank { "Aktif Antrenman Modu" },
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$completedSets / $totalSetsAll set tamamlandı",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color.White, CircleShape)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Çıkış", tint = CoralEnergyDeep)
                    }
                }
                LinearProgressIndicator(
                    progress = { overallProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = when (sessionState) {
                        is WorkoutSessionState.Resting -> OceanBlue
                        is WorkoutSessionState.Completed -> ElectricGreen
                        else -> CoralEnergy
                    },
                    trackColor = Color.White.copy(alpha = 0.85f)
                )
            }

            // Center interactive state area
            when (val s = sessionState) {
                is WorkoutSessionState.ActiveSet -> {
                    val ex = exercises[s.exerciseIndex]
                    val nextEx = exercises.getOrNull(s.exerciseIndex + 1)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = CoralEnergy.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "HAREKET ${s.exerciseIndex + 1} / ${exercises.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CoralEnergyDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                            )
                        }

                        Card(
                            shape = RoundedCornerShape(32.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(2.dp, CoralEnergy.copy(alpha = 0.25f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 30.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Text(
                                    text = ex.name,
                                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp),
                                    color = CoralEnergyDeep,
                                    textAlign = TextAlign.Center,
                                    fontWeight = FontWeight.Bold
                                )

                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = OceanBlueSoft
                                ) {
                                    Text(
                                        text = "${s.setNumber}. Set / ${s.totalSets}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = OceanBlueDeep,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                    )
                                }

                                Text(
                                    text = ex.targetLabel().uppercase(Locale("tr", "TR")),
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 42.sp),
                                    color = Color(0xFF101828),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )

                                // Set progress dots
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    repeat(s.totalSets) { idx ->
                                        val dotNum = idx + 1
                                        val dotColor = when {
                                            dotNum < s.setNumber -> ElectricGreen
                                            dotNum == s.setNumber -> CoralEnergy
                                            else -> Color(0xFFE2E8F0)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(if (dotNum == s.setNumber) 18.dp else 13.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    }
                                }

                                if (ex.isTimedSeconds) {
                                    Spacer(Modifier.height(4.dp))
                                    val displaySec = if (timedExerciseRunning || timedRemainingSec > 0) timedRemainingSec else ex.targetValue
                                    OutlinedButton(
                                        onClick = {
                                            if (timedExerciseRunning) {
                                                timedExerciseRunning = false
                                            } else {
                                                if (timedRemainingSec <= 0) timedRemainingSec = ex.targetValue
                                                timedExerciseRunning = true
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.5.dp, OceanBlue)
                                    ) {
                                        Icon(
                                            imageVector = if (timedExerciseRunning) Icons.Filled.Timer else Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = OceanBlue
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (timedExerciseRunning) "Süre: ${displaySec} sn (Durdur)" else "Süreyi Başlat (${displaySec} sn)",
                                            color = OceanBlueDeep,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        if (nextEx != null && s.setNumber == s.totalSets) {
                            Text(
                                text = "Sıradaki hareket: ${nextEx.name} (${nextEx.sets}×${nextEx.targetLabel()})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Text(
                                text = "Seti bitirdiğinde ${ex.restSeconds} sn mola sayacı otomatik başlar",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Giant "Seti Bitirdim" Button
                    Button(
                        onClick = {
                            timedExerciseRunning = false
                            timedRemainingSec = 0
                            sessionState = ActiveWorkoutEngine.completeCurrentSet(
                                exercises = exercises,
                                current = s,
                                elapsedMinutes = elapsedMinutesNow()
                            )
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(72.dp)
                            .background(
                                Brush.horizontalGradient(listOf(CoralEnergy, EnergyOrange)),
                                RoundedCornerShape(24.dp)
                            )
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "SETİ BİTİRDİM",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is WorkoutSessionState.Resting -> {
                    val nextEx = exercises.getOrNull(s.nextExerciseIndex)
                    val progress = (s.remainingSeconds.toFloat() / s.totalRestSeconds.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    val animatedArc by animateFloatAsState(
                        targetValue = progress * 360f,
                        animationSpec = tween(durationMillis = 850, easing = LinearEasing),
                        label = "rest_countdown_arc"
                    )
                    val mins = s.remainingSeconds / 60
                    val secs = s.remainingSeconds % 60
                    val formattedCountdown = String.format(Locale.US, "%02d:%02d", mins, secs)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Surface(shape = RoundedCornerShape(50), color = OceanBlueSoft) {
                            Text(
                                text = "DİNLENME MOLASI",
                                style = MaterialTheme.typography.labelLarge,
                                color = OceanBlueDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
                            )
                        }

                        // Large animated countdown ring
                        Box(
                            modifier = Modifier.size(240.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 20.dp.toPx()
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                val topLeft = Offset(stroke / 2f, stroke / 2f)
                                drawArc(
                                    color = OceanBlueSoft,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(AquaCyan, OceanBlue, ElectricGreen, AquaCyan)),
                                    startAngle = -90f,
                                    sweepAngle = animatedArc,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formattedCountdown,
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 54.sp),
                                    color = OceanBlueDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "nefes al ve hazırlan",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (nextEx != null) {
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, OceanBlue.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Sıradaki",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OceanBlue
                                    )
                                    Text(
                                        text = "${nextEx.name} — ${s.nextSetNumber}. Set / ${nextEx.targetLabel()}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFF101828),
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { sessionState = ActiveWorkoutEngine.adjustRest(s, -15) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("15 sn", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { sessionState = ActiveWorkoutEngine.adjustRest(s, 15) },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text("15 sn", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Button(
                        onClick = {
                            WorkoutAlertFeedback.playRestDoneAlert(context)
                            sessionState = ActiveWorkoutEngine.advanceAfterRest(exercises, s)
                        },
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(
                                Brush.horizontalGradient(listOf(OceanBlue, AquaCyan)),
                                RoundedCornerShape(22.dp)
                            )
                    ) {
                        Icon(Icons.Filled.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "MOLAYI GEÇ & DEVAM ET",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                is WorkoutSessionState.Completed -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ElectricGreen,
                            modifier = Modifier.size(108.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(56.dp))
                            }
                        }
                        Text(
                            text = "TEBRİKLER!",
                            style = MaterialTheme.typography.displayLarge,
                            color = ElectricGreenDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${s.totalExercises} hareket ve ${s.totalSetsCompleted} seti başarıyla tamamladın! Günlük spor görevin kaydedildi (+30 XP).",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF101828),
                            textAlign = TextAlign.Center
                        )
                        Surface(shape = RoundedCornerShape(16.dp), color = Color.White, border = BorderStroke(1.dp, ElectricGreen)) {
                            Text(
                                text = "Toplam Süre: ${s.elapsedMinutes} dk",
                                style = MaterialTheme.typography.titleLarge,
                                color = ElectricGreenDeep,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = onClose,
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .background(
                                Brush.horizontalGradient(listOf(ElectricGreen, AquaCyan)),
                                RoundedCornerShape(22.dp)
                            )
                    ) {
                        Text(
                            text = "ANA EKRANA DÖN",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
