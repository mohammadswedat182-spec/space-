package com.example.game3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshData(
    val vertexBuffer: FloatBuffer,
    val vertexCount: Int
)

object MeshBuilder {

    // Interleaved format: x, y, z, nx, ny, nz (6 floats per vertex)
    private fun toFloatBuffer(data: FloatArray): MeshData {
        val bb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data)
        fb.position(0)
        return MeshData(fb, data.size / 6)
    }

    private fun addTriangle(
        list: MutableList<Float>,
        p1: FloatArray, n1: FloatArray,
        p2: FloatArray, n2: FloatArray,
        p3: FloatArray, n3: FloatArray
    ) {
        list.add(p1[0]); list.add(p1[1]); list.add(p1[2])
        list.add(n1[0]); list.add(n1[1]); list.add(n1[2])

        list.add(p2[0]); list.add(p2[1]); list.add(p2[2])
        list.add(n2[0]); list.add(n2[1]); list.add(n2[2])

        list.add(p3[0]); list.add(p3[1]); list.add(p3[2])
        list.add(n3[0]); list.add(n3[1]); list.add(n3[2])
    }

    private fun computeFaceNormal(a: FloatArray, b: FloatArray, c: FloatArray): FloatArray {
        val ux = b[0] - a[0]
        val uy = b[1] - a[1]
        val uz = b[2] - a[2]
        val vx = c[0] - a[0]
        val vy = c[1] - a[1]
        val vz = c[2] - a[2]
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len
        return floatArrayOf(nx, ny, nz)
    }

    fun createBox(): MeshData {
        val verts = mutableListOf<Float>()
        val h = 0.5f
        val faces = listOf(
            // Front (+Z)
            Triple(floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h)),
            Triple(floatArrayOf(-h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h)),
            // Back (-Z)
            Triple(floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h)),
            Triple(floatArrayOf(h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h)),
            // Left (-X)
            Triple(floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h)),
            Triple(floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h)),
            // Right (+X)
            Triple(floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h)),
            Triple(floatArrayOf(h, -h, h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h)),
            // Top (+Y)
            Triple(floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h)),
            Triple(floatArrayOf(-h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h)),
            // Bottom (-Y)
            Triple(floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h)),
            Triple(floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h))
        )
        for ((a, b, c) in faces) {
            val n = computeFaceNormal(a, b, c)
            addTriangle(verts, a, n, b, n, c, n)
        }
        return toFloatBuffer(verts.toFloatArray())
    }

    fun createSphere(stacks: Int = 14, slices: Int = 20): MeshData {
        val verts = mutableListOf<Float>()
        for (i in 0 until stacks) {
            val lat0 = PI * (-0.5 + i.toDouble() / stacks)
            val y0 = sin(lat0).toFloat()
            val r0 = cos(lat0).toFloat()

            val lat1 = PI * (-0.5 + (i + 1).toDouble() / stacks)
            val y1 = sin(lat1).toFloat()
            val r1 = cos(lat1).toFloat()

            for (j in 0 until slices) {
                val lng0 = 2.0 * PI * j.toDouble() / slices
                val x0 = cos(lng0).toFloat()
                val z0 = sin(lng0).toFloat()

                val lng1 = 2.0 * PI * (j + 1).toDouble() / slices
                val x1 = cos(lng1).toFloat()
                val z1 = sin(lng1).toFloat()

                val p00 = floatArrayOf(x0 * r0, y0, z0 * r0)
                val p10 = floatArrayOf(x0 * r1, y1, z0 * r1)
                val p01 = floatArrayOf(x1 * r0, y0, z1 * r0)
                val p11 = floatArrayOf(x1 * r1, y1, z1 * r1)

                addTriangle(verts, p00, p00, p10, p10, p11, p11)
                addTriangle(verts, p00, p00, p11, p11, p01, p01)
            }
        }
        return toFloatBuffer(verts.toFloatArray())
    }

    fun createCylinder(segments: Int = 16, topRadius: Float = 0.5f, bottomRadius: Float = 0.5f): MeshData {
        val verts = mutableListOf<Float>()
        val halfH = 0.5f
        for (i in 0 until segments) {
            val a0 = (2.0 * PI * i / segments).toFloat()
            val a1 = (2.0 * PI * (i + 1) / segments).toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val b0 = floatArrayOf(c0 * bottomRadius, -halfH, s0 * bottomRadius)
            val b1 = floatArrayOf(c1 * bottomRadius, -halfH, s1 * bottomRadius)
            val t0 = floatArrayOf(c0 * topRadius, halfH, s0 * topRadius)
            val t1 = floatArrayOf(c1 * topRadius, halfH, s1 * topRadius)

            val n0 = floatArrayOf(c0, 0.15f, s0)
            val n1 = floatArrayOf(c1, 0.15f, s1)
            addTriangle(verts, b0, n0, t0, n0, t1, n1)
            addTriangle(verts, b0, n0, t1, n1, b1, n1)

            // Top cap
            if (topRadius > 0.001f) {
                val up = floatArrayOf(0f, 1f, 0f)
                addTriangle(verts, floatArrayOf(0f, halfH, 0f), up, t1, up, t0, up)
            }
            // Bottom cap
            if (bottomRadius > 0.001f) {
                val down = floatArrayOf(0f, -1f, 0f)
                addTriangle(verts, floatArrayOf(0f, -halfH, 0f), down, b0, down, b1, down)
            }
        }
        return toFloatBuffer(verts.toFloatArray())
    }

    fun createCone(segments: Int = 14): MeshData {
        return createCylinder(segments = segments, topRadius = 0.001f, bottomRadius = 0.5f)
    }

    fun terrainHeightAt(x: Float, z: Float, planetIndex: Int): Float {
        val distPad = sqrt((x + 3.5f) * (x + 3.5f) + (z + 2.5f) * (z + 2.5f))
        val distCenter = sqrt(x * x + z * z)
        val padFlatten = ((distPad - 2.8f) / 3.0f).coerceIn(0f, 1f)
        val rimRise = ((distCenter - 11.5f).coerceAtLeast(0f) * 0.38f)
        val wave = sin(x * 0.45f + planetIndex) * cos(z * 0.42f - planetIndex) * 0.35f +
            sin((x + z) * 0.25f) * 0.22f
        return (wave * padFlatten * 0.55f) + rimRise
    }

    fun createTerrainGrid(gridSteps: Int = 36, halfExtent: Float = 20f, planetIndex: Int): MeshData {
        val verts = mutableListOf<Float>()
        val step = (halfExtent * 2f) / gridSteps

        fun normalAt(x: Float, z: Float): FloatArray {
            val eps = 0.25f
            val hL = terrainHeightAt(x - eps, z, planetIndex)
            val hR = terrainHeightAt(x + eps, z, planetIndex)
            val hD = terrainHeightAt(x, z - eps, planetIndex)
            val hU = terrainHeightAt(x, z + eps, planetIndex)
            var nx = hL - hR
            var ny = 2f * eps
            var nz = hD - hU
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            return floatArrayOf(nx, ny, nz)
        }

        for (gx in 0 until gridSteps) {
            for (gz in 0 until gridSteps) {
                val x0 = -halfExtent + gx * step
                val x1 = x0 + step
                val z0 = -halfExtent + gz * step
                val z1 = z0 + step

                val p00 = floatArrayOf(x0, terrainHeightAt(x0, z0, planetIndex), z0)
                val p10 = floatArrayOf(x1, terrainHeightAt(x1, z0, planetIndex), z0)
                val p01 = floatArrayOf(x0, terrainHeightAt(x0, z1, planetIndex), z1)
                val p11 = floatArrayOf(x1, terrainHeightAt(x1, z1, planetIndex), z1)

                val n00 = normalAt(x0, z0)
                val n10 = normalAt(x1, z0)
                val n01 = normalAt(x0, z1)
                val n11 = normalAt(x1, z1)

                addTriangle(verts, p00, n00, p01, n01, p11, n11)
                addTriangle(verts, p00, n00, p11, n11, p10, n10)
            }
        }
        return toFloatBuffer(verts.toFloatArray())
    }
}
