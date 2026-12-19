package com.adele.s2menu

object Projection {
    /**
     * m: combined view-projection, 16 floats column-major (m[col*4 + row]).
     * Assumes Unity-style left-handed, Y-up, GL-style clip space; confirm on a
     * known point in the real build. Returns null for points behind the camera
     * or non-finite input.
     */
    fun worldToScreen(m: FloatArray, p: Vec3, w: Float, h: Float): Pair<Float, Float>? {
        if (m.size != 16 || w <= 0f || h <= 0f) return null
        if (!p.x.isFinite() || !p.y.isFinite() || !p.z.isFinite()) return null
        val cx = m[0] * p.x + m[4] * p.y + m[8] * p.z + m[12]
        val cy = m[1] * p.x + m[5] * p.y + m[9] * p.z + m[13]
        val cw = m[3] * p.x + m[7] * p.y + m[11] * p.z + m[15]
        if (!(cw > 0.001f)) return null
        val sx = (cx / cw * 0.5f + 0.5f) * w
        val sy = (1f - (cy / cw * 0.5f + 0.5f)) * h
        return Pair(sx, sy)
    }
}
