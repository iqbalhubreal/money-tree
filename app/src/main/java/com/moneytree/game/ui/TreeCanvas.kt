package com.moneytree.game.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.scale
import com.moneytree.game.engine.DefaultSpecies
import com.moneytree.game.engine.SpeciesDef
import kotlin.math.cos
import kotlin.math.sin

val StageNames = listOf("Seed", "Sprout", "Sapling", "Young tree", "Money Tree")

private val trunkFractions = listOf(0.0f, 0.08f, 0.18f, 0.30f, 0.40f)
private val canopyFractions = listOf(0.0f, 0.05f, 0.12f, 0.20f, 0.27f)

fun hexColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: IllegalArgumentException) {
    Color(0xFF4C9A5B)
}

/** Draws the sky, pot and a tree that visibly grows through 5 stages. [bounce] is 0..1 for the tap squash. */
@Composable
fun TreeCanvas(
    stage: Int,
    bounce: Float,
    modifier: Modifier = Modifier,
    species: SpeciesDef = DefaultSpecies,
    /** Festival fruit colour (hex) while a festival is on, else null. */
    festivalFruit: String? = null,
) {
    val transition = rememberInfiniteTransition(label = "sway")
    val sway by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "swayValue",
    )
    val st = stage.coerceIn(0, 4)

    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        drawRect(Brush.verticalGradient(listOf(Color(0xFFBFE3F5), Color(0xFFFFF4E0))))
        drawCircle(Color(0xFFFFE08A), radius = w * 0.09f, center = Offset(w * 0.82f, h * 0.14f))
        drawRect(Color(0xFFCFE8B5), topLeft = Offset(0f, h * 0.9f), size = Size(w, h * 0.1f))

        val potTop = h * 0.82f
        val potH = h * 0.12f
        val potW = w * 0.34f

        scale(1f + bounce * 0.05f, pivot = Offset(cx, potTop)) {
            // tree
            val trunkH = h * trunkFractions[st] * species.size.toFloat()
            val trunkW = w * 0.03f * (1f + st * 0.4f) * species.size.toFloat()
            if (st == 0) {
                drawCircle(Color(0xFF8B5E3C), radius = w * 0.02f, center = Offset(cx, potTop - h * 0.01f))
            } else {
                drawRoundRect(
                    hexColor(species.trunkColor),
                    topLeft = Offset(cx - trunkW / 2f, potTop - trunkH),
                    size = Size(trunkW, trunkH + 4f),
                    cornerRadius = CornerRadius(trunkW / 3f),
                )
                val r = w * canopyFractions[st] * species.size.toFloat()
                val center = Offset(cx + sway * w * 0.006f * st, potTop - trunkH - r * 0.4f)
                val dark = hexColor(species.leafDark)
                val light = hexColor(species.leafLight)
                val wide = species.canopyWidth.toFloat()
                drawCircle(dark, r, center)
                drawCircle(light, r * 0.75f, center + Offset(-r * 0.7f * wide, r * 0.25f))
                drawCircle(light, r * 0.75f, center + Offset(r * 0.7f * wide, r * 0.25f))
                drawCircle(light, r * 0.6f, center + Offset(0f, -r * 0.55f))
                val showFruit = st == 4 || (festivalFruit != null && st >= 2)
                if (showFruit) {
                    for (i in 0 until 6) {
                        val a = i * 1.0472f + 0.4f
                        val p = center + Offset(cos(a) * r * 0.9f * wide, sin(a) * r * 0.8f)
                        drawCircle(Color(0xFFB8860B), w * 0.022f, p)
                        drawCircle(hexColor(festivalFruit ?: species.fruitColor), w * 0.017f, p)
                    }
                }
            }

            // pot
            val pot = Path().apply {
                moveTo(cx - potW / 2f, potTop)
                lineTo(cx + potW / 2f, potTop)
                lineTo(cx + potW * 0.4f, potTop + potH)
                lineTo(cx - potW * 0.4f, potTop + potH)
                close()
            }
            drawPath(pot, Color(0xFFC9704A))
            drawRoundRect(
                Color(0xFFD98560),
                topLeft = Offset(cx - potW * 0.55f, potTop - potH * 0.18f),
                size = Size(potW * 1.1f, potH * 0.28f),
                cornerRadius = CornerRadius(potH * 0.1f),
            )
        }
    }
}
