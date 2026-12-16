package com.celeste.musicplayer.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.celeste.musicplayer.model.UiProfile
import com.celeste.musicplayer.model.UserPlaylist
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.celesteDataStore by preferencesDataStore(name = "celeste_music_prefs")

class PreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val uiProfileFlow: Flow<UiProfile> = context.celesteDataStore.data.map { prefs ->
        val raw = prefs[KEY_UI_PROFILE]
        if (raw.isNullOrBlank()) UiProfile() else UiProfile.fromJsonOrDefault(raw)
    }

    val favoritesFlow: Flow<Set<String>> = context.celesteDataStore.data.map { prefs ->
        prefs[KEY_FAVORITES] ?: emptySet()
    }

    val playlistsFlow: Flow<List<UserPlaylist>> = context.celesteDataStore.data.map { prefs ->
        val raw = prefs[KEY_PLAYLISTS]
        if (raw.isNullOrBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<UserPlaylist>>(raw) }.getOrDefault(emptyList())
        }
    }

    val eqGainsFlow: Flow<List<Float>> = context.celesteDataStore.data.map { prefs ->
        val raw = prefs[KEY_EQ_GAINS]
        if (raw.isNullOrBlank()) {
            List(10) { 0f }
        } else {
            runCatching { json.decodeFromString<List<Float>>(raw) }
                .getOrDefault(List(10) { 0f })
                .takeIf { it.size == 10 } ?: List(10) { 0f }
        }
    }

    suspend fun saveUiProfile(profile: UiProfile) {
        context.celesteDataStore.edit { prefs ->
            prefs[KEY_UI_PROFILE] = profile.toJson()
        }
    }

    suspend fun toggleFavorite(trackId: String) {
        context.celesteDataStore.edit { prefs ->
            val current = prefs[KEY_FAVORITES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(trackId)) {
                current.remove(trackId)
            }
            prefs[KEY_FAVORITES] = current
        }
    }

    suspend fun savePlaylists(playlists: List<UserPlaylist>) {
        context.celesteDataStore.edit { prefs ->
            prefs[KEY_PLAYLISTS] = json.encodeToString(playlists)
        }
    }

    suspend fun saveEqGains(gains: List<Float>) {
        context.celesteDataStore.edit { prefs ->
            prefs[KEY_EQ_GAINS] = json.encodeToString(gains)
        }
    }

    companion object {
        private val KEY_UI_PROFILE = stringPreferencesKey("ui_profile_json")
        private val KEY_FAVORITES = stringSetPreferencesKey("favorite_track_ids")
        private val KEY_PLAYLISTS = stringPreferencesKey("user_playlists_json")
        private val KEY_EQ_GAINS = stringPreferencesKey("fluid_eq_10band_gains")
    }
}
