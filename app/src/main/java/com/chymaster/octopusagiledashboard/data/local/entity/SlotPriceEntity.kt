package com.chymaster.octopusagiledashboard.data.local.entity

import androidx.room.Entity
import androidx.room.Index

/**
 * One half-hour unit rate for one tariff.
 *
 * Every tariff — Agile, Flexible, Cosy, fixed, Go, Tracker — is stored in this
 * identical shape: one row per canonical :00/:30 slot. There is no `validTo`
 * column because a slot is always exactly 30 minutes; the end is derived when
 * mapping to the domain model. The key is `(slotStart, tariffCode)` so the
 * user's tariff history can be cached side by side.
 */
@Entity(
    tableName = "slot_prices",
    primaryKeys = ["slotStart", "tariffCode"],
    indices = [Index(value = ["tariffCode", "slotStart"])]
)
data class SlotPriceEntity(
    val slotStart: Long,  // epoch millis, always % 1_800_000 == 0
    val priceExcVat: Double,
    val priceIncVat: Double,
    val tariffCode: String
)
