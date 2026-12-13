package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.CoralFlame
import com.example.ui.theme.CoralFlameDeep
import com.example.ui.theme.EspressoInk
import com.example.ui.theme.FlameOrange
import com.example.ui.theme.FlameOrangeDeep
import com.example.ui.theme.SkyAzure
import com.example.ui.theme.SunGold
import com.example.ui.theme.SunGoldDeep
import com.example.ui.theme.SunsetMagenta
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val startXFraction: Float,
    val startYFraction: Float,
    val velocityX: Float,
    val velocityY: Float,
    val color: Color,
    val widthDp: Float,
    val heightDp: Float,
    val rotationSpeed: Float,
    val initialRotation: Float,
    val isCircle: Boolean
)

/**
 * Full-screen vibrant tangerine, coral & gold confetti particle burst (no green!).
 */
@Composable
fun ConfettiBurstOverlay(
    triggerKey: Int,
    bannerText: String?,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (triggerKey == 0) return

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val palette = listOf(
            FlameOrange,
            CoralFlame,
            SunGold,
            SunsetMagenta,
            Color(0xFFFFD84D),
            Color(0xFFFF8C42),
            Color.White
        )
        val rng = Random(triggerKey * 97 + 13)
        List(72) {
            val angle = rng.nextDouble(0.0, 2.0 * PI)
            val speed = rng.nextFloat() * 0.55f + 0.25f
            ConfettiParticle(
                startXFraction = rng.nextFloat() * 0.8f + 0.1f,
                startYFraction = rng.nextFloat() * 0.2f + 0.12f,
                velocityX = (cos(angle) * speed).toFloat(),
                velocityY = (sin(angle) * speed - 0.55f).toFloat(),
                color = palette[rng.nextInt(palette.size)],
                widthDp = rng.nextFloat() * 9f + 6f,
                heightDp = rng.nextFloat() * 14f + 6f,
                rotationSpeed = rng.nextFloat() * 480f - 240f,
                initialRotation = rng.nextFloat() * 360f,
                isCircle = rng.nextFloat() < 0.28f
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = LinearEasing)
        )
        onFinished()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = if (t < 0.72f) 1f else ((1f - t) / 0.28f).coerceIn(0f, 1f)
            val gravity = 1.65f
            particles.forEach { p ->
                val x = (p.startXFraction + p.velocityX * t) * size.width
                val y = (p.startYFraction + p.velocityY * t + 0.5f * gravity * t * t) * size.height
                if (y in -40f..(size.height + 40f)) {
                    val rot = p.initialRotation + p.rotationSpeed * t
                    val wPx = p.widthDp.dp.toPx()
                    val hPx = p.heightDp.dp.toPx()
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        if (p.isCircle) {
                            drawCircle(
                                color = p.color.copy(alpha = alpha),
                                radius = wPx * 0.5f,
                                center = Offset(x, y)
                            )
                        } else {
                            drawRoundRect(
                                color = p.color.copy(alpha = alpha),
                                topLeft = Offset(x - wPx / 2f, y - hPx / 2f),
                                size = Size(wPx, hPx),
                                cornerRadius = CornerRadius(3f, 3f)
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !bannerText.isNullOrBlank() && progress.value < 0.85f,
            enter = fadeIn() + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 76.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = FlameOrange,
                shadowElevation = 10.dp,
                border = BorderStroke(2.dp, SunGold)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        tint = SunGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = bannerText.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Duolingo-style celebration modal when all 4 daily missions are completed.
 */
@Composable
fun FullDayCelebrationDialog(
    streakDays: Int,
    totalXp: Int,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(EspressoInk.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(3.dp, SunGold)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_mascot_celebrate_1796842104491),
                        contentDescription = stringResource(R.string.cd_mascot_celebrate),
                        modifier = Modifier
                            .size(168.dp)
                            .clip(RoundedCornerShape(28.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.celebration_full_day_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = FlameOrange,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.celebration_full_day_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlameStreakPill(streakDays = streakDays)
                        XpPill(xp = totalXp)
                    }
                    Spacer(Modifier.height(24.dp))
                    TactileButton(
                        text = stringResource(R.string.celebration_continue),
                        onClick = onDismiss,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("celebration_continue_button")
                    )
                }
            }

            ConfettiBurstOverlay(
                triggerKey = streakDays * 31 + totalXp + 7,
                bannerText = null,
                onFinished = {}
            )
        }
    }
}

/**
 * Duolingo-inspired 3D tactile push button with solid bottom lip depth and spring animation.
 */
@Composable
fun TactileButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = FlameOrange,
    shadowColor: Color = FlameOrangeDeep,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    height: Dp = 54.dp,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 4.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "tactile_offset"
    )

    Box(modifier = modifier.height(height + 4.dp)) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(18.dp))
                .background(if (enabled) shadowColor else MaterialTheme.colorScheme.outline)
        )
        Button(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactionSource,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressOffset)
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun FlameStreakPill(
    streakDays: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = FlameOrange.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, FlameOrange)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = stringResource(R.string.cd_streak_flame),
                tint = FlameOrange,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "$streakDays Gün",
                style = MaterialTheme.typography.labelLarge,
                color = FlameOrangeDeep,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun XpPill(
    xp: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = SunGold.copy(alpha = 0.22f),
        border = BorderStroke(1.5.dp, SunGoldDeep)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bolt,
                contentDescription = null,
                tint = SunGoldDeep,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "$xp XP",
                style = MaterialTheme.typography.labelLarge,
                color = EspressoInk,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Vibrant no-green BMI spectrum bar (SkyAzure -> SunGold -> FlameOrange -> CoralFlame).
 */
@Composable
fun BmiSpectrumBar(
    bmi: Double,
    modifier: Modifier = Modifier
) {
    val clampedFraction = ((bmi - 15.0) / 25.0).toFloat().coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                SkyAzure,
                                SunGold,
                                FlameOrange,
                                CoralFlame,
                                CoralFlameDeep
                            )
                        )
                    )
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val indicatorX = size.width * clampedFraction
                drawCircle(
                    color = Color.White,
                    radius = 10.dp.toPx(),
                    center = Offset(indicatorX, size.height / 2f)
                )
                drawCircle(
                    color = EspressoInk,
                    radius = 6.dp.toPx(),
                    center = Offset(indicatorX, size.height / 2f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Zayıf", style = MaterialTheme.typography.labelSmall, color = SkyAzure)
            Text("Normal", style = MaterialTheme.typography.labelSmall, color = SunGoldDeep)
            Text("Fazla", style = MaterialTheme.typography.labelSmall, color = FlameOrange)
            Text("Obez", style = MaterialTheme.typography.labelSmall, color = CoralFlame)
        }
    }
}
