package com.webapp.skuad.data.drafts

import androidx.room.TypeConverter
import com.webapp.skuad.ui.scan.usage.UsageReason

class DraftConverters {
    @TypeConverter
    fun fromReason(reason: UsageReason): String = reason.name

    @TypeConverter
    fun toReason(name: String): UsageReason = UsageReason.entries.firstOrNull {
        it.name == name
    } ?: UsageReason.Other
}