package com.uaybalam.gaia.core.mesh

import kotlin.math.cos
import kotlin.math.sin

class OrientedBox(
    val sizeX: Double,
    val sizeY: Double,
    val sizeZ: Double,
    val x: Double,
    val y: Double,
    val z: Double,
    val yawDeg: Double = 0.0,
    val cell: AtlasCell? = null,
)

object BoxMeshBuilder {
    enum class Face { RIGHT, LEFT, TOP, BOTTOM, FRONT, BACK }

    fun build(
        sizeX: Double,
        sizeY: Double,
        sizeZ: Double,
        centerX: Double = 0.0,
        centerY: Double = 0.0,
        centerZ: Double = 0.0,
        faceUv: ((Face) -> Pair<Double, Double>)? = null,
    ): MeshData {
        val writer = MeshWriter(VERTICES, TRIANGLES)
        val hx = sizeX / 2
        val hy = sizeY / 2
        val hz = sizeZ / 2
        for (face in Face.entries) {
            val spec = FACES.getValue(face)
            val uv = faceUv?.invoke(face)
            val first = writer.run {
                var firstIndex = 0
                for (corner in spec.corners.indices) {
                    val c = spec.corners[corner]
                    val u = uv?.first ?: CORNER_UV[corner * 2]
                    val v = uv?.second ?: CORNER_UV[corner * 2 + 1]
                    val index =
                        vertex(
                            centerX + c[0] * hx,
                            centerY + c[1] * hy,
                            centerZ + c[2] * hz,
                            spec.normal[0],
                            spec.normal[1],
                            spec.normal[2],
                            u,
                            v,
                        )
                    if (corner == 0) firstIndex = index
                }
                firstIndex
            }
            writer.triangle(first, first + 1, first + 2)
            writer.triangle(first, first + 2, first + 3)
        }
        return writer.build()
    }

    fun merged(boxes: List<OrientedBox>): MeshData {
        val writer = MeshWriter(boxes.size * VERTICES, boxes.size * TRIANGLES)
        for (box in boxes) writer.box(box)
        return writer.build()
    }

    internal fun MeshWriter.box(box: OrientedBox) {
        val radians = Math.toRadians(box.yawDeg)
        val c = cos(radians)
        val s = sin(radians)
        val hx = box.sizeX / 2
        val hy = box.sizeY / 2
        val hz = box.sizeZ / 2
        for (face in Face.entries) {
            val spec = FACES.getValue(face)
            val cell = box.cell
            var first = 0
            for (corner in spec.corners.indices) {
                val p = spec.corners[corner]
                val lx = p[0] * hx
                val lz = p[2] * hz
                val u: Double
                val v: Double
                if (cell == null) {
                    u = CORNER_UV[corner * 2]
                    v = CORNER_UV[corner * 2 + 1]
                } else if (face == Face.FRONT || face == Face.BACK) {
                    u = if (CORNER_UV[corner * 2] == 0.0) cell.u0.toDouble() else cell.u1.toDouble()
                    v = if (CORNER_UV[corner * 2 + 1] == 0.0) cell.v0.toDouble() else cell.v1.toDouble()
                } else {
                    u = cell.u0.toDouble() + EDGE_TEXEL_INSET
                    v = cell.v0.toDouble() + EDGE_TEXEL_INSET
                }
                val index =
                    vertex(
                        box.x + c * lx - s * lz,
                        box.y + p[1] * hy,
                        box.z + s * lx + c * lz,
                        c * spec.normal[0] - s * spec.normal[2],
                        spec.normal[1],
                        s * spec.normal[0] + c * spec.normal[2],
                        u,
                        v,
                    )
                if (corner == 0) first = index
            }
            triangle(first, first + 1, first + 2)
            triangle(first, first + 2, first + 3)
        }
    }

    private class FaceSpec(val normal: DoubleArray, val corners: List<DoubleArray>)

    private fun corner(x: Int, y: Int, z: Int) = doubleArrayOf(x.toDouble(), y.toDouble(), z.toDouble())

    private fun normal(x: Int, y: Int, z: Int) = doubleArrayOf(x.toDouble(), y.toDouble(), z.toDouble())

    private val FACES =
        mapOf(
            Face.RIGHT to FaceSpec(normal(1, 0, 0), listOf(corner(1, 1, 1), corner(1, -1, 1), corner(1, -1, -1), corner(1, 1, -1))),
            Face.LEFT to FaceSpec(normal(-1, 0, 0), listOf(corner(-1, 1, -1), corner(-1, -1, -1), corner(-1, -1, 1), corner(-1, 1, 1))),
            Face.TOP to FaceSpec(normal(0, 1, 0), listOf(corner(-1, 1, -1), corner(-1, 1, 1), corner(1, 1, 1), corner(1, 1, -1))),
            Face.BOTTOM to FaceSpec(normal(0, -1, 0), listOf(corner(-1, -1, 1), corner(-1, -1, -1), corner(1, -1, -1), corner(1, -1, 1))),
            Face.FRONT to FaceSpec(normal(0, 0, 1), listOf(corner(-1, 1, 1), corner(-1, -1, 1), corner(1, -1, 1), corner(1, 1, 1))),
            Face.BACK to FaceSpec(normal(0, 0, -1), listOf(corner(1, 1, -1), corner(1, -1, -1), corner(-1, -1, -1), corner(-1, 1, -1))),
        )

    private val CORNER_UV = doubleArrayOf(0.0, 0.0, 0.0, 1.0, 1.0, 1.0, 1.0, 0.0)
    internal const val VERTICES = 24
    internal const val TRIANGLES = 12
    private const val EDGE_TEXEL_INSET = 0.002
}
