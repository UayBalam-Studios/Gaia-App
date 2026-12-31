package com.uaybalam.gaia.core.plan

import com.uaybalam.gaia.core.config.AlignConfig
import com.uaybalam.gaia.core.geom.Vec2
import com.uaybalam.gaia.core.geom.edgeLength

data class CornerPair(val i: Int, val j: Int)

object Corners {
    fun letter(index: Int): String {
        val first = index / LETTERS
        val last = LETTER_A + index % LETTERS
        return if (first == 0) last.toString() else "${LETTER_A + first - 1}$last"
    }

    fun defaultPair(vertices: List<Vec2>): CornerPair {
        var best = -1
        for (i in vertices.indices) {
            val length = vertices.edgeLength(i)
            if (length < AlignConfig.MARKER_MIN_SEP_M || length > AlignConfig.MARKER_MAX_SEP_M) continue
            if (best < 0 || length > vertices.edgeLength(best) + TIE_EPS) best = i
        }
        val edge = if (best < 0) 0 else best
        return CornerPair(edge, (edge + 1) % vertices.size)
    }

    fun canPair(vertices: List<Vec2>, i: Int, j: Int): Boolean =
        i != j && i in vertices.indices && j in vertices.indices && vertices[i].distanceTo(vertices[j]) >= AlignConfig.MARKER_MIN_SEP_M

    fun pairWith(vertices: List<Vec2>, i: Int, preferred: Int): CornerPair {
        if (canPair(vertices, i, preferred)) return CornerPair(i, preferred)
        val next = (i + 1) % vertices.size
        if (canPair(vertices, i, next)) return CornerPair(i, next)
        return CornerPair(i, vertices.indices.maxByOrNull { vertices[i].distanceTo(vertices[it]) } ?: next)
    }

    fun edgeBetween(i: Int, j: Int, count: Int): Int? =
        when {
            (i + 1) % count == j -> i
            (j + 1) % count == i -> j
            else -> null
        }

    private const val LETTERS = 26
    private const val LETTER_A = 'A'
    private const val TIE_EPS = 1e-9
}
