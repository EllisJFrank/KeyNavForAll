package com.ellisjfrank.keynavforall.settings

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

@Serializable
data class Settings(
    val gestureProvider: GestureProviderSetting = GestureProviderSetting.default,
    val swipeTime: SwipeTimeSetting = SwipeTimeSetting.default
) {
}

object SettingsSerializer : Serializer<Settings> {
    override val defaultValue = Settings()

    override suspend fun readFrom(input: InputStream): Settings =
        try {
            Json.decodeFromString(Settings.serializer(), input.readBytes().decodeToString())
        } catch (e: Exception) {
            throw CorruptionException("settings datastore is corrupted", e)
        }

    override suspend fun writeTo(t: Settings, output: OutputStream) {
        output.write(Json.encodeToString(Settings.serializer(), t).encodeToByteArray())
    }
}

@Serializable
data class SwipeTimeSetting(
    val swipeTimeQuick: Duration = 50.milliseconds,
    val swipeTimeNormal: Duration = 240.milliseconds,
) {
    companion object {
        val default = SwipeTimeSetting()
    }
}

@Serializable
enum class GestureProviderSetting(val value: Int) {
    ACCESSIBILITY(1),
    SHIZUKU(2);

    companion object {
        val key = intPreferencesKey("gestureProvider")
        val default = SHIZUKU

        fun fromInt(value: Int?): GestureProviderSetting {
            return GestureProviderSetting.entries.firstOrNull { it.value == value } ?: default
        }
    }
}