package com.kk.silomonitor.viewmodel

import android.app.Application
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kk.silomonitor.FarmLocation
import com.kk.silomonitor.data.DemoMcu
import com.kk.silomonitor.data.DemoSilo
import com.kk.silomonitor.data.local.AppDatabase
import com.kk.silomonitor.data.local.SiloRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class AppMode { ALPHA, BETA, PROD }

class SiloViewModel(
    application: Application,
    private val repository: SiloRepository,
    private val sharedPrefs: SharedPreferences
) : AndroidViewModel(application) {

    val locations = mutableStateListOf<FarmLocation>()
    val mcus = mutableStateListOf<DemoMcu>()

    var isPreloading by mutableStateOf(false)
        private set
    var isOfflineMode by mutableStateOf(false)
        private set
    var currentMode by mutableStateOf(AppMode.valueOf(sharedPrefs.getString("APP_MODE", AppMode.PROD.name) ?: AppMode.PROD.name))
        private set
    var isDevModeEnabled by mutableStateOf(sharedPrefs.getBoolean("DEV_MODE", false))
        private set
    var autoLoginEnabled by mutableStateOf(sharedPrefs.getBoolean("AUTO_LOGIN", false))
        private set
    var rememberUser by mutableStateOf(sharedPrefs.getBoolean("REMEMBER_USER", false))
        private set
    var rememberPass by mutableStateOf(sharedPrefs.getBoolean("REMEMBER_PASS", false))
        private set
    var savedUsername by mutableStateOf(sharedPrefs.getString("SAVED_USER", "") ?: "")
        private set
    var savedPassword by mutableStateOf(sharedPrefs.getString("SAVED_PASS", "") ?: "")
        private set

    // --- ZMIENNA JĘZYKOWA (Wewnątrz klasy!) ---
    var appLanguage by mutableStateOf(sharedPrefs.getString("APP_LANGUAGE", "pl") ?: "pl")
        private set

    val timeTravelTimestamps = mutableStateListOf<Long>()
    var timeTravelIndex by mutableIntStateOf(-1)
    var timeTravelFrame by mutableStateOf<DemoSilo?>(null)

    private val syncJobs = mutableMapOf<String, kotlinx.coroutines.Job>()

    init {
        viewModelScope.launch {
            // Wymuszenie języka przy starcie aplikacji
            androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
                androidx.core.os.LocaleListCompat.forLanguageTags(appLanguage)
            )

            repository.ensureDefaultUserExists()
            reinitializeLocations(currentMode)
            refreshUiFromLocalDb()
        }
    }

    // --- FUNKCJA ZMIANY JĘZYKA (Wewnątrz klasy!) ---
    fun updateAppLanguage(langCode: String) {
        appLanguage = langCode
        sharedPrefs.edit { putString("APP_LANGUAGE", langCode) }
        androidx.appcompat.app.AppCompatDelegate.setApplicationLocales(
            androidx.core.os.LocaleListCompat.forLanguageTags(langCode)
        )
    }

    private suspend fun refreshUiFromLocalDb() {
        val mappedMcus = repository.getMcusFromLocalDatabase()

        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
            mcus.clear()
            mcus.addAll(mappedMcus)

            val knownLocIds = locations.map { it.id }.toSet()
            val mcuLocIds = mappedMcus.map { it.locationId }.toSet()

            val missingLocs = mcuLocIds - knownLocIds
            missingLocs.forEach { locId ->
                val locName = when(locId) {
                    "LOC_001" -> "Poznań - Stacja R&D"
                    "LOC_002" -> "Toruń - Magazyn Główny"
                    "LOC_EXTREME" -> "Stacja Ekstremalna (Pożary)"
                    "LOC_WARN" -> "Magazyn Wschód (Ostrzeżenia)"
                    "LOC_CALM" -> "Silosy Główne (Stabilne)"
                    else -> "Lokalizacja $locId"
                }
                locations.add(FarmLocation(locId, locName))
            }
        }
    }

    fun updateOfflineMode(offline: Boolean) { isOfflineMode = offline }

    fun preloadDataFromBackend(onComplete: () -> Unit) {
        isPreloading = true
        viewModelScope.launch {
            try {
                repository.fetchAndSaveBackendData(currentMode, null)
                updateOfflineMode(false)
            } catch (e: Exception) {
                if (currentMode == AppMode.PROD) updateOfflineMode(true)
                println("SiloMonitor Preload Error: ${e.message}")
            } finally {
                refreshUiFromLocalDb()
                delay(if (currentMode == AppMode.PROD) 500 else 700)
                isPreloading = false
                onComplete()
            }
        }
    }

    fun fetchMcusFromServer(locationId: String) {
        if (currentMode != AppMode.PROD) return

        syncJobs[locationId]?.cancel()

        syncJobs[locationId] = viewModelScope.launch {
            refreshUiFromLocalDb()
            try {
                repository.fetchAndSaveBackendData(currentMode, locationId)
                updateOfflineMode(false)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                updateOfflineMode(true)
                println("SiloMonitor Sync Error: ${e.message}")
            }
            refreshUiFromLocalDb()
        }
    }

    fun addScannedMcuToLocation(locationId: String, jsonString: String) {
        viewModelScope.launch {
            try {
                repository.saveScannedMcu(locationId, jsonString)
                refreshUiFromLocalDb()
            } catch (e: Exception) {
                println("SiloMonitor Error: Błąd skanera QR: ${e.message}")
            }
        }
    }

    fun openSiloHistory(siloId: String, name: String) {
        viewModelScope.launch {
            val timestamps = repository.getTimestampsForSilo(siloId)
            timeTravelTimestamps.clear()
            timeTravelTimestamps.addAll(timestamps)
            if (timeTravelTimestamps.isNotEmpty()) {
                timeTravelIndex = timeTravelTimestamps.lastIndex
                stepTime(false, siloId, name, forceLoadCurrent = true)
            }
        }
    }

    fun stepTime(forward: Boolean, siloId: String, siloName: String, forceLoadCurrent: Boolean = false) {
        if (timeTravelTimestamps.isEmpty()) return
        val newIndex = if (forceLoadCurrent) timeTravelIndex else if (forward) timeTravelIndex + 1 else timeTravelIndex - 1
        if (newIndex in timeTravelTimestamps.indices) {
            timeTravelIndex = newIndex
            viewModelScope.launch {
                timeTravelFrame = repository.getSiloFrameAtTime(siloId, siloName, timeTravelTimestamps[newIndex])
            }
        }
    }

    fun closeSiloHistory() {
        timeTravelTimestamps.clear()
        timeTravelIndex = -1
        timeTravelFrame = null
    }

    fun purgeDatabase() {
        viewModelScope.launch {
            repository.purgeDatabase()
            repository.ensureDefaultUserExists()
            mcus.clear()
            locations.clear()
            sharedPrefs.edit { remove("SAVED_LOCATIONS") }
            reinitializeLocations(currentMode)
            timeTravelFrame = null
        }
    }

    fun setAppMode(mode: AppMode) {
        currentMode = mode
        sharedPrefs.edit { putString("APP_MODE", mode.name) }
        reinitializeLocations(mode)
        viewModelScope.launch {
            refreshUiFromLocalDb()
        }
    }

    private fun reinitializeLocations(mode: AppMode) {
        locations.clear()
        if (mode == AppMode.PROD) {
            val savedLocsString = sharedPrefs.getString("SAVED_LOCATIONS", "") ?: ""

            if (savedLocsString.isNotBlank()) {
                val locIds = savedLocsString.split(",")
                for (id in locIds) {
                    val name = sharedPrefs.getString("ALIAS_LOC_$id", "Lokalizacja $id") ?: "Lokalizacja $id"
                    locations.add(FarmLocation(id, name))
                }
            } else {
                locations.add(FarmLocation("LOC_001", "Poznań - Stacja R&D"))
                locations.add(FarmLocation("LOC_002", "Toruń - Magazyn Główny"))
                sharedPrefs.edit {
                    putString("SAVED_LOCATIONS", "LOC_001,LOC_002")
                    putString("ALIAS_LOC_LOC_001", "Poznań - Stacja R&D")
                    putString("ALIAS_LOC_LOC_002", "Toruń - Magazyn Główny")
                }
            }
        } else if (mode == AppMode.BETA) {
            locations.add(FarmLocation("LOC_EXTREME", "Stacja Ekstremalna (Pożary)"))
            locations.add(FarmLocation("LOC_WARN", "Magazyn Wschód (Ostrzeżenia)"))
            locations.add(FarmLocation("LOC_CALM", "Silosy Główne (Stabilne)"))
        } else if (mode == AppMode.ALPHA) {
            locations.add(FarmLocation("LOC_CALM", "Silosy Główne (Stabilne)"))
        }
    }

    fun toggleDevMode(enabled: Boolean) { isDevModeEnabled = enabled; sharedPrefs.edit { putBoolean("DEV_MODE", enabled) } }
    fun setAutoLogin(enabled: Boolean) { autoLoginEnabled = enabled; sharedPrefs.edit { putBoolean("AUTO_LOGIN", enabled) } }
    fun setRememberMe(user: Boolean, pass: Boolean) { rememberUser = user; rememberPass = pass; sharedPrefs.edit { putBoolean("REMEMBER_USER", user); putBoolean("REMEMBER_PASS", pass) } }
    fun saveCredentials(user: String, pass: String) { savedUsername = user; savedPassword = pass; sharedPrefs.edit { putString("SAVED_USER", user); putString("SAVED_PASS", pass) } }
    fun addLocation(name: String) { val newId = "L_${System.currentTimeMillis()}"; locations.add(FarmLocation(newId, name)); sharedPrefs.edit { putString("ALIAS_LOC_$newId", name); putString("SAVED_LOCATIONS", locations.joinToString(",") { it.id }) } }
    fun deleteLocation(locationId: String) { locations.removeAll { it.id == locationId }; sharedPrefs.edit { putString("SAVED_LOCATIONS", locations.joinToString(",") { it.id }); remove("ALIAS_LOC_$locationId") } }
    fun updateLocationAlias(locationId: String, newAlias: String) { val index = locations.indexOfFirst { it.id == locationId }; if (index != -1) { locations[index] = locations[index].copy(name = newAlias); sharedPrefs.edit { putString("ALIAS_LOC_$locationId", newAlias) } } }
    fun updateMcuDetails(mcuId: String, newName: String, newLocationId: String) { sharedPrefs.edit { putString("ALIAS_MCU_$mcuId", newName); putString("LOCATION_MCU_$mcuId", newLocationId) }; viewModelScope.launch { refreshUiFromLocalDb() } }
    @Suppress("UNUSED_PARAMETER")
    fun updateSiloAlias(mcuId: String, siloId: String, newAlias: String) { sharedPrefs.edit { putString("ALIAS_SILO_$siloId", newAlias) }; viewModelScope.launch { refreshUiFromLocalDb() } }
}

class SiloViewModelFactory(private val application: Application, private val sharedPrefs: SharedPreferences) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(SiloViewModel::class.java)) {
            val database = AppDatabase.getDatabase(application)
            val repository = SiloRepository(database.siloDao(), sharedPrefs)
            return SiloViewModel(application, repository, sharedPrefs) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}