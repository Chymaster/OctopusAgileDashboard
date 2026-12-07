package com.chymaster.octopusagiledashboard.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.chymaster.octopusagiledashboard.data.local.entity.SlotPriceEntity

@Dao
interface SlotPriceDao {

    /** Cached slots for one tariff in `[startMillis, endMillis)`. */
    @Query(
        "SELECT * FROM slot_prices WHERE tariffCode = :tariffCode " +
            "AND slotStart >= :startMillis AND slotStart < :endMillis ORDER BY slotStart ASC"
    )
    suspend fun queryForTariff(
        tariffCode: String,
        startMillis: Long,
        endMillis: Long
    ): List<SlotPriceEntity>

    /** Cached slots for any of [tariffCodes] in `[startMillis, endMillis)`. */
    @Query(
        "SELECT * FROM slot_prices WHERE tariffCode IN (:tariffCodes) " +
            "AND slotStart >= :startMillis AND slotStart < :endMillis ORDER BY slotStart ASC"
    )
    suspend fun queryForTariffs(
        tariffCodes: List<String>,
        startMillis: Long,
        endMillis: Long
    ): List<SlotPriceEntity>

    /** Just the cached slot starts for one tariff — coverage checks need no prices. */
    @Query(
        "SELECT slotStart FROM slot_prices WHERE tariffCode = :tariffCode " +
            "AND slotStart >= :startMillis AND slotStart < :endMillis ORDER BY slotStart ASC"
    )
    suspend fun querySlotStartsForTariff(
        tariffCode: String,
        startMillis: Long,
        endMillis: Long
    ): List<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<SlotPriceEntity>)

    @Query("DELETE FROM slot_prices WHERE tariffCode = :tariffCode")
    suspend fun deleteForTariff(tariffCode: String)

    @Query("DELETE FROM slot_prices")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM slot_prices")
    suspend fun totalCount(): Int

    @Query("SELECT MIN(slotStart) FROM slot_prices")
    suspend fun earliestTimestamp(): Long?

    @Query("SELECT MAX(slotStart) FROM slot_prices")
    suspend fun latestTimestamp(): Long?
}
