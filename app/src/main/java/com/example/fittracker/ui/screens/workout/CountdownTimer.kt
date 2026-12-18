package com.example.fittracker.ui.screens.workout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.res.stringResource
import com.example.fittracker.R

private enum class TimerPhase { IDLE, RUNNING, DONE }

/**
 * Анимированный обратный отсчёт перед подходом.
 * Кольцо плавно убывает и меняет цвет, цифры «выпрыгивают» при каждой смене,
 * а по окончании отсчёта надпись «Старт!» пульсирует.
 */
@Composable
fun CountdownTimer(
    totalSeconds: Int,
    modifier: Modifier = Modifier,
    onFinished: () -> Unit = {}
) {
    var phase by remember { mutableStateOf(TimerPhase.IDLE) }
    var secondsLeft by remember(totalSeconds) { mutableIntStateOf(totalSeconds) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(phase, totalSeconds) {
        when (phase) {
            TimerPhase.IDLE -> {
                secondsLeft = totalSeconds
                progress.snapTo(1f)
            }
            TimerPhase.RUNNING -> {
                secondsLeft = totalSeconds
                progress.snapTo(1f)
                coroutineScope {
                    launch { progress.animateTo(0f, tween(totalSeconds * 1000, easing = LinearEasing)) }
                    while (secondsLeft > 0) {
                        delay(1000)
                        secondsLeft--
                    }
                }
                phase = TimerPhase.DONE
                onFinished()
            }
            TimerPhase.DONE -> Unit
        }
    }

    val startColor = MaterialTheme.colorScheme.primary
    val endColor = MaterialTheme.colorScheme.error
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val ringColor = if (phase == TimerPhase.DONE) startColor else lerp(endColor, startColor, progress.value)

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "pulseScale"
    )

    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
            Canvas(Modifier.size(160.dp)) {
                val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
                val inset = stroke.width / 2
                val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
                drawArc(trackColor, 0f, 360f, false, Offset(inset, inset), arcSize, style = stroke)
                val sweep = if (phase == TimerPhase.DONE) 360f else 360f * progress.value
                drawArc(ringColor, -90f, sweep, false, Offset(inset, inset), arcSize, style = stroke)
            }
            when (phase) {
                TimerPhase.DONE -> Text(
                    stringResource(R.string.timer_go),
                    style = MaterialTheme.typography.headlineMedium,
                    color = startColor,
                    modifier = Modifier.scale(pulse)
                )
                else -> AnimatedContent(
                    targetState = secondsLeft,
                    transitionSpec = {
                        (scaleIn(spring(Spring.DampingRatioMediumBouncy), initialScale = 1.8f) + fadeIn()) togetherWith
                            (scaleOut(targetScale = 0.5f) + fadeOut())
                    },
                    label = "digits"
                ) { value ->
                    Text(value.toString(), style = MaterialTheme.typography.displayLarge)
                }
            }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = phase != TimerPhase.RUNNING,
                onClick = {
                    if (totalSeconds == 0) {
                        phase = TimerPhase.DONE
                        onFinished()
                    } else {
                        phase = TimerPhase.RUNNING
                    }
                }
            ) { Text(if (phase == TimerPhase.DONE) stringResource(R.string.timer_next_set) else stringResource(R.string.timer_start)) }
            OutlinedButton(
                enabled = phase != TimerPhase.IDLE,
                onClick = { phase = TimerPhase.IDLE }
            ) { Text(stringResource(R.string.timer_reset)) }
        }
    }
}
