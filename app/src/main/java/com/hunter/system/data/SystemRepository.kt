package com.hunter.system.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import java.time.LocalDate

private val Context.systemDataStore: DataStore<Preferences> by preferencesDataStore(name = "system_save")

/**
 * The whole save file is one JSON document stored under a single Preferences key.
 * Every mutation goes through [update], which DataStore serialises, so the UI and
 * the background worker can never overwrite each other's changes.
 */
class SystemRepository(context: Context) {

    private val store: DataStore<Preferences> = context.applicationContext.systemDataStore

    val data: Flow<SaveData> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs -> decodeOrDefault(prefs[SAVE_KEY]) }

    suspend fun current(): SaveData = data.first()

    suspend fun update(transform: (SaveData) -> SaveData): SaveData {
        var result: SaveData? = null
        store.edit { prefs ->
            val currentSave = decodeOrDefault(prefs[SAVE_KEY])
            val next = transform(currentSave)
            prefs[SAVE_KEY] = json.encodeToString(SaveData.serializer(), next)
            result = next
        }
        return checkNotNull(result)
    }

    suspend fun exportJson(): String = json.encodeToString(SaveData.serializer(), current())

    /** Validates and stores an exported save. Returns null on success, or an error message. */
    suspend fun importJson(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return "Clipboard data is empty."
        val parsed = try {
            json.decodeFromString(SaveData.serializer(), text)
        } catch (e: SerializationException) {
            return "Invalid save data: ${e.message?.take(120) ?: "parse error"}"
        } catch (e: IllegalArgumentException) {
            return "Invalid save data: ${e.message?.take(120) ?: "parse error"}"
        }
        val sanitized = SystemEngine.migrate(parsed).copy(
            player = parsed.player.copy(
                level = parsed.player.level.coerceAtLeast(1),
                xp = parsed.player.xp.coerceAtLeast(0),
                statPoints = parsed.player.statPoints.coerceAtLeast(0),
                hunterName = parsed.player.hunterName.ifBlank { DefaultData.DEFAULT_NAME }
            ),
            penaltyPool = parsed.penaltyPool.ifEmpty { DefaultData.penaltyPool() }
        )
        update { sanitized }
        return null
    }

    suspend fun reset(): SaveData = update { SystemEngine.newSave(LocalDate.now()) }

    private fun decodeOrDefault(raw: String?): SaveData {
        if (raw.isNullOrBlank()) return SystemEngine.newSave(LocalDate.now())
        return try {
            SystemEngine.migrate(json.decodeFromString(SaveData.serializer(), raw))
        } catch (e: SerializationException) {
            SystemEngine.newSave(LocalDate.now())
        } catch (e: IllegalArgumentException) {
            SystemEngine.newSave(LocalDate.now())
        }
    }

    companion object {
        private val SAVE_KEY = stringPreferencesKey("save_json_v1")

        val json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            coerceInputValues = true
            isLenient = true
        }
    }
}
