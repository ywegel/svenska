package de.ywegel.svenska.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import de.ywegel.svenska.RobolectricTest
import de.ywegel.svenska.data.db.quiz.FsrsColumns
import de.ywegel.svenska.data.db.quiz.QuizPoolEntry
import de.ywegel.svenska.data.db.quiz.ReviewLog
import de.ywegel.svenska.data.db.quiz.TranslationFacetCard
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.data.model.vocabulary
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.containsExactly
import strikt.assertions.isEmpty

class ReviewDaoTest : RobolectricTest() {
    private lateinit var db: VocabularyDatabase
    private lateinit var reviewDao: ReviewDao
    private lateinit var poolDao: QuizPoolDao

    @Before
    fun setUp() = runTest {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), VocabularyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        reviewDao = db.reviewDao()
        poolDao = db.quizPool()
        db.vocabulary().upsertVocabulary(vocabulary(id = VOCABULARY_ID))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `Logs of a row that was never reset all count`() = runTest {
        // Given
        poolDao.insert(activeEntry())
        reviewDao.insertLog(svDeLog(reviewAt = NOW))
        reviewDao.insertLog(svDeLog(reviewAt = LATER))

        // When
        val logs = reviewDao.getLogs(VOCABULARY_ID)

        // Then
        expectThat(logs.map { it.reviewAt }).containsExactly(NOW, LATER)
    }

    @Test
    fun `Forms logs are not part of the logs of a row`() = runTest {
        // Given
        poolDao.insert(activeEntry())
        reviewDao.insertLog(formsLog())

        // When
        val logs = reviewDao.getLogs(VOCABULARY_ID)

        // Then
        expectThat(logs).isEmpty()
    }

    @Test
    fun `A reset drops the logs before it`() = runTest {
        // Given
        val entry = activeEntry()
        poolDao.insert(entry)
        reviewDao.insertLog(svDeLog(reviewAt = NOW))
        poolDao.update(entry.reset(now = RESET))
        reviewDao.insertLog(svDeLog(reviewAt = LATER))

        // When
        val logs = reviewDao.getLogs(VOCABULARY_ID)

        // Then
        expectThat(logs.map { it.reviewAt }).containsExactly(LATER)
    }

    @Test
    fun `observeVocabularyIdsWithCard returns only rows with a card of that direction`() = runTest {
        // Given
        db.vocabulary().upsertVocabulary(vocabulary(id = OTHER_VOCABULARY_ID))
        insertCard(VOCABULARY_ID, QuizTranslationDirection.SV_DE)
        insertCard(OTHER_VOCABULARY_ID, QuizTranslationDirection.DE_SV)

        // When
        reviewDao.observeVocabularyIdsWithCard(QuizTranslationDirection.DE_SV).test {
            // Then
            expectThat(awaitItem()).containsExactly(OTHER_VOCABULARY_ID)
        }
    }

    private fun activeEntry() = QuizPoolEntry(vocabularyId = VOCABULARY_ID, queuedAt = NOW, introducedAt = NOW)

    private suspend fun insertCard(vocabularyId: Int, direction: QuizTranslationDirection) =
        reviewDao.insertTranslationCardIfAbsent(
            TranslationFacetCard(vocabularyId, direction, FsrsColumns.newCard(due = NOW)),
        )

    private fun svDeLog(reviewAt: Long) = log(QuizFacet.SV_DE, formsKey = null, reviewAt = reviewAt)

    private fun formsLog() = log(QuizFacet.FORMS, formsKey = FORMS_KEY, reviewAt = NOW)

    private fun log(facet: QuizFacet, formsKey: String?, reviewAt: Long) = ReviewLog(
        vocabularyId = VOCABULARY_ID,
        facet = facet,
        formsKey = formsKey,
        rating = GOOD,
        rawAnswer = "lamp",
        reviewAt = reviewAt,
        durationMillis = null,
    )

    private companion object {
        const val VOCABULARY_ID = 1
        const val OTHER_VOCABULARY_ID = 2
        const val FORMS_KEY = "lampa|lampan|lampor|lamporna"
        const val GOOD = 3
        const val NOW = 1_000L
        const val RESET = 1_500L
        const val LATER = 2_000L
    }
}
