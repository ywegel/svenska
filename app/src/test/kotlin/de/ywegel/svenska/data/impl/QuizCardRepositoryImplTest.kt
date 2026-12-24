package de.ywegel.svenska.data.impl

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.ywegel.svenska.RobolectricTest
import de.ywegel.svenska.data.db.VocabularyDatabase
import de.ywegel.svenska.data.db.quiz.FormsFacetCard
import de.ywegel.svenska.data.db.quiz.FsrsColumns
import de.ywegel.svenska.data.db.quiz.QuizPoolEntry
import de.ywegel.svenska.data.db.quiz.TranslationFacetCard
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.QuizCard
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.data.model.quiz.SvDeOutcome
import de.ywegel.svenska.data.model.quiz.formsKey
import de.ywegel.svenska.data.model.vocabulary
import kotlinx.coroutines.test.runTest
import one.felsen.fsrskt.fsrs6.FsrsCard
import one.felsen.fsrskt.fsrs6.FsrsRating
import one.felsen.fsrskt.fsrs6.FsrsReviewLog
import org.junit.After
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.containsExactly
import strikt.assertions.containsExactlyInAnyOrder
import strikt.assertions.isEmpty
import strikt.assertions.isEqualTo
import strikt.assertions.isNull
import strikt.assertions.isTrue
import kotlin.time.Instant

class QuizCardRepositoryImplTest : RobolectricTest() {
    private lateinit var db: VocabularyDatabase
    private lateinit var repository: QuizCardRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), VocabularyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = QuizCardRepositoryImpl(db, db.reviewDao(), db.quizPool())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `Only the translation cards of active words are loaded`() = runTest {
        // Given
        insert(word(id = 1), ACTIVE)
        insert(word(id = 2), ACTIVE.copy(isPaused = true))
        insert(word(id = 3), QUEUED)
        listOf(1, 2, 3).forEach { insertSvDeCard(vocabularyId = it) }

        // When
        val cards = repository.getActiveCards()

        // Then
        expectThat(cards.map { it.vocabulary.id }).containsExactly(1)
    }

    @Test
    fun `A shared forms card comes once, for the active row with the smallest id`() = runTest {
        // Given
        val paused = word(id = 1)
        insert(paused, ACTIVE.copy(isPaused = true))
        insert(word(id = 3).copy(wordSuffix = "sig"), ACTIVE)
        insert(word(id = 2).copy(wordSuffix = "upp"), ACTIVE)
        db.reviewDao()
            .insertFormsCardIfAbsent(FormsFacetCard(checkNotNull(paused.formsKey), FsrsColumns.newCard(due = 0L)))

        // When
        val cards = repository.getActiveCards()

        // Then
        expectThat(cards.map { it.vocabulary.id to it.facet }).containsExactlyInAnyOrder(2 to QuizFacet.FORMS)
    }

    @Test
    fun `A forms card without an active row is not loaded`() = runTest {
        // Given
        val paused = word(id = 1)
        insert(paused, ACTIVE.copy(isPaused = true))
        db.reviewDao()
            .insertFormsCardIfAbsent(FormsFacetCard(checkNotNull(paused.formsKey), FsrsColumns.newCard(due = 0L)))

        // When
        val cards = repository.getActiveCards()

        // Then
        expectThat(cards.map { it.vocabulary.id }).containsExactly()
    }

    @Test
    fun `Saving a review writes the reviewed card, the log and the streak`() = runTest {
        // Given
        insert(WORD, ACTIVE.copy(svDeStreak = 1))
        insertSvDeCard(WORD.id)
        val reviewed = card(QuizFacet.SV_DE, due = LATER)

        // When
        repository.saveReview(reviewed, LOG, RAW_ANSWER, svDe = PASSED)

        // Then
        expectThat(repository.getCard(WORD, QuizFacet.SV_DE)).isEqualTo(reviewed)
        expectThat(db.reviewDao().getLogs(WORD.id).map { it.rawAnswer }).containsExactly(RAW_ANSWER)
        expectThat(storedEntry().svDeStreak).isEqualTo(2)
    }

    @Test
    fun `A failed SV_DE review resets the streak and unlocks nothing`() = runTest {
        // Given
        insert(WORD, ACTIVE.copy(svDeStreak = 2))
        insertSvDeCard(WORD.id)

        // When
        repository.saveReview(card(QuizFacet.SV_DE, due = LATER), LOG, RAW_ANSWER, svDe = SvDeOutcome.Failed)

        // Then
        expectThat(storedEntry().svDeStreak).isEqualTo(0)
        expectThat(repository.getCard(WORD, QuizFacet.DE_SV)).isNull()
    }

    @Test
    fun `Saving a forms review keeps the streak`() = runTest {
        // Given
        insert(WORD, ACTIVE.copy(svDeStreak = 3))
        db.reviewDao()
            .insertFormsCardIfAbsent(FormsFacetCard(checkNotNull(WORD.formsKey), FsrsColumns.newCard(due = 0L)))
        val reviewed = card(QuizFacet.FORMS, due = LATER)

        // When
        repository.saveReview(reviewed, LOG, RAW_ANSWER, svDe = null)

        // Then
        expectThat(repository.getCard(WORD, QuizFacet.FORMS)).isEqualTo(reviewed)
        expectThat(storedEntry().svDeStreak).isEqualTo(3)
    }

    @Test
    fun `Saving a review keeps a pause made during the session`() = runTest {
        // Given
        insert(WORD, ACTIVE.copy(isPaused = true))
        insertSvDeCard(WORD.id)

        // When
        repository.saveReview(card(QuizFacet.SV_DE, due = LATER), LOG, RAW_ANSWER, svDe = PASSED)

        // Then
        expectThat(storedEntry().isPaused).isTrue()
    }

    @Test
    fun `Saving a review of a deleted card drops the review`() = runTest {
        // Given
        insert(WORD, ACTIVE)

        // When
        repository.saveReview(card(QuizFacet.DE_SV, due = LATER), LOG, RAW_ANSWER, svDe = null)

        // Then
        expectThat(repository.getCard(WORD, QuizFacet.DE_SV)).isNull()
        expectThat(db.reviewDao().getLogs(WORD.id)).isEmpty()
    }

    @Test
    fun `A passed SV_DE review unlocks DE_SV`() = runTest {
        // Given
        insert(WORD, ACTIVE)
        insertSvDeCard(WORD.id)

        // When
        repository.saveReview(card(QuizFacet.SV_DE, due = LATER), LOG, RAW_ANSWER, svDe = PASSED)

        // Then
        expectThat(repository.getCard(WORD, QuizFacet.DE_SV)).isEqualTo(card(QuizFacet.DE_SV, due = TOMORROW))
    }

    @Test
    fun `Unlocking DE_SV again keeps the progress of the existing card`() = runTest {
        // Given
        insert(WORD, ACTIVE)
        insertSvDeCard(WORD.id)
        val learned = card(QuizFacet.DE_SV, due = LATER)
        insertTranslationCard(WORD.id, QuizTranslationDirection.DE_SV, due = LATER)

        // When
        repository.saveReview(card(QuizFacet.SV_DE, due = LATER), LOG, RAW_ANSWER, svDe = PASSED)

        // Then
        expectThat(repository.getCard(WORD, QuizFacet.DE_SV)).isEqualTo(learned)
    }

    private suspend fun insert(row: Vocabulary, entry: QuizPoolEntry) {
        db.vocabulary().upsertVocabulary(row)
        db.quizPool().insert(entry.copy(vocabularyId = row.id))
    }

    private suspend fun insertSvDeCard(vocabularyId: Int) =
        insertTranslationCard(vocabularyId, QuizTranslationDirection.SV_DE, due = Instant.fromEpochMilliseconds(0L))

    private suspend fun insertTranslationCard(vocabularyId: Int, direction: QuizTranslationDirection, due: Instant) =
        db.reviewDao().insertTranslationCardIfAbsent(
            TranslationFacetCard(vocabularyId, direction, FsrsColumns.newCard(due = due.toEpochMilliseconds())),
        )

    private suspend fun storedEntry(): QuizPoolEntry = checkNotNull(db.quizPool().get(WORD.id))

    private fun card(facet: QuizFacet, due: Instant) = QuizCard(WORD, facet, FsrsCard(due = due))

    private companion object {
        val QUEUED = QuizPoolEntry(vocabularyId = 0, queuedAt = 1_000L)
        val ACTIVE = QUEUED.copy(introducedAt = 2_000L)

        const val RAW_ANSWER = "lamp"
        val LATER = Instant.fromEpochMilliseconds(3_000L)
        val TOMORROW = Instant.fromEpochMilliseconds(90_000_000L)
        val LOG = FsrsReviewLog(FsrsRating.GOOD, reviewAt = LATER)
        val PASSED = SvDeOutcome.Passed(deSvDue = TOMORROW)
        val WORD = word(id = 1)

        fun word(id: Int): Vocabulary = vocabulary(id = id).copy(form1 = "lampan", form2 = "lampor", form3 = "lamporna")
    }
}
