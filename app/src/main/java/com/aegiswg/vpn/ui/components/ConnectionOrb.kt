package com.aegiswg.vpn.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aegiswg.vpn.data.TunnelStatus
import com.aegiswg.vpn.ui.theme.AegisColors

@Composable
fun ConnectionOrb(
    status: TunnelStatus,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent by animateColorAsState(
        targetValue = when (status) {
            TunnelStatus.CONNECTED -> AegisColors.Emerald
            TunnelStatus.CONNECTING, TunnelStatus.DISCONNECTING -> AegisColors.Amber
            TunnelStatus.ERROR -> AegisColors.Coral
            TunnelStatus.DISCONNECTED -> AegisColors.Disconnected
        },
        animationSpec = tween(400),
        label = "orbAccent"
    )

    val transition = rememberInfiniteTransition(label = "orbPulse")
    val pulseProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (status == TunnelStatus.CONNECTING) 1200 else 2400,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )

    val showPulse = status == TunnelStatus.CONNECTED || status == TunnelStatus.CONNECTING

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(220.dp)
    ) {
        Canvas(modifier = Modifier.size(220.dp)) {
            val center = this.center
            val baseRadius = size.minDimension * 0.34f

            if (showPulse) {
                val r1 = baseRadius + (size.minDimension * 0.16f) * pulseProgress
                val a1 = (1f - pulseProgress) * 0.35f
                drawCircle(
                    color = accent.copy(alpha = a1),
                    radius = r1,
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )

                val p2 = (pulseProgress + 0.5f) % 1f
                val r2 = baseRadius + (size.minDimension * 0.16f) * p2
                val a2 = (1f - p2) * 0.25f
                drawCircle(
                    color = accent.copy(alpha = a2),
                    radius = r2,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Ambient radial glow behind the orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = if (status == TunnelStatus.CONNECTED) 0.28f else 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.50f
                ),
                radius = size.minDimension * 0.50f,
                center = center
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(144.dp)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AegisColors.SurfaceElevated,
                            AegisColors.Surface
                        )
                    )
                )
                .border(
                    width = 2.5.dp,
                    color = accent.copy(alpha = if (status == TunnelStatus.DISCONNECTED) 0.55f else 0.95f),
                    shape = CircleShape
                )
                .clickable(
                    enabled = enabled,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (status == TunnelStatus.CONNECTED) {
                        Icons.Rounded.Shield
                    } else {
                        Icons.Rounded.PowerSettingsNew
                    },
                    contentDescription = "Переключить VPN",
                    tint = if (status == TunnelStatus.DISCONNECTED) AegisColors.TextPrimary else accent,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = when (status) {
                        TunnelStatus.CONNECTED -> "АКТИВЕН"
                        TunnelStatus.CONNECTING -> "ЗАПУСК..."
                        TunnelStatus.DISCONNECTING -> "СТОП..."
                        TunnelStatus.ERROR -> "ОШИБКА"
                        TunnelStatus.DISCONNECTED -> "ПОДКЛЮЧИТЬ"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (status == TunnelStatus.DISCONNECTED) AegisColors.TextSecondary else accent
                )
            }
        }
    }
}
