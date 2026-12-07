package com.chymaster.octopusagiledashboard.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.chymaster.octopusagiledashboard.data.local.dao.ConsumptionDao
import com.chymaster.octopusagiledashboard.data.local.dao.SlotPriceDao
import com.chymaster.octopusagiledashboard.data.local.dao.StandingChargeDao
import com.chymaster.octopusagiledashboard.data.local.entity.ConsumptionEntity
import com.chymaster.octopusagiledashboard.data.local.entity.SlotPriceEntity
import com.chymaster.octopusagiledashboard.data.local.entity.StandingChargeEntity

@Database(
    entities = [SlotPriceEntity::class, ConsumptionEntity::class, StandingChargeEntity::class],
    version = 4,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class OctopusDatabase : RoomDatabase() {
    abstract fun slotPriceDao(): SlotPriceDao
    abstract fun consumptionDao(): ConsumptionDao
    abstract fun standingChargeDao(): StandingChargeDao
}
