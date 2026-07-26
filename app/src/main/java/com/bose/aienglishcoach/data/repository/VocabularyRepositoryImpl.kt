package com.bose.aienglishcoach.data.repository

import com.bose.aienglishcoach.data.local.dao.VocabularyDao
import com.bose.aienglishcoach.data.local.entity.VocabularyEntity
import com.bose.aienglishcoach.domain.model.VocabularyItem
import com.bose.aienglishcoach.domain.repository.VocabularyRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VocabularyRepositoryImpl @Inject constructor(
    private val dao: VocabularyDao,
    private val clock: Clock
) : VocabularyRepository {

    override suspend fun record(items: List<VocabularyItem>) {
        val now = clock.millis()
        items.forEach { item ->
            if (dao.findByWord(item.word) == null) {
                dao.insert(
                    VocabularyEntity(
                        word = item.word,
                        meaning = item.meaning,
                        exampleSentence = item.exampleSentence,
                        createdAt = now,
                        lastSeenAt = now
                    )
                )
            } else {
                dao.bumpSeen(item.word, now)
            }
        }
    }

    override fun observeAll(): Flow<List<VocabularyItem>> =
        dao.observeAll().map { rows ->
            rows.map { VocabularyItem(it.word, it.meaning, it.exampleSentence) }
        }

    override fun observeCount(): Flow<Int> = dao.observeCount()

    override suspend fun clearAll() = dao.clear()
}
