package com.example.game3d

import android.opengl.GLSurfaceView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.FloatingBurst
import com.example.model.GameEconomy
import com.example.ui.theme.CyanFuel
import com.example.ui.theme.DeepSpaceBg
import kotlinx.coroutines.isActive
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun Planet3DViewport(
    planetIndex: Int,
    backpackFraction: Float,
    rocketFraction: Float,
    rocketLevel: Int,
    shovelLevel: Int,
    autoDroneLevel: Int,
    digPulse: Long,
    isLaunching: Boolean,
    launchAltitudeScale: Float,
    targetAltitudeKm: Long,
    bursts: List<FloatingBurst>,
    onProximityChanged: (nearCrystalId: Int?, nearRocketPad: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { Planet3DRenderer() }
    var glSurfaceView by remember { mutableStateOf<GLSurfaceView?>(null) }

    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var playerX by remember { mutableFloatStateOf(0.8f) }
    var playerZ by remember { mutableFloatStateOf(1.6f) }
    var playerYaw by remember { mutableFloatStateOf(0f) }
    var digAnimTimer by remember { mutableFloatStateOf(0f) }
    var launchProgress by remember { mutableFloatStateOf(0f) }

    var lastNearCrystal by remember { mutableStateOf<Int?>(null) }
    var lastNearPad by remember { mutableStateOf(false) }

    LaunchedEffect(planetIndex) {
        playerX = 0.8f
        playerZ = 1.6f
        playerYaw = 0f
    }

    LaunchedEffect(digPulse) {
        if (digPulse > 0L) {
            digAnimTimer = 1.0f
        }
    }

    LaunchedEffect(
        planetIndex, backpackFraction, rocketFraction,
        rocketLevel, shovelLevel, autoDroneLevel, isLaunching, launchAltitudeScale
    ) {
        var prevMs = withFrameMillis { it }
        while (isActive) {
            val nowMs = withFrameMillis { it }
            val dt = ((nowMs - prevMs).coerceIn(1L, 50L)) / 1000f
            prevMs = nowMs

            val mag = hypot(joyX, joyY)
            val walking = mag > 0.08f && !isLaunching
            if (walking) {
                val speed = 4.8f
                val nx = (playerX + joyX * speed * dt).coerceIn(-10.5f, 10.5f)
                val nz = (playerZ + joyY * speed * dt).coerceIn(-10.5f, 10.5f)
                playerX = nx
                playerZ = nz
                playerYaw = Math.toDegrees(atan2(joyX.toDouble(), joyY.toDouble())).toFloat()
            }

            if (digAnimTimer > 0f) {
                digAnimTimer = (digAnimTimer - dt * 3.8f).coerceAtLeast(0f)
            }

            val launchDurationSec = (1.3f + launchAltitudeScale * 0.38f).coerceIn(1.4f, 2.7f)
            launchProgress = if (isLaunching) {
                (launchProgress + dt / launchDurationSec).coerceAtMost(1f)
            } else {
                0f
            }

            val nearCrystal = Scene3DState.defaultCrystalNodes.minByOrNull { node ->
                hypot(playerX - node.x, playerZ - node.z)
            }?.takeIf { node ->
                hypot(playerX - node.x, playerZ - node.z) <= 3.1f
            }?.id

            val distPad = hypot(
                playerX - Scene3DState.ROCKET_PAD_X,
                playerZ - Scene3DState.ROCKET_PAD_Z
            )
            val nearPad = distPad <= 3.5f

            if (nearCrystal != lastNearCrystal || nearPad != lastNearPad) {
                lastNearCrystal = nearCrystal
                lastNearPad = nearPad
                onProximityChanged(nearCrystal, nearPad)
            }

            renderer.sceneState = Scene3DState(
                planetIndex = planetIndex,
                playerX = playerX,
                playerZ = playerZ,
                playerYawDeg = playerYaw,
                isWalking = walking,
                digAnimTime = digAnimTimer,
                backpackFraction = backpackFraction,
                rocketFraction = rocketFraction,
                rocketLevel = rocketLevel,
                shovelLevel = shovelLevel,
                autoDroneLevel = autoDroneLevel,
                isLaunching = isLaunching,
                launchProgress = launchProgress,
                launchAltitudeScale = launchAltitudeScale,
                nearCrystalIndex = nearCrystal,
                nearRocketPad = nearPad
            )
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView?.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("planet_3d_viewport")
    ) {
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glSurfaceView = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Live rising altitude counter during launch
        if (isLaunching && targetAltitudeKm > 0L) {
            val currentAlt = (targetAltitudeKm * launchProgress).toLong()
            Surface(
                color = DeepSpaceBg.copy(alpha = 0.86f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 60.dp)
                    .border(1.5.dp, Color(0xFFFF6B35), RoundedCornerShape(50))
            ) {
                Text(
                    text = "الارتفاع الحالي: ${GameEconomy.formatKm(currentAlt)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFFD166),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Floating bursts near center
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 72.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            bursts.takeLast(2).forEach { burst ->
                Surface(
                    color = DeepSpaceBg.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.border(1.dp, burst.color, RoundedCornerShape(50))
                ) {
                    Text(
                        text = burst.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = burst.color,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Physical bottom-left Move Joystick (LTR container so physical left stays left)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                VirtualJoystick(
                    accent = CyanFuel,
                    onVectorChanged = { x, y ->
                        joyX = x
                        joyY = y
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp, bottom = 14.dp)
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    accent: Color,
    onVectorChanged: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val outerSize = 110.dp
    val knobSize = 48.dp
    val maxRadiusPx = with(LocalDensity.current) { ((outerSize - knobSize) / 2).toPx() }
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(outerSize)
            .clip(CircleShape)
            .background(DeepSpaceBg.copy(alpha = 0.56f))
            .border(1.5.dp, accent.copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onVectorChanged(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxRadiusPx && dist > 0f) {
                            raw * (maxRadiusPx / dist)
                        } else {
                            raw
                        }
                        knobOffset = clamped
                        onVectorChanged(
                            (clamped.x / maxRadiusPx).coerceIn(-1f, 1f),
                            (clamped.y / maxRadiusPx).coerceIn(-1f, 1f)
                        )
                    }
                )
            }
            .testTag("astronaut_joystick"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = accent.copy(alpha = 0.18f),
                radius = size.minDimension * 0.24f
            )
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(knobSize)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.9f))
                .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "تحرك",
                style = MaterialTheme.typography.labelSmall,
                color = DeepSpaceBg,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
