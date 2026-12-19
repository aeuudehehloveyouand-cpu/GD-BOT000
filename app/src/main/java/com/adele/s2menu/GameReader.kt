package com.adele.s2menu

data class Vec3(val x: Float, val y: Float, val z: Float)

class Player(
    val head: Vec3,
    val feet: Vec3,
    val health: Int,
    val team: Int,
    val name: String,
)

/** viewProj: 16 floats, column-major, clip = M * p (see Projection). */
class FrameData(
    val players: List<Player>,
    val viewProj: FloatArray,
    val localPos: Vec3,
    val localTeam: Int,
)

/**
 * Source of game data. The real implementation needs build-specific offsets
 * (player list, position/health/team fields, camera matrices) that are not
 * available yet. Until they are, UnsetReader is used and returns no frames.
 */
interface GameReader {
    val status: String
    fun readFrame(): FrameData?
}

object UnsetReader : GameReader {
    override val status = "Офсеты билда не заданы: чтение игры отключено"
    override fun readFrame(): FrameData? = null
}

object Engine {
    @Volatile
    var reader: GameReader = UnsetReader
}
