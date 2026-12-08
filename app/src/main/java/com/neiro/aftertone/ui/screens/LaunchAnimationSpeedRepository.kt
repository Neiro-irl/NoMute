package com.neiro.aftertone.ui.screens

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

internal interface LaunchAnimationSpeedStorage {
    fun readSpeed(): Float?

    fun writeSpeed(speed: Float)
}

internal class LaunchAnimationSpeedRepository(
    private val storage: LaunchAnimationSpeedStorage,
) {
    fun load(): Float = LaunchAnimationSpeed.normalize(storage.readSpeed() ?: LaunchAnimationSpeed.DEFAULT)

    fun save(speed: Float) {
        storage.writeSpeed(LaunchAnimationSpeed.normalize(speed))
    }
}

internal class SharedPreferencesLaunchAnimationSpeedStorage(
    context: Context,
) : LaunchAnimationSpeedStorage {
    private val preferences: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_FILE,
        Context.MODE_PRIVATE,
    )

    override fun readSpeed(): Float? = if (preferences.contains(SPEED_KEY)) {
        runCatching { preferences.getFloat(SPEED_KEY, LaunchAnimationSpeed.DEFAULT) }.getOrNull()
    } else {
        null
    }

    override fun writeSpeed(speed: Float) {
        preferences.edit { putFloat(SPEED_KEY, LaunchAnimationSpeed.normalize(speed)) }
    }

    private companion object {
        const val PREFERENCES_FILE = "aftertone_animation_preferences"
        const val SPEED_KEY = "launch_animation_speed"
    }
}
