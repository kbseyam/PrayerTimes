package com.kbseyam.prayertimes.feature.settings.domain.usecase

import com.kbseyam.prayertimes.core.di.IoDispatcher
import com.kbseyam.prayertimes.core.model.CalculationMethod
import com.kbseyam.prayertimes.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject

class UpdateCalculationMethodUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    suspend operator fun invoke(method: CalculationMethod) = withContext(ioDispatcher) {
        settingsRepository.updateCalculationMethod(method)
    }
}
