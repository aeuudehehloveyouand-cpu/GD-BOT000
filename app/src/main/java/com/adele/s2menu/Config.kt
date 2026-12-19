package com.adele.s2menu

import android.content.Context

object Config {
    // ESP
    var espEnabled = false
    var espBox = true
    var espHealth = true
    var espName = true
    var espDistance = true
    var espMaxDist = 150f

    // AIM (units: FOV in degrees, smoothing is a divisor, uncalibrated until tuned in game)
    var aimEnabled = false
    var aimFov = 60f
    var aimSmooth = 5f
    var aimVisibleOnly = true
    var aimBone = 0 // 0 = head, 1 = chest

    private const val PREFS = "s2menu"

    fun load(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        espEnabled = p.getBoolean("espEnabled", espEnabled)
        espBox = p.getBoolean("espBox", espBox)
        espHealth = p.getBoolean("espHealth", espHealth)
        espName = p.getBoolean("espName", espName)
        espDistance = p.getBoolean("espDistance", espDistance)
        espMaxDist = p.getFloat("espMaxDist", espMaxDist)
        aimEnabled = p.getBoolean("aimEnabled", aimEnabled)
        aimFov = p.getFloat("aimFov", aimFov)
        aimSmooth = p.getFloat("aimSmooth", aimSmooth)
        aimVisibleOnly = p.getBoolean("aimVisibleOnly", aimVisibleOnly)
        aimBone = p.getInt("aimBone", aimBone)
    }

    fun save(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("espEnabled", espEnabled)
            .putBoolean("espBox", espBox)
            .putBoolean("espHealth", espHealth)
            .putBoolean("espName", espName)
            .putBoolean("espDistance", espDistance)
            .putFloat("espMaxDist", espMaxDist)
            .putBoolean("aimEnabled", aimEnabled)
            .putFloat("aimFov", aimFov)
            .putFloat("aimSmooth", aimSmooth)
            .putBoolean("aimVisibleOnly", aimVisibleOnly)
            .putInt("aimBone", aimBone)
            .apply()
    }
}
