package com.manicpanic82.survivor.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.manicpanic82.survivor.domain.environment.CachedWeather
import com.manicpanic82.survivor.domain.environment.WeatherCacheStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject

private val Context.weatherDataStore by preferencesDataStore(name = "survivor_weather")

/**
 * DataStore-backed cached weather snapshot (key `weather_cache_json`, JSON string).
 * No writer/network exists this stage: this only persists a snapshot if one is ever supplied,
 * and [CachedOnlyWeatherProvider] reports it stale/unavailable honestly.
 */
class DataStoreWeatherCache(context: Context) : WeatherCacheStore {
    private val store = context.applicationContext.weatherDataStore

    override suspend fun load(): CachedWeather? {
        val raw = runCatching { store.data.first() }.getOrNull() ?: return null
        val json = raw[KEY] ?: return null
        return decode(json)
    }

    override suspend fun save(weather: CachedWeather) {
        store.edit { prefs -> prefs[KEY] = encode(weather) }
    }

    private fun encode(w: CachedWeather): String = JSONObject().apply {
        put("description", w.description)
        if (w.temperatureC != null) put("temperatureC", w.temperatureC)
        put("fetchedAtEpochMs", w.fetchedAtEpochMs)
        put("source", w.source)
    }.toString()

    private fun decode(json: String): CachedWeather? = try {
        val o = JSONObject(json)
        CachedWeather(
            description = o.optString("description"),
            temperatureC = if (o.has("temperatureC")) o.optDouble("temperatureC") else null,
            fetchedAtEpochMs = o.optLong("fetchedAtEpochMs"),
            source = o.optString("source"),
        )
    } catch (e: Exception) { null }

    private companion object { val KEY = stringPreferencesKey("weather_cache_json") }
}
