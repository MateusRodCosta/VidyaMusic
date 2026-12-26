package com.mateusrodcosta.apps.vidyamusic.features.playlist.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp

@Composable
internal fun PlayerProgressTrack(
    activeFraction: () -> Float,
    bufferedFraction: () -> Float,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
    val bufferedColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
    val activeColor = MaterialTheme.colorScheme.primary

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .drawWithCache {
                val cornerRadius = CornerRadius(size.height / 2f)
                val trackPath = Path().apply {
                    addRoundRect(RoundRect(size.toRect(), cornerRadius))
                }

                onDrawBehind {
                    drawPath(path = trackPath, color = trackColor)

                    clipPath(trackPath) {
                        val bufferedWidth = size.width * bufferedFraction().coerceIn(0f, 1f)
                        if (bufferedWidth > 0f) {
                            drawRoundRect(
                                color = bufferedColor,
                                size = Size(bufferedWidth, size.height),
                                cornerRadius = cornerRadius,
                            )
                        }

                        val activeWidth = size.width * activeFraction().coerceIn(0f, 1f)
                        if (activeWidth > 0f) {
                            drawRoundRect(
                                color = activeColor,
                                size = Size(activeWidth, size.height),
                                cornerRadius = cornerRadius,
                            )
                        }
                    }
                }
            },
    )
}
