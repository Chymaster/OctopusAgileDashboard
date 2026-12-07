package com.chymaster.octopusagiledashboard.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Room migrations.
 *
 * The caches are derived data, but the database also holds the user's cached
 * consumption history — the only offline copy — so schema changes are migrated
 * rather than dropped. `fallbackToDestructiveMigration` remains as a last
 * resort for paths with no migration (e.g. a downgrade).
 */
object OctopusMigrations {

    /**
     * v2 → v3: `agile_prices` and `standing_charges` gain a composite primary
     * key `(validFrom, tariffCode)` so several tariffs can be cached at once
     * (the user's tariff history). Existing rows are preserved; their
     * `tariffCode` values are already valid keys.
     */
    val MIGRATION_2_3: Migration = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            rebuildWithCompositeKey(db, "agile_prices", "priceExcVat", "priceIncVat")
            rebuildWithCompositeKey(db, "standing_charges", "valueExcVat", "valueIncVat")
        }
    }

    /**
     * v3 → v4: unit rates move from raw intervals (`agile_prices`) to
     * canonical half-hour slots (`slot_prices`). Price rows are derived cache
     * and are refetched on demand, so the old table is dropped rather than
     * converted. Consumption (the user's only offline usage history) and
     * standing charges are untouched.
     */
    val MIGRATION_3_4: Migration = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `slot_prices` (
                    `slotStart` INTEGER NOT NULL,
                    `priceExcVat` REAL NOT NULL,
                    `priceIncVat` REAL NOT NULL,
                    `tariffCode` TEXT NOT NULL,
                    PRIMARY KEY(`slotStart`, `tariffCode`)
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_slot_prices_tariffCode_slotStart` " +
                    "ON `slot_prices` (`tariffCode`, `slotStart`)"
            )
            db.execSQL("DROP TABLE IF EXISTS `agile_prices`")
        }
    }

    private fun rebuildWithCompositeKey(
        db: SupportSQLiteDatabase,
        table: String,
        excVatColumn: String,
        incVatColumn: String
    ) {
        val temp = "${table}_new"
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `$temp` (
                `validFrom` INTEGER NOT NULL,
                `validTo` INTEGER NOT NULL,
                `$excVatColumn` REAL NOT NULL,
                `$incVatColumn` REAL NOT NULL,
                `tariffCode` TEXT NOT NULL,
                PRIMARY KEY(`validFrom`, `tariffCode`)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            INSERT OR REPLACE INTO `$temp`
                (`validFrom`, `validTo`, `$excVatColumn`, `$incVatColumn`, `tariffCode`)
            SELECT `validFrom`, `validTo`, `$excVatColumn`, `$incVatColumn`, `tariffCode`
            FROM `$table`
            """.trimIndent()
        )
        db.execSQL("DROP TABLE `$table`")
        db.execSQL("ALTER TABLE `$temp` RENAME TO `$table`")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_${table}_validFrom_validTo` " +
                "ON `$table` (`validFrom`, `validTo`)"
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_${table}_tariffCode` " +
                "ON `$table` (`tariffCode`)"
        )
    }
}
