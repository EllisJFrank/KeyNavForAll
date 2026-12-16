package com.ellisjfrank.keynavforall.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

@Serializable
data class Settings(
    val gestureProvider: GestureProvider = GestureProvider.SHIZUKU,
)

class SettingsRepo {
    private val _settingsFlow = MutableStateFlow(Settings())
    val settingsFlow = _settingsFlow.asStateFlow()
}

@Serializable
enum class GestureProvider {
    ACCESSIBILTIY,
    SHIZUKU,
}