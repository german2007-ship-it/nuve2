package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun RenderMediaContent(
    uri: String,
    modifier: Modifier = Modifier,
    isPlaybackActive: Boolean = false
) {
    Box(
        modifier = modifier
            .background(Color.Black)
            .fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        when (uri) {
            "image1" -> RenderSunsetRoute()
            "image2" -> RenderCardioStats()
            "video1" -> RenderRunVideo(isPlaying = isPlaybackActive)
            "video2" -> RenderGpsMapVideo(isPlaying = isPlaybackActive)
            else -> {
                // Generics
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFF232526), Color(0xFF414345))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "WearOS JPG",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Archivo en la nube",
                            color = Color.LightGray,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RenderSunsetRoute() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Background Warm Sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF512F), Color(0xFFDD2476), Color(0xFF2B1055))
            )
        )

        // Draw Sun
        drawCircle(
            color = Color(0xFFFFE066),
            radius = width * 0.18f,
            center = Offset(width * 0.5f, height * 0.45f)
        )

        // Draw mountain peaks in background
        val mountainPath = Path().apply {
            moveTo(0f, height)
            lineTo(width * 0.25f, height * 0.6f)
            lineTo(width * 0.5f, height * 0.75f)
            lineTo(width * 0.8f, height * 0.5f)
            lineTo(width, height)
            close()
        }
        drawPath(
            path = mountainPath,
            color = Color(0xFF1E0E3D)
        )

        // Draw runner path overlay
        val routePath = Path().apply {
            moveTo(0f, height * 0.95f)
            quadraticTo(width * 0.3f, height * 0.82f, width * 0.6f, height * 0.92f)
            quadraticTo(width * 0.8f, height * 0.98f, width, height * 0.85f)
        }
        drawPath(
            path = routePath,
            color = Color(0xFF00FFCC),
            style = Stroke(width = 4f)
        )
    }
}

@Composable
fun RenderCardioStats() {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Dark tech gradient
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0D1B2A), Color(0xFF010811)),
                center = Offset(width * 0.5f, height * 0.5f),
                radius = width * 0.8f
            )
        )

        // Grid lines
        for (i in 1..8) {
            val h = height * (i / 9f)
            drawLine(
                color = Color(0x1F00E5FF),
                start = Offset(0f, h),
                end = Offset(width, h),
                strokeWidth = 1f
            )
            val w = width * (i / 9f)
            drawLine(
                color = Color(0x1F00E5FF),
                start = Offset(w, 0f),
                end = Offset(w, height),
                strokeWidth = 1f
            )
        }

        // Animated Pulse Heart Icon in center
        val heartCenter = Offset(width * 0.5f, height * 0.45f)
        val heartRadius = width * 0.15f * pulseScale

        // Draw EKG green line
        val ekgPath = Path().apply {
            moveTo(0f, height * 0.75f)
            lineTo(width * 0.25f, height * 0.75f)
            lineTo(width * 0.3f, height * 0.65f)
            lineTo(width * 0.35f, height * 0.88f)
            lineTo(width * 0.4f, height * 0.4f)
            lineTo(width * 0.45f, height * 0.82f)
            lineTo(width * 0.5f, height * 0.75f)
            lineTo(width * 0.7f, height * 0.75f)
            lineTo(width * 0.75f, height * 0.72f)
            lineTo(width * 0.8f, height * 0.78f)
            lineTo(width, height * 0.75f)
        }
        drawPath(
            path = ekgPath,
            color = Color(0xFF00FF66),
            style = Stroke(width = 5f)
        )

        // Pulse rate ring
        drawCircle(
            color = Color(0xFF00E5FF),
            radius = heartRadius,
            center = heartCenter,
            style = Stroke(width = 3f)
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Text(
                text = "142 BPM",
                color = Color(0xFF00FF66),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "Corte Cardio - E2EE Seguro",
                color = Color.Gray,
                fontSize = 10.sp
            )
        }
    }
}

@Composable
fun RenderRunVideo(isPlaying: Boolean) {
    val playProgress = remember { Animatable(0f) }
    
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            playProgress.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            playProgress.snapTo(0f)
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Deep blue starry sunset gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF0B112C), Color(0xFF1D1B48), Color(0xFF381B5E))
            )
        )

        // Draw track rails
        val leftRailX = width * 0.5f - (width * 0.4f) * playProgress.value
        val rightRailX = width * 0.5f + (width * 0.4f) * playProgress.value
        val yLocation = height * 0.3f + (height * 0.7f) * playProgress.value

        drawLine(
            color = Color(0xFF00E5FF),
            start = Offset(width * 0.5f, height * 0.3f),
            end = Offset(0f, height),
            strokeWidth = 3f
        )
        drawLine(
            color = Color(0xFF00E5FF),
            start = Offset(width * 0.5f, height * 0.3f),
            end = Offset(width, height),
            strokeWidth = 3f
        )

        // Running track markings moving down
        val stepProgress = (playProgress.value * 5) % 1.0f
        val stepY = height * 0.3f + (height * 0.7f) * stepProgress
        val length = 35f * stepProgress

        drawLine(
            color = Color.White,
            start = Offset(width * 0.5f, stepY),
            end = Offset(width * 0.5f, stepY + length),
            strokeWidth = 4f
        )

        // Runner avatar wireframe pulsing
        val avatarPulse = 1.0f + (0.05f * kotlin.math.sin(playProgress.value * 30f))
        val avatarCenter = Offset(width * 0.5f, height * 0.6f)
        drawCircle(
            color = Color(0xFFFF3366),
            radius = 16f * avatarPulse,
            center = avatarCenter
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.TopStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(Color.Red, shape = BoxShapeNone()) // Wait, simple circular indicator is nicer
            )
            Text(
                text = "STREAMING VIDEO",
                color = Color.Red,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Simple Helper for BoxShapeNone
private fun BoxShapeNone() = androidx.compose.foundation.shape.CircleShape

@Composable
fun RenderGpsMapVideo(isPlaying: Boolean) {
    val playProgress = remember { Animatable(0f) }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            playProgress.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(5000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                )
            )
        } else {
            playProgress.snapTo(0f)
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height

        // Forest Navy tech green gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF071B11), Color(0xFF030D08))
            )
        )

        // Radar/Sonar expanding circles
        val sonarRadius = (width * 0.9f) * ((playProgress.value * 2f) % 1.0f)
        val sonarAlpha = 1f - ((playProgress.value * 2f) % 1.0f)
        drawCircle(
            color = Color(0x4D00FF66).copy(alpha = sonarAlpha * 0.3f),
            radius = sonarRadius,
            center = Offset(width * 0.5f, height * 0.5f),
            style = Stroke(width = 3f)
        )

        // GPS Path line
        val gpsPath = Path().apply {
            moveTo(width * 0.15f, height * 0.4f)
            quadraticTo(width * 0.4f, height * 0.15f, width * 0.55f, height * 0.45f)
            quadraticTo(width * 0.7f, height * 0.75f, width * 0.85f, height * 0.55f)
        }
        drawPath(
            path = gpsPath,
            color = Color(0x66FFFFFF),
            style = Stroke(width = 4f)
        )

        // Completed part of GPS Route based on playProgress
        val drawProgress = playProgress.value
        val trackerX = width * 0.15f + (width * 0.7f) * drawProgress
        val trackerY = height * 0.4f + (height * 0.15f) * kotlin.math.sin(drawProgress * Math.PI.toFloat() * 2f)

        // Dynamic position highlight
        drawCircle(
            color = Color(0xFFFF9900),
            radius = 12f,
            center = Offset(trackerX, trackerY)
        )
        // Halo
        drawCircle(
            color = Color(0x4DFF9900),
            radius = 24f,
            center = Offset(trackerX, trackerY)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.TopEnd
    ) {
        Text(
            text = "GPS RECORRIDO LIVE",
            color = Color(0xFF00FF66),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
