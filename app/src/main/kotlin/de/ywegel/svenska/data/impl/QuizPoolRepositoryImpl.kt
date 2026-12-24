package de.ywegel.svenska.data.impl

import androidx.room.withTransaction
import de.ywegel.svenska.data.QuizPoolRepository
import de.ywegel.svenska.data.db.QuizPoolDao
import de.ywegel.svenska.data.db.ReviewDao
import de.ywegel.svenska.data.db.VocabularyDao
import de.ywegel.svenska.data.db.VocabularyDatabase
import de.ywegel.svenska.data.db.VocabularyForms
import de.ywegel.svenska.data.db.quiz.FormsFacetCard
import de.ywegel.svenska.data.db.quiz.FsrsColumns
import de.ywegel.svenska.data.db.quiz.QuizPoolEntry
import de.ywegel.svenska.data.db.quiz.TranslationFacetCard
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.PoolCounts
import de.ywegel.svenska.data.model.quiz.PoolRemoval
import de.ywegel.svenska.data.model.quiz.QuizPoolStatus
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.data.model.quiz.VocabularyPoolState
import de.ywegel.svenska.data.model.quiz.VocabularyWithPoolState
import de.ywegel.svenska.data.model.quiz.formsKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.time.Instant

class QuizPoolRepositoryImpl @Inject constructor(
    private val database: VocabularyDatabase,
    private val quizDao: QuizPoolDao,
    private val vocabularyDao: VocabularyDao,
    private val reviewDao: ReviewDao,
) : QuizPoolRepository {

    override suspend fun queueToPool(words: List<Vocabulary>, now: Instant) {
        database.withTransaction {
            vocabularyDao.updateForms(words.map { it.toForms() })
            quizDao.insertIgnoringExisting(words.map { QuizPoolEntry(it.id, now.toEpochMilliseconds()) })
        }
    }

    override fun withPoolStates(vocabularies: Flow<List<Vocabulary>>): Flow<List<VocabularyWithPoolState>> = combine(
        vocabularies,
        quizDao.observeAll().map { entries -> entries.associate { it.vocabularyId to it.poolStatus } }
            .distinctUntilChanged(),
        reviewDao.observeVocabularyIdsWithCard(QuizTranslationDirection.DE_SV).distinctSets(),
        reviewDao.observeFormsKeys().distinctSets(),
    ) { vocabularyList, statusById, deSvIds, formsKeys ->
        vocabularyList.map { vocabulary ->
            val poolState = VocabularyPoolState.of(
                status = statusById[vocabulary.id],
                hasDeSvCard = vocabulary.id in deSvIds,
                hasFormsCard = vocabulary.formsKey in formsKeys,
            )
            VocabularyWithPoolState(vocabulary, poolState)
        }
    }

    override suspend fun removeFromPool(vocabularyId: Int): PoolRemoval = database.withTransaction {
        val entry = quizDao.get(vocabularyId) ?: return@withTransaction PoolRemoval.UNCHANGED
        when (entry.poolStatus) {
            QuizPoolStatus.QUEUED -> {
                quizDao.delete(entry)
                PoolRemoval.DELETED
            }

            QuizPoolStatus.ACTIVE -> {
                quizDao.update(entry.pause())
                PoolRemoval.PAUSED
            }

            QuizPoolStatus.PAUSED -> PoolRemoval.UNCHANGED
        }
    }

    override suspend fun resumeInPool(vocabularyId: Int) {
        database.withTransaction {
            val entry = quizDao.get(vocabularyId)
            if (entry?.poolStatus == QuizPoolStatus.PAUSED) quizDao.update(entry.resume())
        }
    }

    override suspend fun countIntroducedSince(since: Instant): Int =
        quizDao.countIntroducedSince(since.toEpochMilliseconds())

    // TODO(formsKey column): Filter the existing forms keys in getFormsCandidates, then this only passes the query through
    override suspend fun formsCandidates(minSvDeStreak: Int): List<Vocabulary> {
        val existingFormsKeys = reviewDao.getAllFormsCards().mapTo(HashSet()) { it.formsKey }
        return quizDao.getFormsCandidates(minSvDeStreak)
            .filter { it.formsKey != null && it.formsKey !in existingFormsKeys }
    }

    override suspend fun countPool(): PoolCounts = quizDao.count()

    override suspend fun queuedWords(limit: Int): List<Vocabulary> =
        if (limit > 0) quizDao.getQueued(limit) else emptyList()

    override suspend fun introduce(words: List<Vocabulary>, forms: List<Vocabulary>, now: Instant) {
        if (words.isEmpty() && forms.isEmpty()) return
        val introducedAt = now.toEpochMilliseconds()
        val newCard = FsrsColumns.newCard(due = introducedAt)
        database.withTransaction {
            quizDao.markIntroduced(words.map { it.id }, introducedAt)
            words.forEach {
                reviewDao.insertTranslationCardIfAbsent(
                    TranslationFacetCard(it.id, QuizTranslationDirection.SV_DE, newCard),
                )
            }
            quizDao.markFormsIntroduced(forms.map { it.id }, introducedAt)
            forms.forEach { reviewDao.insertFormsCardIfAbsent(FormsFacetCard(checkNotNull(it.formsKey), newCard)) }
        }
    }

    private fun Vocabulary.toForms(): VocabularyForms {
        return VocabularyForms(id, form1, form2, form3, formsNeedReview)
    }

    private fun <T> Flow<List<T>>.distinctSets(): Flow<Set<T>> = map { it.toHashSet() }.distinctUntilChanged()
}
