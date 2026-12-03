package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.MeasurementUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "makani_prefs")

class MakaniPreferencesRepository(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val MEASUREMENT_UNIT = stringPreferencesKey("measurement_unit")
    }

    val isDarkTheme: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    val measurementUnit: Flow<MeasurementUnit> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.MEASUREMENT_UNIT]
        runCatching { MeasurementUnit.valueOf(raw ?: MeasurementUnit.METRIC.name) }
            .getOrDefault(MeasurementUnit.METRIC)
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }

    suspend fun setMeasurementUnit(unit: MeasurementUnit) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MEASUREMENT_UNIT] = unit.name
        }
    }
}
