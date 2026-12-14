package com.speedxinim.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.speedXinimDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "speedxinim_prefs"
)

class UserPreferences(private val context: Context) {

    private val trustedAppsKey = stringSetPreferencesKey("trusted_apps")

    val trustedPackages: Flow<Set<String>> = context.speedXinimDataStore.data.map { prefs ->
        prefs[trustedAppsKey] ?: emptySet()
    }

    suspend fun trustPackage(packageName: String) {
        context.speedXinimDataStore.edit { prefs ->
            val current = prefs[trustedAppsKey] ?: emptySet()
            prefs[trustedAppsKey] = current + packageName
        }
    }

    suspend fun untrustPackage(packageName: String) {
        context.speedXinimDataStore.edit { prefs ->
            val current = prefs[trustedAppsKey] ?: emptySet()
            prefs[trustedAppsKey] = current - packageName
        }
    }
}
