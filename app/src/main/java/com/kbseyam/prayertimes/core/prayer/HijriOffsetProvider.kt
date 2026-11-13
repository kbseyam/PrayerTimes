package com.kbseyam.prayertimes.core.prayer

import java.time.LocalDate
import java.time.chrono.HijrahDate

interface HijriOffsetProvider {
    fun getHijrahDate(localDate: LocalDate, offsetDays: Int = 0): HijrahDate
    fun getFormattedHijriDate(localDate: LocalDate, offsetDays: Int = 0): String
}
