package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.squadXDataStore by preferencesDataStore(name = "squadx_session")

class SessionStore(private val context: Context) {
    private val activeUserKey = stringPreferencesKey("active_user_id")

    val activeUserIdFlow: Flow<String?> = context.squadXDataStore.data.map { prefs ->
        prefs[activeUserKey]?.takeIf { it.isNotBlank() }
    }

    suspend fun setActiveUserId(userId: String?) {
        context.squadXDataStore.edit { prefs ->
            if (userId.isNullOrBlank()) prefs.remove(activeUserKey)
            else prefs[activeUserKey] = userId
        }
    }
}
