package com.gramakalyana.sports.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gramakalyana.sports.R
import com.gramakalyana.sports.ui.theme.GramaKalyanaSportsTheme

private val SplashOrangeBright = Color(0xFFFF981A)
private val SplashOrangePrimary = Color(0xFFF57C00)
private val SplashOrangeDeep = Color(0xFFE65100)
private val SplashGoldHighlight = Color(0xFFFFDFAA)
private val SplashButtonText = Color(0xFF140B02)
private val SplashSubtitleWhite = Color(0xFFE8E2DC)
private val SplashInactiveDot = Color(0xFF7B573C)

@Composable
fun SplashScreen(onNext: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    var visible by remember { mutableStateOf(isPreview) }

    LaunchedEffect(Unit) {
        if (!isPreview) {
            visible = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Full-bleed stadium & athlete silhouette background
        Image(
            painter = painterResource(id = R.drawable.splash_stadium_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle vertical vignette to ensure crisp text and button contrast on all aspect ratios
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.35f),
                        0.32f to Color.Black.copy(alpha = 0.12f),
                        0.50f to Color.Transparent,
                        0.82f to Color.Black.copy(alpha = 0.18f),
                        1.0f to Color.Black.copy(alpha = 0.55f)
                    )
                )
        )

        // Foreground layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.24f))

            // Winged glowing trophy emblem
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(800, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.84f, animationSpec = tween(850, easing = FastOutSlowInEasing))
            ) {
                WingedTrophyEmblem()
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Brand typography stack
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(900, delayMillis = 150)) +
                    slideInVertically(
                        initialOffsetY = { it / 3 },
                        animationSpec = tween(850, delayMillis = 150, easing = FastOutSlowInEasing)
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "GRAMA KALYANA",
                        color = Color.White,
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.75f),
                                offset = Offset(0f, 4f),
                                blurRadius = 14f
                            )
                        )
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // "— SPORTS —" row with fading horizontal accent lines
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth(0.78f)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            SplashOrangePrimary.copy(alpha = 0.9f)
                                        )
                                    )
                                )
                        )
                        Text(
                            text = "SPORTS",
                            color = SplashOrangeBright,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 6.sp,
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp),
                            style = TextStyle(
                                shadow = Shadow(
                                    color = SplashOrangeDeep.copy(alpha = 0.7f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 10f
                                )
                            )
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(1.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            SplashOrangePrimary.copy(alpha = 0.9f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "CONNECTING VILLAGES THROUGH SPORTS",
                        color = SplashSubtitleWhite,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.6.sp,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Open breathing room for stadium lights & athlete silhouettes
            Spacer(modifier = Modifier.weight(0.76f))

            // Bottom CTA button and indicator dots
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(850, delayMillis = 320)) +
                    slideInVertically(
                        initialOffsetY = { it / 2 },
                        animationSpec = tween(800, delayMillis = 320, easing = FastOutSlowInEasing)
                    )
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .padding(bottom = 18.dp)
                ) {
                    Button(
                        onClick = onNext,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(12.dp),
                                ambientColor = SplashOrangePrimary,
                                spotColor = SplashOrangeBright
                            ),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = SplashButtonText
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            SplashOrangeBright,
                                            SplashOrangePrimary
                                        )
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "GET STARTED",
                                color = SplashButtonText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.8.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Subtle bottom pager indicator dots matching reference
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SplashInactiveDot.copy(alpha = 0.55f))
                        )
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = CircleShape,
                                    ambientColor = SplashOrangeBright,
                                    spotColor = SplashOrangeBright
                                )
                                .clip(CircleShape)
                                .background(SplashOrangeBright)
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SplashInactiveDot.copy(alpha = 0.55f))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WingedTrophyEmblem() {
    Box(
        modifier = Modifier
            .width(292.dp)
            .height(148.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val ringRadius = 56.dp.toPx()

            // Ambient outer radial glow around the ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SplashOrangeBright.copy(alpha = 0.42f),
                        SplashOrangePrimary.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = ringRadius * 1.6f
                ),
                radius = ringRadius * 1.6f,
                center = center
            )

            // Stylized left & right tapered wing bars
            drawWingBars(center = center, ringRadius = ringRadius, direction = -1f)
            drawWingBars(center = center, ringRadius = ringRadius, direction = 1f)

            // Dark translucent inner disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF2B1404).copy(alpha = 0.72f),
                        Color(0xFF0A0502).copy(alpha = 0.88f)
                    ),
                    center = Offset(center.x, center.y + ringRadius * 0.18f),
                    radius = ringRadius
                ),
                radius = ringRadius,
                center = center
            )

            // Soft outer rim glow stroke
            drawCircle(
                color = SplashOrangeBright.copy(alpha = 0.35f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 7.dp.toPx())
            )

            // Main glowing orange ring stroke
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        SplashGoldHighlight,
                        SplashOrangeBright,
                        SplashOrangePrimary,
                        SplashGoldHighlight
                    ),
                    start = Offset(center.x - ringRadius, center.y - ringRadius),
                    end = Offset(center.x + ringRadius, center.y + ringRadius)
                ),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )

            // Thin crisp inner highlight
            drawCircle(
                color = SplashGoldHighlight.copy(alpha = 0.7f),
                radius = ringRadius - 1.dp.toPx(),
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
        }

        // Soft warm backlight behind trophy icon
        Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = SplashOrangeBright.copy(alpha = 0.38f),
            modifier = Modifier.size(70.dp)
        )

        // Crisp white trophy silhouette
        Icon(
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = "Grama Kalyana Sports Trophy",
            tint = Color.White,
            modifier = Modifier.size(64.dp)
        )
    }
}

private fun DrawScope.drawWingBars(
    center: Offset,
    ringRadius: Float,
    direction: Float
) {
    val gapFromRing = 11.dp.toPx()
    val startBase = ringRadius + gapFromRing

    data class WingBar(
        val topY: Float,
        val bottomY: Float,
        val innerXOffset: Float,
        val outerTopX: Float,
        val outerBottomX: Float
    )

    val bars = listOf(
        // Top longest wing bar
        WingBar(
            topY = -17.dp.toPx(),
            bottomY = -5.dp.toPx(),
            innerXOffset = -2.dp.toPx(),
            outerTopX = 76.dp.toPx(),
            outerBottomX = 65.dp.toPx()
        ),
        // Middle wing bar
        WingBar(
            topY = -1.dp.toPx(),
            bottomY = 9.5.dp.toPx(),
            innerXOffset = 0.dp.toPx(),
            outerTopX = 61.dp.toPx(),
            outerBottomX = 51.dp.toPx()
        ),
        // Bottom shortest wing bar
        WingBar(
            topY = 13.5.dp.toPx(),
            bottomY = 23.dp.toPx(),
            innerXOffset = -2.dp.toPx(),
            outerTopX = 47.dp.toPx(),
            outerBottomX = 38.dp.toPx()
        )
    )

    bars.forEach { bar ->
        val innerTopX = center.x + direction * (startBase + bar.innerXOffset)
        val innerBottomX = center.x + direction * (startBase + bar.innerXOffset - 2.dp.toPx())
        val outerTopX = center.x + direction * (startBase + bar.outerTopX)
        val outerBottomX = center.x + direction * (startBase + bar.outerBottomX)

        val path = Path().apply {
            moveTo(innerTopX, center.y + bar.topY)
            lineTo(outerTopX, center.y + bar.topY - 6.dp.toPx())
            lineTo(outerBottomX, center.y + bar.bottomY - 6.dp.toPx())
            lineTo(innerBottomX, center.y + bar.bottomY)
            close()
        }

        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = if (direction > 0f) {
                    listOf(SplashOrangeDeep, SplashOrangePrimary, SplashOrangeBright)
                } else {
                    listOf(SplashOrangeBright, SplashOrangePrimary, SplashOrangeDeep)
                },
                startX = if (direction > 0f) innerTopX else outerTopX,
                endX = if (direction > 0f) outerTopX else innerTopX
            )
        )
    }
}

@Preview(
    name = "Splash Screen",
    showBackground = true,
    device = "spec:width=412dp,height=915dp,dpi=420"
)
@Composable
fun SplashScreenPreview() {
    GramaKalyanaSportsTheme {
        SplashScreen(onNext = {})
    }
}
