package com.kbseyam.prayertimes.feature.savedcities.domain.usecase

import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.CalculationConfig
import com.kbseyam.prayertimes.core.model.CountryPreset
import com.kbseyam.prayertimes.core.model.LocationData
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import com.kbseyam.prayertimes.feature.savedcities.domain.model.SavedCitySchedule
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject

class ObserveSavedCitiesSchedulesUseCase @Inject constructor(
    private val savedCitiesRepository: SavedCitiesRepository,
    private val prayerCalculator: PrayerCalculator,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    operator fun invoke(
        dayOffsetFlow: Flow<Long>,
        recalculationTriggerFlow: Flow<Instant>,
    ): Flow<List<SavedCitySchedule>> {
        return combine(
            savedCitiesRepository.observeSavedCities(),
            savedCitiesRepository.observeUserPreferences(),
            dayOffsetFlow,
            recalculationTriggerFlow,
        ) { cities, userPreferences, dayOffset, referenceInstant ->
            cities.map { city ->
                calculateCitySchedule(
                    city = city,
                    userPreferences = userPreferences,
                    dayOffset = dayOffset,
                    referenceInstant = referenceInstant,
                )
            }
        }.flowOn(ioDispatcher)
    }

    fun calculateCitySchedule(
        city: CityEntity,
        userPreferences: UserPreferences,
        dayOffset: Long,
        referenceInstant: Instant,
    ): SavedCitySchedule {
        val cityZoneId = runCatching { ZoneId.of(city.timezone) }
            .getOrElse { ZoneId.systemDefault() }
        val homeZoneId = userPreferences.locationData.getZoneId()

        val cityLocalDate = referenceInstant.atZone(cityZoneId).toLocalDate()
        val targetDate = cityLocalDate.plusDays(dayOffset)
        val homeToday = referenceInstant.atZone(homeZoneId).toLocalDate()
        val dayDifferenceFromHome = ChronoUnit.DAYS.between(homeToday, cityLocalDate)

        val cityOffsetSeconds = cityZoneId.rules.getOffset(referenceInstant).totalSeconds
        val homeOffsetSeconds = homeZoneId.rules.getOffset(referenceInstant).totalSeconds
        val timezoneOffsetDeltaSeconds = cityOffsetSeconds - homeOffsetSeconds

        val englishCountryName = city.getLocalizedCountryName(Locale.ENGLISH)
        val preset = CountryPreset.forCountry(
            countryName = englishCountryName,
            countryCode = city.country,
        )
        val cityConfig = CalculationConfig(
            method = preset.method,
            asrJuristic = preset.madhab,
            highLatitudeRule = userPreferences.calculationConfig.highLatitudeRule,
            hijriOffsetDays = userPreferences.calculationConfig.hijriOffsetDays,
        )
        val cityLocationData = LocationData(
            latitude = city.latitude,
            longitude = city.longitude,
            cityName = city.nameEn,
            countryName = englishCountryName,
            timeZoneId = city.timezone,
            isCustomLocation = true,
            cityNameAr = city.nameAr,
            countryCode = city.country,
            elevation = city.elevation,
        )
        val schedule = prayerCalculator.calculateSchedule(
            date = targetDate,
            locationData = cityLocationData,
            config = cityConfig,
            referenceInstant = referenceInstant,
        )

        val isPrimaryCity = !userPreferences.userLocation.isAutoGps &&
            userPreferences.savedManualCity?.cityId == city.id

        return SavedCitySchedule(
            city = city,
            schedule = schedule,
            preset = preset,
            cityLocalDate = cityLocalDate,
            dayDifferenceFromHome = dayDifferenceFromHome,
            timezoneOffsetDeltaSeconds = timezoneOffsetDeltaSeconds,
            isPrimaryCity = isPrimaryCity,
        )
    }
}
