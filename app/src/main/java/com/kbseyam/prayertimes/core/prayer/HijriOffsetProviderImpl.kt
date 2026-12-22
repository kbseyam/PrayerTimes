package com.kbseyam.prayertimes.core.prayer

import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HijriOffsetProviderImpl @Inject constructor() : HijriOffsetProvider {

    override fun getHijrahDate(localDate: LocalDate, offsetDays: Int): HijrahDate {
        val adjustedDate = localDate.plusDays(offsetDays.toLong())
        return HijrahChronology.INSTANCE.date(adjustedDate)
    }
}
