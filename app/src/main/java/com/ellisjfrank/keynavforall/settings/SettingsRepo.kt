package com.ellisjfrank.keynavforall.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.dataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsRepo(
    val context: Context,
    val scope: CoroutineScope,
) {
    val Context.settingsDataStore: DataStore<Settings> by
    dataStore(
        "settings.json",
        serializer = SettingsSerializer,
        scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    )

    private val _settingsState = MutableStateFlow(Settings())
    val settingsState = MutableStateFlow(Settings())

    init {
        scope.launch {
            context.settingsDataStore.data.collect { settings ->
                _settingsState.tryEmit(settings)
            }
        }
    }

    fun setGestureProvider(newProvider: GestureProviderSetting) {
        scope.launch(Dispatchers.IO) {
            context.settingsDataStore.updateData { settings ->
                settings.copy(gestureProvider = newProvider)
            }
        }
    }
}