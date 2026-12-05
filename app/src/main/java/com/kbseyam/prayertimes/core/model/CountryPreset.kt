package com.kbseyam.prayertimes.core.model

import androidx.compose.runtime.Immutable
import java.util.Locale

@Immutable
data class CountryPreset(
    val method: CalculationMethod,
    val madhab: AsrJuristic,
) {
    companion object {
        fun forCountry(
            countryName: String,
            countryCode: String = "",
        ): CountryPreset {
            val code = countryCode.uppercase(Locale.ROOT)
            when (code) {
                "SA", "BH", "OM", "YE" -> return CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI)
                "EG", "SD", "LY", "JO", "PS", "LB", "SY", "IQ" ->
                    return CountryPreset(CalculationMethod.EGYPTIAN, AsrJuristic.SHAFI)
                "PK", "IN", "BD", "AF" -> return CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI)
                "AE" -> return CountryPreset(CalculationMethod.DUBAI, AsrJuristic.SHAFI)
                "TR" -> return CountryPreset(CalculationMethod.TURKEY, AsrJuristic.HANAFI)
                "AZ", "UZ", "KZ", "KG", "TJ", "TM", "BA", "AL", "XK" ->
                    return CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.HANAFI)
                "SG", "MY", "ID", "BN" -> return CountryPreset(CalculationMethod.SINGAPORE, AsrJuristic.SHAFI)
                "US", "CA" -> return CountryPreset(CalculationMethod.NORTH_AMERICA, AsrJuristic.SHAFI)
                "KW" -> return CountryPreset(CalculationMethod.KUWAIT, AsrJuristic.SHAFI)
                "QA" -> return CountryPreset(CalculationMethod.QATAR, AsrJuristic.SHAFI)
                "IR" -> return CountryPreset(CalculationMethod.TEHRAN, AsrJuristic.SHAFI)
            }

            val normalized = countryName.lowercase(Locale.ROOT)
            return when {
                normalized.contains("saudi") || normalized.contains("makkah") || normalized.contains("ksa") ||
                    normalized.contains("السعودية") || normalized.contains("مكة") ||
                    normalized.contains("bahrain") || normalized.contains("البحرين") ||
                    normalized.contains("oman") || normalized.contains("عمان") ||
                    normalized.contains("yemen") || normalized.contains("اليمن") ->
                    CountryPreset(CalculationMethod.UMM_AL_QURA, AsrJuristic.SHAFI)

                normalized.contains("egypt") || normalized.contains("مصر") ||
                    normalized.contains("sudan") || normalized.contains("السودان") ||
                    normalized.contains("libya") || normalized.contains("ليبيا") ||
                    normalized.contains("jordan") || normalized.contains("الأردن") ||
                    normalized.contains("palestine") || normalized.contains("فلسطين") ||
                    normalized.contains("lebanon") || normalized.contains("لبنان") ||
                    normalized.contains("syria") || normalized.contains("سوريا") ||
                    normalized.contains("iraq") || normalized.contains("العراق") ->
                    CountryPreset(CalculationMethod.EGYPTIAN, AsrJuristic.SHAFI)

                normalized.contains("pakistan") || normalized.contains("پاکستان") || normalized.contains("باكستان") ||
                    normalized.contains("india") || normalized.contains("الهند") ||
                    normalized.contains("bangladesh") || normalized.contains("بنغلاديش") ||
                    normalized.contains("afghanistan") || normalized.contains("أفغانستان") ->
                    CountryPreset(CalculationMethod.KARACHI, AsrJuristic.HANAFI)

                normalized.contains("emirates") || normalized.contains("uae") || normalized.contains("dubai") ||
                    normalized.contains("الإمارات") || normalized.contains("دبي") ->
                    CountryPreset(CalculationMethod.DUBAI, AsrJuristic.SHAFI)

                normalized.contains("turkey") || normalized.contains("türkiye") || normalized.contains("تركيا") ->
                    CountryPreset(CalculationMethod.TURKEY, AsrJuristic.HANAFI)

                normalized.contains("singapore") || normalized.contains("سنغافورة") ||
                    normalized.contains("malaysia") || normalized.contains("ماليزيا") ||
                    normalized.contains("indonesia") || normalized.contains("إندونيسيا") ||
                    normalized.contains("brunei") || normalized.contains("بروناي") ->
                    CountryPreset(CalculationMethod.SINGAPORE, AsrJuristic.SHAFI)

                normalized.contains("united states") || normalized.contains("usa") || normalized.contains("canada") ||
                    normalized.contains("أمريكا") || normalized.contains("كندا") || normalized.contains("الولايات المتحدة") ->
                    CountryPreset(CalculationMethod.NORTH_AMERICA, AsrJuristic.SHAFI)

                normalized.contains("kuwait") || normalized.contains("الكويت") ->
                    CountryPreset(CalculationMethod.KUWAIT, AsrJuristic.SHAFI)

                normalized.contains("qatar") || normalized.contains("قطر") ->
                    CountryPreset(CalculationMethod.QATAR, AsrJuristic.SHAFI)

                normalized.contains("iran") || normalized.contains("ایران") || normalized.contains("إيران") ->
                    CountryPreset(CalculationMethod.TEHRAN, AsrJuristic.SHAFI)

                else ->
                    CountryPreset(CalculationMethod.MUSLIM_WORLD_LEAGUE, AsrJuristic.SHAFI)
            }
        }
    }
}
