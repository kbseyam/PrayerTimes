package com.kbseyam.prayertimes.core.database.entity

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.Locale

@Immutable
@Entity(
    tableName = "cities",
    indices = [Index(value = ["population"], name = "idx_population")],
)
data class CityEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int,
    @ColumnInfo(name = "name_ar")
    val nameAr: String?,
    @ColumnInfo(name = "name_en")
    val nameEn: String,
    @ColumnInfo(name = "search_aliases")
    val searchAliases: String,
    @ColumnInfo(name = "country")
    val country: String,
    @ColumnInfo(name = "latitude")
    val latitude: Double,
    @ColumnInfo(name = "longitude")
    val longitude: Double,
    @ColumnInfo(name = "elevation")
    val elevation: Int,
    @ColumnInfo(name = "timezone")
    val timezone: String,
    @ColumnInfo(name = "population")
    val population: Int,
) {
    fun getLocalizedName(locale: Locale = Locale.getDefault()): String {
        val isArabic = locale.language.equals("ar", ignoreCase = true)
        return if (isArabic && !nameAr.isNullOrBlank()) nameAr else nameEn
    }

    fun getLocalizedCountryName(locale: Locale = Locale.getDefault()): String {
        if (country.isBlank()) return ""
        return runCatching {
            Locale.Builder().setRegion(country).build().getDisplayCountry(locale)
        }.getOrDefault(country).ifBlank { country }
    }
}
