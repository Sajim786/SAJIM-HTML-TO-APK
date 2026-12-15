package com.example.data

import kotlinx.coroutines.flow.Flow

class HistoryRepository(
    private val dao: CalculationHistoryDao,
    private val clock: () -> Long = System::currentTimeMillis
) {
    companion object {
        const val RETENTION_DAYS = 30L
        const val MILLIS_PER_DAY = 86_400_000L
        const val DEDUPE_WINDOW_MS = 5_000L
    }

    private fun cutoffMillis(): Long = clock() - RETENTION_DAYS * MILLIS_PER_DAY

    fun observeHistory(): Flow<List<CalculationHistoryEntity>> {
        return dao.observeRecent(cutoffMillis())
    }

    suspend fun pruneExpired() {
        dao.deleteOlderThan(cutoffMillis())
    }

    suspend fun recordCalculation(
        featureId: String,
        featureName: String,
        calculationType: String,
        inputsSummary: String,
        resultText: String
    ) {
        val now = clock()
        val latest = dao.getLatest()
        if (
            latest != null &&
            latest.featureId == featureId &&
            latest.calculationType == calculationType &&
            latest.inputsSummary == inputsSummary &&
            latest.resultText == resultText &&
            (now - latest.timestampMillis) < DEDUPE_WINDOW_MS
        ) {
            return
        }
        dao.insert(
            CalculationHistoryEntity(
                featureId = featureId,
                featureName = featureName,
                calculationType = calculationType,
                inputsSummary = inputsSummary,
                resultText = resultText,
                timestampMillis = now
            )
        )
    }

    suspend fun deleteEntry(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.clearAll()
    }
}
