package com.example.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionDataStore by preferencesDataStore(name = "raport_session_prefs")

class SessionManager(private val context: Context) {
    private val keyUserId = stringPreferencesKey("logged_in_uid")

    val currentUserIdFlow: Flow<String?> = context.sessionDataStore.data.map { prefs ->
        prefs[keyUserId]
    }

    suspend fun saveSession(uid: String) {
        context.sessionDataStore.edit { prefs ->
            prefs[keyUserId] = uid
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(keyUserId)
        }
    }
}
