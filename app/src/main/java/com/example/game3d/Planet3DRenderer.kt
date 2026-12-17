package com.example.game3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.ui.graphics.Color
import com.example.model.PlanetCatalog
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

data class CrystalNode3D(
    val id: Int,
    val x: Float,
    val z: Float,
    val scale: Float = 1f
)

data class Scene3DState(
    val planetIndex: Int = 0,
    val playerX: Float = 1.5f,
    val playerZ: Float = 2.0f,
    val playerYawDeg: Float = 0f,
    val isWalking: Boolean = false,
    val digAnimTime: Float = 0f,
    val backpackFraction: Float = 0f,
    val rocketFraction: Float = 0f,
    val rocketLevel: Int = 1,
    val shovelLevel: Int = 1,
    val autoDroneLevel: Int = 0,
    val isLaunching: Boolean = false,
    val launchProgress: Float = 0f,
    val launchAltitudeScale: Float = 1f,
    val nearCrystalIndex: Int? = null,
    val nearRocketPad: Boolean = false,
    val crystals: List<CrystalNode3D> = defaultCrystalNodes
) {
    companion object {
        const val ROCKET_PAD_X = -3.5f
        const val ROCKET_PAD_Z = -2.5f

        val defaultCrystalNodes = listOf(
            CrystalNode3D(0, 4.2f, -1.5f, 1.05f),
            CrystalNode3D(1, 5.4f, 4.0f, 0.95f),
            CrystalNode3D(2, -1.0f, 5.2f, 1.1f),
            CrystalNode3D(3, -6.2f, 2.5f, 0.9f),
            CrystalNode3D(4, 1.0f, -5.8f, 1.0f)
        )
    }
}

class Planet3DRenderer : GLSurfaceView.Renderer {

    @Volatile
    var sceneState: Scene3DState = Scene3DState()

    private var program = 0
    private var aPosition = 0
    private var aNormal = 0
    private var uMVPMatrix = 0
    private var uModelMatrix = 0
    private var uColor = 0
    private var uEmissive = 0
    private var uLightDir = 0
    private var uFogColor = 0
    private var uCameraPos = 0

    private lateinit var boxMesh: MeshData
    private lateinit var sphereMesh: MeshData
    private lateinit var cylinderMesh: MeshData
    private lateinit var coneMesh: MeshData
    private lateinit var terrainMesh: MeshData
    private var builtTerrainPlanet = -1

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var startTimeMs = System.currentTimeMillis()
    private var walkPhase = 0f
    private var lastFrameMs = System.currentTimeMillis()

    private val vertexShaderCode = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        varying vec3 vWorldNormal;
        varying vec3 vWorldPos;
        void main() {
            vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    private val fragmentShaderCode = """
        precision mediump float;
        uniform vec4 uColor;
        uniform float uEmissive;
        uniform vec3 uLightDir;
        uniform vec3 uFogColor;
        uniform vec3 uCameraPos;
        varying vec3 vWorldNormal;
        varying vec3 vWorldPos;
        void main() {
            vec3 N = normalize(vWorldNormal);
            vec3 L = normalize(uLightDir);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 H = normalize(L + V);

            float diff = max(dot(N, L), 0.0);
            float hemi = 0.5 + 0.5 * N.y;
            float spec = pow(max(dot(N, H), 0.0), 24.0) * 0.35;

            vec3 ambient = uColor.rgb * mix(0.28, 0.52, hemi);
            vec3 lit = ambient + uColor.rgb * diff * 0.72 + vec3(1.0, 0.96, 0.9) * spec;
            lit += uColor.rgb * uEmissive;

            float dist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp((dist - 18.0) / 26.0, 0.0, 0.85);
            vec3 finalColor = mix(lit, uFogColor, fogFactor);
            gl_FragColor = vec4(finalColor, uColor.a);
        }
    """.trimIndent()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = createProgram(vertexShaderCode, fragmentShaderCode)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        uMVPMatrix = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uLightDir = GLES20.glGetUniformLocation(program, "uLightDir")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")

        boxMesh = MeshBuilder.createBox()
        sphereMesh = MeshBuilder.createSphere(14, 20)
        cylinderMesh = MeshBuilder.createCylinder(16, 0.5f, 0.5f)
        coneMesh = MeshBuilder.createCone(14)
        builtTerrainPlanet = sceneState.planetIndex
        terrainMesh = MeshBuilder.createTerrainGrid(36, 20f, builtTerrainPlanet)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val ratio = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 48f, ratio, 0.5f, 120f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val state = sceneState
        if (state.planetIndex != builtTerrainPlanet) {
            builtTerrainPlanet = state.planetIndex
            terrainMesh = MeshBuilder.createTerrainGrid(36, 20f, builtTerrainPlanet)
        }

        val now = System.currentTimeMillis()
        val dt = ((now - lastFrameMs).coerceIn(1L, 80L)) / 1000f
        lastFrameMs = now
        val elapsed = (now - startTimeMs) / 1000f

        if (state.isWalking) {
            walkPhase += dt * 11f
        } else {
            walkPhase *= 0.85f
        }

        val planet = PlanetCatalog.getPlanet(state.planetIndex)
        val sky = planet.skyBottom
        GLES20.glClearColor(sky.red, sky.green, sky.blue, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(program)
        GLES20.glUniform3f(uLightDir, 0.55f, 0.85f, 0.45f)
        GLES20.glUniform3f(uFogColor, sky.red, sky.green, sky.blue)

        // Smooth 3rd-person follow camera looking at the astronaut (or rocket during launch!)
        val liftScale = state.launchAltitudeScale.coerceIn(0.75f, 3.6f)
        val targetX = if (state.isLaunching) Scene3DState.ROCKET_PAD_X else state.playerX
        val targetZ = if (state.isLaunching) Scene3DState.ROCKET_PAD_Z else state.playerZ
        val targetY = if (state.isLaunching) 1.5f + state.launchProgress * 12f * liftScale else 1.25f
        val camX = targetX * 0.72f
        val camY = if (state.isLaunching) 5.2f + state.launchProgress * 6.5f * liftScale else 6.0f
        val camZ = targetZ + (if (state.isLaunching) 12.0f + liftScale * 1.4f else 10.4f)

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX, camY, camZ,
            targetX, targetY, targetZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES20.glUniform3f(uCameraPos, camX, camY, camZ)

        // 1. Stars & neighboring planet in 3D sky
        drawSkyObjects(state.planetIndex, elapsed)

        // 2. Terrain surface
        Matrix.setIdentityM(modelMatrix, 0)
        drawMesh(terrainMesh, planet.groundTop, 0.0f)

        // 3. Launchpad & Rocket
        drawLaunchpadAndRocket(state, planet.crystalColor, elapsed)

        // 4. Crystal Fuel Nodes
        state.crystals.forEach { node ->
            val isHighlighted = state.nearCrystalIndex == node.id
            drawCrystalCluster(node, planet.crystalColor, isHighlighted, elapsed)
        }

        // 5. Walkable 3D Astronaut Character with Shovel & Backpack
        if (!state.isLaunching) {
            drawAstronaut(state, planet.crystalColor, elapsed)
        }

        // 6. Online Auto-Drone if unlocked
        if (state.autoDroneLevel > 0) {
            drawAutoDrone(state, elapsed)
        }
    }

    private fun drawSkyObjects(planetIndex: Int, elapsed: Float) {
        val nextPlanet = PlanetCatalog.planets.getOrNull(planetIndex + 1)
        if (nextPlanet != null) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 9f, 11.5f, -24f)
            Matrix.rotateM(modelMatrix, 0, elapsed * 8f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 3.2f, 3.2f, 3.2f)
            drawMesh(sphereMesh, nextPlanet.accentPlanetColor, 0.25f)

            if (nextPlanet.index == 4) {
                // Saturn ring
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, 9f, 11.5f, -24f)
                Matrix.rotateM(modelMatrix, 0, 22f, 0f, 0f, 1f)
                Matrix.scaleM(modelMatrix, 0, 10.2f, 0.18f, 10.2f)
                drawMesh(cylinderMesh, Color(0xFFFFD166), 0.2f)
            }
        }

        // Bright 3D stars
        for (i in 0 until 14) {
            val angle = i * 0.45f
            val sx = cos(angle) * 26f
            val sz = -22f - (i % 4) * 4f
            val sy = 9f + (i % 5) * 2.2f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, sx, sy, sz)
            val s = 0.12f + 0.06f * sin(elapsed * 2.5f + i)
            Matrix.scaleM(modelMatrix, 0, s, s, s)
            drawMesh(sphereMesh, Color.White, 0.9f)
        }
    }

    private fun drawLaunchpadAndRocket(state: Scene3DState, fuelColor: Color, elapsed: Float) {
        val px = Scene3DState.ROCKET_PAD_X
        val pz = Scene3DState.ROCKET_PAD_Z

        // Pad base
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, 0.12f, pz)
        Matrix.scaleM(modelMatrix, 0, 4.4f, 0.25f, 4.4f)
        drawMesh(cylinderMesh, Color(0xFF2B3863), 0f)

        // Glowing interaction ring around pad
        val ringPulse = 0.45f + 0.35f * sin(elapsed * 4f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, 0.26f, pz)
        Matrix.scaleM(modelMatrix, 0, 5.2f, 0.04f, 5.2f)
        val ringColor = if (state.nearRocketPad) Color(0xFF2EE59D) else fuelColor
        drawMesh(cylinderMesh, ringColor, if (state.nearRocketPad) 0.7f else ringPulse * 0.35f)

        // Launch lift Y scaled by rocket fuel altitude
        val liftY = if (state.isLaunching) state.launchProgress * 16f * state.launchAltitudeScale else 0f
        val shakeX = if (state.isLaunching) sin(elapsed * 55f) * 0.08f else 0f
        val rx = px + shakeX
        val ry = 0.28f + liftY

        val accent = if (state.rocketLevel >= 4) Color(0xFFFFD166) else Color(0xFFFF6B35)

        // Thruster exhaust flame
        if (state.isLaunching || state.rocketFraction > 0.01f) {
            val flameScale = if (state.isLaunching) {
                (1.25f + 0.35f * state.launchAltitudeScale) + 0.35f * sin(elapsed * 30f)
            } else {
                (0.45f + 0.35f * state.rocketFraction.coerceAtMost(2f))
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, rx, ry - 0.55f * flameScale, pz)
            Matrix.rotateM(modelMatrix, 0, 180f, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1.1f, 1.8f * flameScale, 1.1f)
            drawMesh(coneMesh, Color(0xFFFF6B35), 0.9f)
        }

        // Rocket lower engine bell
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rx, ry + 0.25f, pz)
        Matrix.scaleM(modelMatrix, 0, 1.15f, 0.5f, 1.15f)
        drawMesh(cylinderMesh, Color(0xFF3E4C7A), 0f)

        // Rocket main fuselage
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rx, ry + 1.8f, pz)
        Matrix.scaleM(modelMatrix, 0, 1.55f, 2.7f, 1.55f)
        drawMesh(cylinderMesh, Color(0xFFF0F4FF), 0.05f)

        // Rocket nose cone
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rx, ry + 3.85f, pz)
        Matrix.scaleM(modelMatrix, 0, 1.6f, 1.5f, 1.6f)
        drawMesh(coneMesh, accent, 0.12f)

        // 4 Fins
        for (i in 0 until 4) {
            val angle = i * 90f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, rx, ry + 0.85f, pz)
            Matrix.rotateM(modelMatrix, 0, angle, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, 0.88f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.65f, 1.1f, 0.16f)
            drawMesh(boxMesh, accent, 0.08f)
        }

        // 3D Fuel Level Ring/Window on rocket front
        val clampedFuel = state.rocketFraction.coerceIn(0f, 1f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rx, ry + 1.7f, pz + 0.72f)
        Matrix.scaleM(modelMatrix, 0, 0.42f, 1.45f, 0.2f)
        drawMesh(boxMesh, Color(0xFF0A1026), 0f)

        if (clampedFuel > 0.01f) {
            val fh = 1.35f * clampedFuel
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, rx, ry + 1.02f + fh / 2f, pz + 0.78f)
            Matrix.scaleM(modelMatrix, 0, 0.32f, fh, 0.16f)
            drawMesh(boxMesh, fuelColor, 0.65f)
        }
    }

    private fun drawCrystalCluster(
        node: CrystalNode3D,
        crystalColor: Color,
        highlighted: Boolean,
        elapsed: Float
    ) {
        val pulse = 0.5f + 0.5f * sin(elapsed * 3.5f + node.id)
        val emissive = if (highlighted) 0.75f else 0.32f + pulse * 0.15f
        val groundY = MeshBuilder.terrainHeightAt(node.x, node.z, builtTerrainPlanet)

        // Ground halo ring
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, node.x, groundY + 0.08f, node.z)
        val ringSize = if (highlighted) 2.7f else 2.0f
        Matrix.scaleM(modelMatrix, 0, ringSize, 0.04f, ringSize)
        drawMesh(cylinderMesh, crystalColor, if (highlighted) 0.65f else 0.2f)

        val shards = listOf(
            Triple(0f, 0f, 1.55f),
            Triple(0.45f, 0.32f, 1.05f),
            Triple(-0.42f, 0.28f, 0.95f),
            Triple(0.18f, -0.45f, 1.15f)
        )
        shards.forEachIndexed { idx, (ox, oz, sh) ->
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, node.x + ox, groundY + sh * 0.45f * node.scale, node.z + oz)
            Matrix.rotateM(modelMatrix, 0, (idx - 1) * 14f, 0f, 0f, 1f)
            Matrix.rotateM(modelMatrix, 0, idx * 28f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.42f * node.scale, sh * node.scale, 0.42f * node.scale)
            drawMesh(coneMesh, crystalColor, emissive)
        }
    }

    private fun drawAstronaut(state: Scene3DState, fuelColor: Color, elapsed: Float) {
        val px = state.playerX
        val pz = state.playerZ
        val yaw = state.playerYawDeg
        val groundY = MeshBuilder.terrainHeightAt(px, pz, state.planetIndex)

        val bobY = groundY + (if (state.isWalking) abs(sin(walkPhase)) * 0.12f else sin(elapsed * 2.2f) * 0.03f)
        val legSwing = if (state.isWalking) sin(walkPhase) * 34f else 0f
        val armSwing = if (state.isWalking) -sin(walkPhase) * 30f else 0f
        val digSwing = if (state.digAnimTime > 0f) -sin(state.digAnimTime * PI.toFloat()) * 78f else 0f

        // Ground shadow
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, groundY + 0.06f, pz)
        Matrix.scaleM(modelMatrix, 0, 1.15f, 0.03f, 1.15f)
        drawMesh(cylinderMesh, Color(0xFF040714), 0f)

        val suitWhite = Color(0xFFF3F6FF)
        val suitAccent = Color(0xFFFF6B35)
        val visorGold = Color(0xFF22E6FF)

        // Helper for character local transforms
        fun setCharPart(lx: Float, ly: Float, lz: Float, rx: Float = 0f, sx: Float = 1f, sy: Float = 1f, sz: Float = 1f) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, bobY, pz)
            Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (rx != 0f) Matrix.rotateM(modelMatrix, 0, rx, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        }

        // Left & Right Legs
        setCharPart(-0.20f, 0.42f, 0f, rx = legSwing, sx = 0.24f, sy = 0.72f, sz = 0.26f)
        drawMesh(cylinderMesh, suitWhite, 0.05f)
        setCharPart(0.20f, 0.42f, 0f, rx = -legSwing, sx = 0.24f, sy = 0.72f, sz = 0.26f)
        drawMesh(cylinderMesh, suitWhite, 0.05f)

        // Boots
        setCharPart(-0.20f, 0.14f, 0.04f, rx = legSwing * 0.6f, sx = 0.26f, sy = 0.20f, sz = 0.34f)
        drawMesh(boxMesh, suitAccent, 0.05f)
        setCharPart(0.20f, 0.14f, 0.04f, rx = -legSwing * 0.6f, sx = 0.26f, sy = 0.20f, sz = 0.34f)
        drawMesh(boxMesh, suitAccent, 0.05f)

        // Torso
        setCharPart(0f, 1.05f, 0f, sx = 0.62f, sy = 0.72f, sz = 0.42f)
        drawMesh(boxMesh, suitWhite, 0.08f)

        // Chest Suit Stripe
        setCharPart(0f, 1.08f, 0.22f, sx = 0.34f, sy = 0.24f, sz = 0.05f)
        drawMesh(boxMesh, suitAccent, 0.25f)

        // Backpack Frame + Fuel Tank (visibly fills up!)
        setCharPart(0f, 1.10f, -0.32f, sx = 0.48f, sy = 0.64f, sz = 0.26f)
        drawMesh(boxMesh, Color(0xFF334785), 0.05f)
        val fill = state.backpackFraction.coerceIn(0.05f, 1f)
        setCharPart(0f, 0.86f + 0.24f * fill, -0.44f, sx = 0.30f, sy = 0.48f * fill, sz = 0.12f)
        drawMesh(boxMesh, fuelColor, if (state.backpackFraction > 0.05f) 0.7f else 0.1f)

        // Helmet & Visor
        setCharPart(0f, 1.66f, 0f, sx = 0.36f, sy = 0.36f, sz = 0.36f)
        drawMesh(sphereMesh, suitWhite, 0.1f)
        setCharPart(0f, 1.67f, 0.16f, sx = 0.26f, sy = 0.20f, sz = 0.22f)
        drawMesh(sphereMesh, visorGold, 0.45f)

        // Left Arm
        setCharPart(-0.42f, 1.08f, 0f, rx = armSwing, sx = 0.20f, sy = 0.60f, sz = 0.20f)
        drawMesh(cylinderMesh, suitWhite, 0.05f)

        // Right Arm + 3D Shovel!
        val rightArmAngle = armSwing + digSwing
        setCharPart(0.42f, 1.08f, 0f, rx = rightArmAngle, sx = 0.20f, sy = 0.60f, sz = 0.20f)
        drawMesh(cylinderMesh, suitWhite, 0.05f)

        // Shovel handle attached to right hand
        val shovelColor = when {
            state.shovelLevel >= 7 -> Color(0xFFFFD166)
            state.shovelLevel >= 4 -> Color(0xFF7DF9FF)
            else -> Color(0xFFFFB703)
        }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, bobY, pz)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, 0.46f, 1.05f, 0.10f)
        Matrix.rotateM(modelMatrix, 0, rightArmAngle + 55f, 1f, 0f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, 0.45f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.09f, 1.25f, 0.09f)
        drawMesh(cylinderMesh, Color(0xFFDDE6FF), 0.1f)

        // Shovel blade
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, px, bobY, pz)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, 0.46f, 1.05f, 0.10f)
        Matrix.rotateM(modelMatrix, 0, rightArmAngle + 55f, 1f, 0f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, 1.15f, 0f)
        Matrix.scaleM(modelMatrix, 0, 0.36f, 0.42f, 0.08f)
        drawMesh(boxMesh, shovelColor, 0.35f)
    }

    private fun drawAutoDrone(state: Scene3DState, elapsed: Float) {
        val dx = state.playerX + cos(elapsed * 1.4f) * 1.5f
        val dz = state.playerZ + sin(elapsed * 1.4f) * 1.5f
        val dy = 2.4f + sin(elapsed * 3.5f) * 0.22f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, dx, dy, dz)
        Matrix.scaleM(modelMatrix, 0, 0.55f, 0.25f, 0.55f)
        drawMesh(cylinderMesh, Color(0xFF1F2D5A), 0.15f)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, dx, dy + 0.12f, dz)
        Matrix.scaleM(modelMatrix, 0, 0.18f, 0.18f, 0.18f)
        drawMesh(sphereMesh, Color(0xFF2EE59D), 0.85f)
    }

    private fun drawMesh(mesh: MeshData, color: Color, emissive: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMVPMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uColor, color.red, color.green, color.blue, color.alpha)
        GLES20.glUniform1f(uEmissive, emissive)

        val stride = 6 * 4
        mesh.vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosition)
        GLES20.glVertexAttribPointer(aPosition, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer)

        mesh.vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormal)
        GLES20.glVertexAttribPointer(aNormal, 3, GLES20.GL_FLOAT, false, stride, mesh.vertexBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, shaderCode)
        GLES20.glCompileShader(shader)
        return shader
    }

    private fun createProgram(vertexCode: String, fragmentCode: String): Int {
        val vs = loadShader(GLES20.GL_VERTEX_SHADER, vertexCode)
        val fs = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentCode)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }
}
