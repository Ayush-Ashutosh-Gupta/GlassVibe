package com.aagstudios.glassvibe.repository

import android.content.Context
import android.location.Geocoder
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.aagstudios.glassvibe.model.CryptoAssetQuote
import com.aagstudios.glassvibe.model.RealCryptoInfo
import com.aagstudios.glassvibe.model.RealWeatherInfo
import com.aagstudios.glassvibe.model.WeatherForecastDay
import com.aagstudios.glassvibe.model.WeatherForecastHour
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Fetches real meteorological data from Open-Meteo (free, open API without API key)
 * and real cryptocurrency rates from CoinGecko Public API with aggressive caching
 * to avoid unnecessary network polling and preserve battery.
 */
object NetworkDataRepository {

    private const val WEATHER_CACHE_TTL_MS = 20 * 60 * 1000L // 20 minutes
    private const val CRYPTO_CACHE_TTL_MS = 10 * 60 * 1000L  // 10 minutes

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun fetchWeatherForCity(context: Context, cityQuery: String): RealWeatherInfo = withContext(Dispatchers.IO) {
        val trimmed = cityQuery.trim()
        if (trimmed.isEmpty()) return@withContext UserPreferencesRepository.getCachedWeather(context)
        if (!isOnline(context)) {
            return@withContext UserPreferencesRepository.getCachedWeather(context).copy(
                isStaleOrOffline = true,
                conditionLabel = "Offline • Cached"
            )
        }
        try {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            val geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json"
            val geoJson = getJson(geoUrl)
            val results = geoJson?.optJSONArray("results")
            if (results != null && results.length() > 0) {
                val first = results.getJSONObject(0)
                val name = first.optString("name", trimmed)
                val lat = first.getDouble("latitude")
                val lon = first.getDouble("longitude")
                UserPreferencesRepository.saveWeatherLocation(context, name, lat, lon)
                return@withContext fetchWeather(context, name, lat, lon, force = true)
            }
        } catch (_: Exception) {
        }
        UserPreferencesRepository.getCachedWeather(context)
    }

    suspend fun fetchWeatherFromDeviceLocation(context: Context): RealWeatherInfo = withContext(Dispatchers.IO) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            @Suppress("MissingPermission")
            val loc = lm?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: lm?.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            if (loc != null) {
                var cityName = "Current Area"
                try {
                    @Suppress("DEPRECATION")
                    val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
                    if (!addresses.isNullOrEmpty()) {
                        cityName = addresses[0].locality ?: addresses[0].subAdminArea ?: addresses[0].adminArea ?: "Local Area"
                    }
                } catch (_: Exception) {}
                UserPreferencesRepository.saveWeatherLocation(context, cityName, loc.latitude, loc.longitude)
                return@withContext fetchWeather(context, cityName, loc.latitude, loc.longitude, force = true)
            }
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
        UserPreferencesRepository.getCachedWeather(context)
    }

    suspend fun refreshWeatherIfNeeded(context: Context, force: Boolean = false): RealWeatherInfo = withContext(Dispatchers.IO) {
        val cached = UserPreferencesRepository.getCachedWeather(context)
        val savedLoc = UserPreferencesRepository.getSavedWeatherLocation(context) ?: return@withContext cached
        val now = System.currentTimeMillis()
        if (!force && cached.isConfigured && (now - cached.lastUpdatedMs) < WEATHER_CACHE_TTL_MS) {
            return@withContext cached
        }
        fetchWeather(context, savedLoc.first, savedLoc.second, savedLoc.third, force)
    }

    suspend fun updateWeatherFromCoordinates(context: Context, lat: Double, lon: Double): RealWeatherInfo = withContext(Dispatchers.IO) {
        var cityName = "Current Area"
        try {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lon, 1)
            if (!addresses.isNullOrEmpty()) {
                cityName = addresses[0].locality ?: addresses[0].subAdminArea ?: addresses[0].adminArea ?: "Local Area"
            }
        } catch (_: Exception) {}
        UserPreferencesRepository.saveWeatherLocation(context, cityName, lat, lon)
        fetchWeather(context, cityName, lat, lon, force = true)
    }

    suspend fun refreshAllIfStale(context: Context, force: Boolean = false) {
        refreshWeatherIfNeeded(context, force)
        refreshCryptoIfNeeded(context, force)
    }

    private fun fetchWeather(
        context: Context,
        cityName: String,
        lat: Double,
        lon: Double,
        force: Boolean
    ): RealWeatherInfo {
        val cached = UserPreferencesRepository.getCachedWeather(context)
        if (!isOnline(context)) {
            return if (cached.isConfigured) {
                cached.copy(isStaleOrOffline = true)
            } else {
                RealWeatherInfo(cityName = cityName, latitude = lat, longitude = lon, conditionLabel = "Offline", isConfigured = true, isStaleOrOffline = true)
            }
        }

        return try {
            val weatherUrl = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,surface_pressure,wind_speed_10m,wind_direction_10m" +
                "&hourly=temperature_2m,weather_code,precipitation_probability,uv_index" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max" +
                "&timezone=auto&forecast_days=7"

            val json = getJson(weatherUrl) ?: return cached
            val current = json.getJSONObject("current")
            val daily = json.getJSONObject("daily")
            val hourly = json.getJSONObject("hourly")

            val temp = current.optDouble("temperature_2m", 0.0).roundToInt()
            val appTemp = current.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
            val humidity = current.optInt("relative_humidity_2m", 50)
            val pressure = current.optDouble("surface_pressure", 1013.0).roundToInt()
            val wind = current.optDouble("wind_speed_10m", 0.0).roundToInt()
            val windDir = current.optInt("wind_direction_10m", 0)
            val code = current.optInt("weather_code", 0)

            val highArr = daily.getJSONArray("temperature_2m_max")
            val lowArr = daily.getJSONArray("temperature_2m_min")
            val codeArr = daily.getJSONArray("weather_code")
            val timeArr = daily.getJSONArray("time")
            val sunriseArr = daily.getJSONArray("sunrise")
            val sunsetArr = daily.getJSONArray("sunset")
            val uvDailyArr = daily.optJSONArray("uv_index_max")

            val sunriseStr = sunriseArr.optString(0, "").substringAfter("T", "--:--").take(5)
            val sunsetStr = sunsetArr.optString(0, "").substringAfter("T", "--:--").take(5)

            val hTimeArr = hourly.getJSONArray("time")
            val hTempArr = hourly.getJSONArray("temperature_2m")
            val hCodeArr = hourly.getJSONArray("weather_code")
            val hPrecipArr = hourly.optJSONArray("precipitation_probability")
            val hUvArr = hourly.optJSONArray("uv_index")

            val currentHourPrefix = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US).format(Date())
            var startIdx = 0
            for (i in 0 until hTimeArr.length()) {
                if (hTimeArr.getString(i).startsWith(currentHourPrefix)) {
                    startIdx = i
                    break
                }
            }

            val hourlyList = mutableListOf<WeatherForecastHour>()
            for (i in startIdx until minOf(startIdx + 8, hTimeArr.length())) {
                val lbl = hTimeArr.getString(i).substringAfter("T").take(5)
                hourlyList.add(
                    WeatherForecastHour(
                        hourLabel = lbl,
                        tempC = hTempArr.getDouble(i).roundToInt(),
                        weatherCode = hCodeArr.getInt(i)
                    )
                )
            }

            val precipProb = if (hPrecipArr != null && startIdx < hPrecipArr.length()) hPrecipArr.optInt(startIdx, 0) else 0
            val uvNow = if (hUvArr != null && startIdx < hUvArr.length()) hUvArr.optDouble(startIdx, 0.0).toFloat()
            else uvDailyArr?.optDouble(0, 0.0)?.toFloat() ?: 0f

            val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val shortDayFmt = SimpleDateFormat("EEE", Locale.US)
            val weeklyList = mutableListOf<WeatherForecastDay>()
            for (i in 0 until minOf(7, timeArr.length())) {
                val parsed = try { dayFmt.parse(timeArr.getString(i)) } catch (_: Exception) { null }
                val dayLbl = if (i == 0) "Today" else if (parsed != null) shortDayFmt.format(parsed) else "D+$i"
                weeklyList.add(
                    WeatherForecastDay(
                        dayLabel = dayLbl,
                        highC = highArr.getDouble(i).roundToInt(),
                        lowC = lowArr.getDouble(i).roundToInt(),
                        weatherCode = codeArr.getInt(i)
                    )
                )
            }

            // Optional Air Quality fetch (non-fatal)
            var aqiUs: Int? = null
            try {
                val aqiUrl = "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=$lat&longitude=$lon&current=us_aqi"
                val aqiJson = getJson(aqiUrl)
                aqiUs = aqiJson?.optJSONObject("current")?.optInt("us_aqi")
            } catch (_: Exception) {}

            val info = RealWeatherInfo(
                cityName = cityName,
                latitude = lat,
                longitude = lon,
                temperatureC = temp,
                apparentTempC = appTemp,
                highTempC = highArr.optDouble(0, temp.toDouble()).roundToInt(),
                lowTempC = lowArr.optDouble(0, temp.toDouble()).roundToInt(),
                humidityPercent = humidity,
                windSpeedKmh = wind,
                windDirectionDeg = windDir,
                pressureHpa = pressure,
                uvIndex = uvNow,
                aqiUs = aqiUs,
                precipitationProb = precipProb,
                weatherCode = code,
                conditionLabel = mapWmoCode(code),
                sunriseTime = sunriseStr,
                sunsetTime = sunsetStr,
                hourly = hourlyList,
                weekly = weeklyList,
                lastUpdatedMs = System.currentTimeMillis(),
                isConfigured = true,
                isStaleOrOffline = false
            )
            UserPreferencesRepository.saveWeatherCache(context, info)
            info
        } catch (_: Exception) {
            if (cached.isConfigured) cached.copy(isStaleOrOffline = true) else cached
        }
    }

    suspend fun refreshCryptoIfNeeded(context: Context, force: Boolean = false): RealCryptoInfo = withContext(Dispatchers.IO) {
        val cached = UserPreferencesRepository.getCachedCrypto(context)
        val now = System.currentTimeMillis()
        if (!force && cached.quotes.isNotEmpty() && (now - cached.lastUpdatedMs) < CRYPTO_CACHE_TTL_MS) {
            return@withContext cached
        }
        if (!isOnline(context)) {
            return@withContext if (cached.quotes.isNotEmpty()) {
                cached.copy(statusText = "Offline • Cached")
            } else {
                RealCryptoInfo(statusText = "Offline • Connect to fetch prices")
            }
        }
        try {
            val url = "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,solana&vs_currencies=usd&include_24hr_change=true"
            val json = getJson(url) ?: return@withContext cached
            val list = mutableListOf<CryptoAssetQuote>()
            json.optJSONObject("bitcoin")?.let {
                list.add(CryptoAssetQuote("BTC", "Bitcoin", it.optDouble("usd", 0.0), it.optDouble("usd_24h_change", 0.0)))
            }
            json.optJSONObject("ethereum")?.let {
                list.add(CryptoAssetQuote("ETH", "Ethereum", it.optDouble("usd", 0.0), it.optDouble("usd_24h_change", 0.0)))
            }
            json.optJSONObject("solana")?.let {
                list.add(CryptoAssetQuote("SOL", "Solana", it.optDouble("usd", 0.0), it.optDouble("usd_24h_change", 0.0)))
            }
            if (list.isNotEmpty()) {
                val updated = RealCryptoInfo(
                    quotes = list,
                    lastUpdatedMs = System.currentTimeMillis(),
                    statusText = "CoinGecko Live"
                )
                UserPreferencesRepository.saveCryptoCache(context, updated)
                return@withContext updated
            }
        } catch (_: Exception) {
        }
        cached
    }

    private fun getJson(url: String): JSONObject? {
        val req = Request.Builder().url(url).header("User-Agent", "GlassVibeAndroid/2.0").build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            return JSONObject(body)
        }
    }

    fun mapWmoCode(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1 -> "Mainly Clear"
        2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        61, 63, 65 -> "Rain"
        71, 73, 75 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        95, 96, 99 -> "Thunderstorm"
        else -> "Fair"
    }
}
