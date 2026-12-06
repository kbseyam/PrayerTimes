package com.kbseyam.prayertimes.feature.savedcities.domain.usecase

import com.kbseyam.prayertimes.core.data.repository.SavedCitiesRepository
import com.kbseyam.prayertimes.core.database.entity.CityEntity
import com.kbseyam.prayertimes.core.model.AsrJuristic
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.core.model.SavedManualCity
import com.kbseyam.prayertimes.core.model.UserLocation
import com.kbseyam.prayertimes.core.model.UserPreferences
import com.kbseyam.prayertimes.core.prayer.HijriOffsetProvider
import com.kbseyam.prayertimes.core.prayer.PrayerCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate

class ObserveSavedCitiesSchedulesUseCaseTest {

    private lateinit var fakeRepository: FakeSavedCitiesRepoForUseCase
    private lateinit var useCase: ObserveSavedCitiesSchedulesUseCase

    private val tokyo = CityEntity(
        id = 1850147,
        nameAr = "طوكيو",
        nameEn = "Tokyo",
        searchAliases = "Tokyo",
        country = "JP",
        latitude = 35.6895,
        longitude = 139.6917,
        elevation = 40,
        timezone = "Asia/Tokyo",
        population = 8336599,
    )

    private val karachi = CityEntity(
        id = 1174872,
        nameAr = "كراتشي",
        nameEn = "Karachi",
        searchAliases = "Karachi",
        country = "PK",
        latitude = 24.8607,
        longitude = 67.0011,
        elevation = 8,
        timezone = "Asia/Karachi",
        population = 11624219,
    )

    private val newYork = CityEntity(
        id = 5128581,
        nameAr = "نيويورك",
        nameEn = "New York",
        searchAliases = "New York",
        country = "US",
        latitude = 40.7128,
        longitude = -74.0060,
        elevation = 10,
        timezone = "America/New_York",
        population = 8175133,
    )

    @Before
    fun setUp() {
        fakeRepository = FakeSavedCitiesRepoForUseCase()
        val hijriOffsetProvider = object : HijriOffsetProvider {
            override fun getHijrahDate(localDate: LocalDate, offsetDays: Int): HijrahDate {
                return HijrahChronology.INSTANCE.date(localDate.plusDays(offsetDays.toLong()))
            }

            override fun getFormattedHijriDate(localDate: LocalDate, offsetDays: Int): String {
                return "1448 AH"
            }
        }
        useCase = ObserveSavedCitiesSchedulesUseCase(
            savedCitiesRepository = fakeRepository,
            prayerCalculator = PrayerCalculator(hijriOffsetProvider),
            ioDispatcher = Dispatchers.Unconfined,
        )
    }

    @Test
    fun calculateCitySchedule_computesDayDifferenceAndTimezoneDeltaAcrossDateLine() {
        // 2026-12-04T20:00:00Z -> Makkah (UTC+3) is Dec 4 23:00; Tokyo (UTC+9) is Dec 5 05:00; NY (UTC-5) is Dec 4 15:00
        val referenceInstant = Instant.parse("2026-12-04T20:00:00Z")
        val prefs = UserPreferences(
            userLocation = UserLocation.MAKKAH_DEFAULT,
            locationData = UserLocation.MAKKAH_DEFAULT.toLocationData(),
        )

        val tokyoSchedule = useCase.calculateCitySchedule(
            city = tokyo,
            userPreferences = prefs,
            dayOffset = 0L,
            referenceInstant = referenceInstant,
        )
        assertEquals(LocalDate.of(2026, 12, 5), tokyoSchedule.cityLocalDate)
        assertEquals(1L, tokyoSchedule.dayDifferenceFromHome)
        assertEquals(6 * 3600, tokyoSchedule.timezoneOffsetDeltaSeconds)

        val nySchedule = useCase.calculateCitySchedule(
            city = newYork,
            userPreferences = prefs,
            dayOffset = 0L,
            referenceInstant = referenceInstant,
        )
        assertEquals(LocalDate.of(2026, 12, 4), nySchedule.cityLocalDate)
        assertEquals(0L, nySchedule.dayDifferenceFromHome)
        assertEquals(-8 * 3600, nySchedule.timezoneOffsetDeltaSeconds)
    }

    @Test
    fun calculateCitySchedule_appliesCountrySpecificPresetAndDayOffset() {
        val referenceInstant = Instant.parse("2026-12-04T10:00:00Z")
        val prefs = UserPreferences(
            userLocation = UserLocation.MAKKAH_DEFAULT,
            locationData = UserLocation.MAKKAH_DEFAULT.toLocationData(),
        )

        val karachiTomorrow = useCase.calculateCitySchedule(
            city = karachi,
            userPreferences = prefs,
            dayOffset = 1L,
            referenceInstant = referenceInstant,
        )

        assertEquals(CalculationMethod.KARACHI, karachiTomorrow.preset.method)
        assertEquals(AsrJuristic.HANAFI, karachiTomorrow.preset.madhab)
        assertEquals(LocalDate.of(2026, 12, 4), karachiTomorrow.cityLocalDate)
        assertEquals(LocalDate.of(2026, 12, 5), karachiTomorrow.schedule.date)
    }

    @Test
    fun calculateCitySchedule_marksPrimaryCityOnlyWhenManualModeMatchesCityId() {
        val referenceInstant = Instant.parse("2026-12-04T10:00:00Z")
        val savedManual = SavedManualCity(
            cityId = karachi.id,
            cityNameAr = karachi.nameAr,
            cityNameEn = karachi.nameEn,
            countryCode = karachi.country,
            latitude = karachi.latitude,
            longitude = karachi.longitude,
            elevation = karachi.elevation,
            timeZoneId = karachi.timezone,
        )

        val manualPrefs = UserPreferences(
            userLocation = savedManual.toUserLocation(isAutoGps = false),
            savedManualCity = savedManual,
            locationData = savedManual.toUserLocation(isAutoGps = false).toLocationData(),
        )
        assertTrue(useCase.calculateCitySchedule(karachi, manualPrefs, 0L, referenceInstant).isPrimaryCity)
        assertFalse(useCase.calculateCitySchedule(tokyo, manualPrefs, 0L, referenceInstant).isPrimaryCity)

        val autoGpsPrefs = manualPrefs.copy(
            userLocation = manualPrefs.userLocation.copy(isAutoGps = true),
        )
        assertFalse(useCase.calculateCitySchedule(karachi, autoGpsPrefs, 0L, referenceInstant).isPrimaryCity)
    }

    @Test
    fun invoke_emitsUpdatedSchedulesWhenDayOffsetOrSavedCitiesChange() = runBlocking {
        fakeRepository.citiesFlow.value = listOf(tokyo, newYork)
        val dayOffsetFlow = MutableStateFlow(0L)
        val triggerFlow = MutableStateFlow(Instant.parse("2026-12-04T10:00:00Z"))

        val schedulesFlow = useCase(dayOffsetFlow, triggerFlow)

        val dayZero = schedulesFlow.first()
        assertEquals(listOf(tokyo.id, newYork.id), dayZero.map { it.city.id })
        assertEquals(LocalDate.of(2026, 12, 4), dayZero[0].schedule.date)

        dayOffsetFlow.value = 2L
        val dayTwo = schedulesFlow.first()
        assertEquals(LocalDate.of(2026, 12, 6), dayTwo[0].schedule.date)
        assertEquals(LocalDate.of(2026, 12, 6), dayTwo[1].schedule.date)
    }
}

private class FakeSavedCitiesRepoForUseCase : SavedCitiesRepository {
    val citiesFlow = MutableStateFlow<List<CityEntity>>(emptyList())
    val prefsFlow = MutableStateFlow(UserPreferences())

    override fun observeSavedCityIds(): Flow<List<Int>> = citiesFlow.map { list -> list.map { it.id } }
    override fun observeSavedCities(): Flow<List<CityEntity>> = citiesFlow
    override fun observeUserPreferences(): Flow<UserPreferences> = prefsFlow
    override suspend fun addSavedCity(cityId: Int) {}
    override suspend fun removeSavedCity(cityId: Int) {}
    override suspend fun moveSavedCity(cityId: Int, moveUp: Boolean) {}
    override suspend fun selectPrimaryManualCity(city: CityEntity) {}
}
