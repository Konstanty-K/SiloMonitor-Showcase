package com.kk.silomonitor.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SiloDao {

    // --- 1. ZARZĄDZANIE STRUKTURĄ (USER, MCU, SILOS) ---

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUser(user: UserEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMcus(mcus: List<McuEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSilos(silos: List<SiloEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<SensorReadingEntity>)

    @Query("SELECT * FROM mcus")
    suspend fun getAllMcus(): List<McuEntity>

    @Query("SELECT * FROM silos WHERE mcuId = :mcuId")
    suspend fun getSilosForMcu(mcuId: String): List<SiloEntity>

    @Query("SELECT * FROM silos WHERE mcuId = :mcuId")
    fun getSilosForMcuFlow(mcuId: String): Flow<List<SiloEntity>>

    // --- 2. ZARZĄDZANIE MACIERZĄ (POMIARAMI) ---

    @Query("SELECT COUNT(id) FROM sensor_readings")
    suspend fun getReadingsCount(): Int

    // KLUCZOWE ZAPYTANIE: Wyciąga wyłącznie najświeższą macierz z dziesiątek tysięcy wpisów!
    @Query("""
        SELECT * FROM sensor_readings 
        WHERE siloId = :siloId 
        AND timestamp = (SELECT MAX(timestamp) FROM sensor_readings WHERE siloId = :siloId)
        ORDER BY sensorCol ASC, probeRow ASC
    """)
    suspend fun getLatestMatrixForSilo(siloId: String): List<SensorReadingEntity>

    @Query("DELETE FROM sensor_readings")
    suspend fun clearAllReadings()

    /**
     * ZAPYTANIE AGREGUJĄCE (ŚWIECE) - Przyda się później do wykresów!
     */
    @Query("""
        SELECT 
            strftime('%Y-%m-%d', timestamp / 1000, 'unixepoch') as dateLabel,
            MIN(temperature) as minTemp,
            MAX(temperature) as maxTemp,
            AVG(temperature) as avgTemp
        FROM sensor_readings
        WHERE siloId = :siloId
        GROUP BY dateLabel
        ORDER BY dateLabel ASC
    """)
    suspend fun getDailyAggregatedData(siloId: String): List<SiloDailyStats>

    // --- 3. WEHIKUŁ CZASU (STRONICOWANIE HISTORII) ---

    @Query("SELECT DISTINCT timestamp FROM sensor_readings WHERE siloId = :siloId ORDER BY timestamp ASC")
    suspend fun getTimestampsForSilo(siloId: String): List<Long>

    @Query("""
        SELECT * FROM sensor_readings 
        WHERE siloId = :siloId AND timestamp = :timeMs 
        ORDER BY sensorCol ASC, probeRow ASC
    """)
    suspend fun getMatrixForSiloAtTime(siloId: String, timeMs: Long): List<SensorReadingEntity>

    // DODAJ NOWĄ FUNKCJĘ CZYSZCZĄCĄ CAŁĄ BAZĘ:
    @Query("DELETE FROM mcus")
    suspend fun nukeDatabase()
    // Ponieważ tabele są połączone kluczami obcymi (CASCADE), usunięcie MCU automatycznie usunie też silosy i pomiary!
}

// Klasa pomocnicza dla wyniku agregacji
data class SiloDailyStats(
    val dateLabel: String,
    val minTemp: Double,
    val maxTemp: Double,
    val avgTemp: Double
)