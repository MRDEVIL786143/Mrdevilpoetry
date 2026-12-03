package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Text-only typographic "MR" monogram rendered purely on Compose Canvas (no bitmap images).
 * Features high-contrast serif M and R slightly interlocked in a soft gold gradient,
 * framed inside a dark squircle badge with a thin gold border and a small crimson accent.
 */
@Composable
fun MrMonogramLogo(
    modifier: Modifier = Modifier,
    size: Dp = 88.dp,
    glowAlpha: Float = 0f,
    showBadgeBackground: Boolean = true
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h) / 108f

        if (glowAlpha > 0f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD4AF37).copy(alpha = 0.28f * glowAlpha),
                        Color(0xFFB81D3A).copy(alpha = 0.12f * glowAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w / 2f, h / 2f),
                    radius = w * 0.68f
                ),
                radius = w * 0.68f,
                center = Offset(w / 2f, h / 2f)
            )
        }

        if (showBadgeBackground) {
            val inset = 6f * s
            val badgeSize = 96f * s
            val corner = 24f * s

            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF0A0A0E), Color(0xFF17161C)),
                    start = Offset(inset, inset),
                    end = Offset(inset + badgeSize, inset + badgeSize)
                ),
                topLeft = Offset(inset, inset),
                size = Size(badgeSize, badgeSize),
                cornerRadius = CornerRadius(corner, corner)
            )

            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF3DE9A).copy(alpha = 0.72f),
                        Color(0xFFD4AF37).copy(alpha = 0.45f),
                        Color(0xFF997722).copy(alpha = 0.68f)
                    )
                ),
                topLeft = Offset(inset, inset),
                size = Size(badgeSize, badgeSize),
                cornerRadius = CornerRadius(corner, corner),
                style = Stroke(width = (1.15f * s).coerceAtLeast(1f))
            )
        }

        val goldBrush = Brush.linearGradient(
            colors = listOf(
                Color(0xFFF7E4A6),
                Color(0xFFD4AF37),
                Color(0xFFA07621)
            ),
            start = Offset(24f * s, 32f * s),
            end = Offset(84f * s, 74f * s)
        )

        scale(scaleX = s, scaleY = s, pivot = Offset.Zero) {
            // High-contrast serif Letter M
            val mPath = Path().apply {
                // Left stem
                moveTo(28f, 35f); lineTo(32f, 35f); lineTo(32f, 65f); lineTo(28f, 65f); close()
                // Top-left serif
                moveTo(25.5f, 35f); lineTo(33.5f, 35f); lineTo(33.5f, 36.6f); lineTo(25.5f, 36.6f); close()
                // Bottom-left serif
                moveTo(25.5f, 63.4f); lineTo(34.5f, 63.4f); lineTo(34.5f, 65f); lineTo(25.5f, 65f); close()
                // Left diagonal (thick)
                moveTo(29.5f, 35f); lineTo(33.2f, 35f); lineTo(42.5f, 61.5f); lineTo(39.5f, 61.5f); close()
                // Right diagonal (hairline)
                moveTo(40.5f, 61.5f); lineTo(49.5f, 35f); lineTo(51.5f, 35f); lineTo(42.5f, 61.5f); close()
                // Right stem
                moveTo(49.5f, 35f); lineTo(53.2f, 35f); lineTo(53.2f, 65f); lineTo(49.5f, 65f); close()
                // Top-right serif
                moveTo(48f, 35f); lineTo(55f, 35f); lineTo(55f, 36.6f); lineTo(48f, 36.6f); close()
                // Bottom-right serif
                moveTo(48f, 63.4f); lineTo(54.5f, 63.4f); lineTo(54.5f, 65f); lineTo(48f, 65f); close()
            }
            drawPath(path = mPath, brush = goldBrush)

            // High-contrast serif Letter R (interlocked slightly lower/right)
            val rPath = Path().apply {
                // Spine
                moveTo(55f, 38f); lineTo(59f, 38f); lineTo(59f, 68f); lineTo(55f, 68f); close()
                // Top-left serif crossing cleanly
                moveTo(52.2f, 38f); lineTo(66f, 38f); lineTo(66f, 39.6f); lineTo(52.2f, 39.6f); close()
                // Bottom-left serif
                moveTo(52.5f, 66.4f); lineTo(61.5f, 66.4f); lineTo(61.5f, 68f); lineTo(52.5f, 68f); close()
                // Bowl
                moveTo(59f, 38f)
                lineTo(66.5f, 38f)
                cubicTo(74.5f, 38f, 78.5f, 41.2f, 78.5f, 45.8f)
                cubicTo(78.5f, 50.5f, 74.2f, 53.5f, 66.2f, 53.5f)
                lineTo(59f, 53.5f)
                lineTo(59f, 51.8f)
                lineTo(65.5f, 51.8f)
                cubicTo(71.2f, 51.8f, 74.2f, 49.4f, 74.2f, 45.8f)
                cubicTo(74.2f, 42.2f, 71.2f, 39.6f, 65.5f, 39.6f)
                lineTo(59f, 39.6f)
                close()
                // Leg
                moveTo(63.5f, 52.8f)
                lineTo(67.8f, 52.8f)
                lineTo(78.2f, 66.4f)
                lineTo(81.2f, 66.4f)
                lineTo(81.2f, 68f)
                lineTo(74.5f, 68f)
                close()
            }
            drawPath(path = rPath, brush = goldBrush)

            // Crimson underline + accent dot
            drawRect(
                color = Color(0xFFC41E3A),
                topLeft = Offset(27f, 73.2f),
                size = Size(46f, 1.6f)
            )
            drawCircle(
                color = Color(0xFFC41E3A),
                radius = 1.4f,
                center = Offset(77.5f, 74f)
            )
        }
    }
}
