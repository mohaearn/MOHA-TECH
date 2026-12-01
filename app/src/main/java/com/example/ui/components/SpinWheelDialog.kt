package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.model.formatUsd
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricGold
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldDeep
import com.example.ui.theme.NavyBackground
import com.example.ui.theme.NavySurface
import com.example.ui.theme.NavySurfaceElevated
import com.example.ui.theme.SoftSlate
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class WheelSegment(
    val cents: Long,
    val label: String,
    val color: Color,
    val textColor: Color
)

private val wheelSegments = listOf(
    WheelSegment(2L, "$0.02", NavySurfaceElevated, CrispWhite),
    WheelSegment(5L, "$0.05", EmeraldGreen, NavyBackground),
    WheelSegment(1L, "$0.01", NavySurface, SoftSlate),
    WheelSegment(10L, "$0.10", ElectricGold, NavyBackground),
    WheelSegment(3L, "$0.03", NavySurfaceElevated, CrispWhite),
    WheelSegment(15L, "$0.15", GoldDeep, NavyBackground)
)

@Composable
fun SpinWheelDialog(
    spinsRemaining: Long,
    onDismiss: () -> Unit,
    onSpinComplete: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var wonCents by remember { mutableStateOf<Long?>(null) }

    Dialog(onDismissRequest = { if (!spinning) onDismiss() }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = NavySurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Spin & Win USD",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ElectricGold,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    IconButton(
                        onClick = { if (!spinning) onDismiss() },
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close spin wheel",
                            tint = SoftSlate
                        )
                    }
                }

                Text(
                    text = "Spins remaining today: $spinsRemaining",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftSlate
                )

                Spacer(modifier = Modifier.height(12.dp))

                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = "Wheel pointer",
                    tint = ElectricGold,
                    modifier = Modifier.size(36.dp)
                )

                Box(
                    modifier = Modifier.size(230.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(224.dp)) {
                        val sweep = 360f / wheelSegments.size
                        val radius = size.minDimension / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        rotate(degrees = rotation.value, pivot = center) {
                            wheelSegments.forEachIndexed { index, seg ->
                                val startAngle = -90f + index * sweep - (sweep / 2f)
                                drawArc(
                                    color = seg.color,
                                    startAngle = startAngle,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    size = Size(size.width, size.height)
                                )

                                val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                                val textR = radius * 0.65f
                                val tx = center.x + (textR * cos(midRad)).toFloat()
                                val ty = center.y + (textR * sin(midRad)).toFloat()
                                drawContext.canvas.nativeCanvas.apply {
                                    val paint = android.graphics.Paint().apply {
                                        color = android.graphics.Color.WHITE
                                        if (seg.textColor == NavyBackground) {
                                            color = android.graphics.Color.rgb(10, 15, 46)
                                        }
                                        textSize = 34f
                                        isFakeBoldText = true
                                        textAlign = android.graphics.Paint.Align.CENTER
                                    }
                                    drawText(seg.label, tx, ty + 12f, paint)
                                }
                            }
                        }

                        drawCircle(
                            color = ElectricGold,
                            radius = radius,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(NavyBackground)
                            .border(2.dp, ElectricGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$",
                            style = MaterialTheme.typography.titleLarge,
                            color = ElectricGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (wonCents != null) {
                    Text(
                        text = "You won ${formatUsd(wonCents!!)} USD!",
                        style = MaterialTheme.typography.titleLarge,
                        color = EmeraldGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = {
                        if (spinning || spinsRemaining <= 0L) return@Button
                        spinning = true
                        wonCents = null
                        val chosenIndex = Random.nextInt(wheelSegments.size)
                        val sweep = 360f / wheelSegments.size
                        // Top pointer is at -90 deg; segment i center is at -90 + i*sweep
                        val targetAngleMod = (360f - (chosenIndex * sweep)) % 360f
                        val extraSpins = 360f * 5f
                        val base = rotation.value - (rotation.value % 360f)
                        val target = base + extraSpins + targetAngleMod
                        scope.launch {
                            rotation.animateTo(
                                targetValue = target,
                                animationSpec = tween(
                                    durationMillis = 2800,
                                    easing = CubicBezierEasing(0.15f, 0.85f, 0.25f, 1f)
                                )
                            )
                            val prize = wheelSegments[chosenIndex].cents
                            wonCents = prize
                            spinning = false
                            onSpinComplete(prize)
                        }
                    },
                    enabled = !spinning && spinsRemaining > 0L,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricGold,
                        contentColor = NavyBackground
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("spin_now_button")
                ) {
                    Text(
                        text = if (spinning) "Spinning..." else "Spin Now",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
