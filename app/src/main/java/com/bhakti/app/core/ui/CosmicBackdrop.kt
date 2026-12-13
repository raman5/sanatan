package com.bhakti.app.core.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.bhakti.app.ui.theme.CosmicDeep
import com.bhakti.app.ui.theme.CosmicIndigo
import com.bhakti.app.ui.theme.CosmicPurple
import com.bhakti.app.ui.theme.Starlight
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * The splash screen's night sky - purple-to-midnight gradient with softly
 * twinkling stars - as a reusable background for onboarding screens.
 */
@Composable
fun CosmicBackdrop(
    modifier: Modifier = Modifier,
    starCount: Int = 70,
    content: @Composable BoxScope.() -> Unit
) {
    val stars = remember(starCount) {
        val random = Random(7)
        List(starCount) {
            BackdropStar(
                x = random.nextFloat(),
                y = random.nextFloat(),
                radius = random.nextFloat() * 1.5f + 0.5f,
                baseAlpha = random.nextFloat() * 0.35f + 0.2f,
                speed = random.nextInt(1, 4),
                phase = random.nextFloat()
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "backdropStars")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 5000, easing = LinearEasing)),
        label = "backdropStarPhase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CosmicPurple, CosmicIndigo, CosmicDeep)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            stars.forEach { star ->
                val twinkle = 0.55f + 0.45f * sin(2f * PI.toFloat() * (star.speed * t + star.phase))
                drawCircle(
                    color = Starlight.copy(alpha = (star.baseAlpha * twinkle).coerceIn(0f, 1f)),
                    radius = star.radius.dp.toPx(),
                    center = Offset(star.x * size.width, star.y * size.height)
                )
            }
        }
        content()
    }
}

private data class BackdropStar(
    val x: Float,
    val y: Float,
    val radius: Float,
    val baseAlpha: Float,
    val speed: Int,
    val phase: Float
)
