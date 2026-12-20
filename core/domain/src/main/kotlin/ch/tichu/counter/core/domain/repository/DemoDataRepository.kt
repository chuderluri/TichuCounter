package ch.tichu.counter.core.domain.repository

import ch.tichu.counter.core.domain.debug.DemoDataSet

interface DemoDataRepository {
    suspend fun load(dataSet: DemoDataSet)
}
