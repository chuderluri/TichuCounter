package ch.tichu.counter.core.domain.usecase.debug

import ch.tichu.counter.core.domain.debug.DemoDataSet
import ch.tichu.counter.core.domain.repository.DemoDataRepository
import javax.inject.Inject

class LoadDemoDataUseCase @Inject constructor(private val repository: DemoDataRepository) {
    suspend operator fun invoke(dataSet: DemoDataSet) = repository.load(dataSet)
}
