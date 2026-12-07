package com.chymaster.octopusagiledashboard.core.di

import android.content.Context
import androidx.room.Room
import com.chymaster.octopusagiledashboard.data.local.OctopusDatabase
import com.chymaster.octopusagiledashboard.data.local.OctopusMigrations
import com.chymaster.octopusagiledashboard.data.local.dao.ConsumptionDao
import com.chymaster.octopusagiledashboard.data.local.dao.SlotPriceDao
import com.chymaster.octopusagiledashboard.data.local.dao.StandingChargeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OctopusDatabase {
        return Room.databaseBuilder(
            context,
            OctopusDatabase::class.java,
            "octopus_database"
        )
            .addMigrations(OctopusMigrations.MIGRATION_2_3, OctopusMigrations.MIGRATION_3_4)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    fun provideSlotPriceDao(database: OctopusDatabase): SlotPriceDao {
        return database.slotPriceDao()
    }

    @Provides
    fun provideConsumptionDao(database: OctopusDatabase): ConsumptionDao {
        return database.consumptionDao()
    }

    @Provides
    fun provideStandingChargeDao(database: OctopusDatabase): StandingChargeDao {
        return database.standingChargeDao()
    }
}
