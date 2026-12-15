package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.PoolCounts
import de.ywegel.svenska.data.model.quiz.QuizCard
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.fakes.QuizCardRepositoryFake
import de.ywegel.svenska.fakes.QuizPoolRepositoryFake
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import one.felsen.fsrskt.fsrs6.FsrsCard
import org.junit.jupiter.api.Test
import strikt.api.expectThat
import strikt.assertions.isA
import strikt.assertions.isEmpty
import strikt.assertions.isEqualTo
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class PreviewQuizSessionUseCaseTest {
    @Test
    fun `Counts the due items and the new cards a session would bring`() = runTest {
        // Given
        val cards = QuizCardRepositoryFake(
            card(HUS, QuizFacet.DE_SV, due = NOW),
            card(HUS, QuizFacet.FORMS, due = NOW),
            card(BIL, QuizFacet.SV_DE, due = NOW),
        )
        val pool = QuizPoolRepositoryFake(formsCandidates = listOf(KATT), queuedWords = listOf(word(4), word(5)))

        // When
        val preview = preview(pool, cards)

        // Then
        expectThat(preview).isA<QuizSessionPreview.Ready>().and {
            // DE_SV and its forms are asked as one item, but count as two cards for the backlog
            get { dueCount }.isEqualTo(2)
            get { backlogCount }.isEqualTo(3)
            get { newWordsCount }.isEqualTo(2)
            get { newFormsCount }.isEqualTo(1)
            get { this.pool.queued }.isEqualTo(2)
        }
    }

    @Test
    fun `Previewing introduces nothing`() = runTest {
        // Given
        val pool = QuizPoolRepositoryFake(formsCandidates = listOf(KATT), queuedWords = listOf(word(4)))

        // When
        preview(pool)

        // Then
        expectThat(pool.introducedWords + pool.introducedForms).isEmpty()
    }

    @Test
    fun `The estimate rounds up to whole minutes`() = runTest {
        // Given 3 due items of 15 s and 1 new item of 30 s
        val cards = QuizCardRepositoryFake(*(10..12).map { card(word(it), QuizFacet.SV_DE, due = NOW) }.toTypedArray())
        val pool = QuizPoolRepositoryFake(queuedWords = listOf(word(4)))

        // When
        val preview = preview(pool, cards)

        // Then
        expectThat(preview).isA<QuizSessionPreview.Ready>().get { estimatedMinutes }.isEqualTo(2)
    }

    @Test
    fun `New words alone make a session ready`() = runTest {
        // When
        val preview = preview(QuizPoolRepositoryFake(queuedWords = listOf(word(4))))

        // Then
        expectThat(preview).isA<QuizSessionPreview.Ready>().get { dueCount }.isEqualTo(0)
    }

    @Test
    fun `With nothing due, it tells when the next card is due and how many come tomorrow`() = runTest {
        // Given
        val cards = QuizCardRepositoryFake(
            card(HUS, QuizFacet.SV_DE, due = NOW + 2.hours),
            card(BIL, QuizFacet.SV_DE, due = NOW + 1.days),
        )

        // When
        val preview = preview(QuizPoolRepositoryFake(), cards)

        // Then
        expectThat(preview).isEqualTo(
            QuizSessionPreview.NothingDue(
                nextDueIn = 2.hours,
                dueTomorrowCount = 1,
                pool = PoolCounts(queued = 0, active = 0, formsNeedReview = 0),
            ),
        )
    }

    @Test
    fun `A due SV_DE card held back by its DE_SV card answered today leaves nothing due`() = runTest {
        // Given
        val cards = QuizCardRepositoryFake(
            card(HUS, QuizFacet.SV_DE, due = NOW),
            QuizCard(HUS, QuizFacet.DE_SV, FsrsCard(due = NOW + 3.days, lastReview = NOW - 1.hours)),
        )

        // When
        val preview = preview(QuizPoolRepositoryFake(), cards)

        // Then
        expectThat(preview).isA<QuizSessionPreview.NothingDue>()
    }

    private suspend fun preview(
        pool: QuizPoolRepositoryFake,
        cards: QuizCardRepositoryFake = QuizCardRepositoryFake(),
    ): QuizSessionPreview = PreviewQuizSessionUseCase(cards, pool, TIME_ZONE).invoke(NOW)

    private companion object {
        val TIME_ZONE = TimeZone.of("Europe/Stockholm")
        val NOW: Instant = LocalDateTime.parse("2026-11-25T18:00").toInstant(TIME_ZONE)

        val HUS = noun(id = 1, word = "hus", "huset", "hus", "husen")
        val BIL = noun(id = 2, word = "bil", "bilen", "bilar", "bilarna")
        val KATT = noun(id = 3, word = "katt", "katten", "katter", "katterna")

        fun word(id: Int): Vocabulary = vocabulary(id = id)

        fun noun(id: Int, word: String, vararg forms: String): Vocabulary =
            vocabulary(id = id, word = word).copy(form1 = forms[0], form2 = forms[1], form3 = forms[2])

        fun card(vocabulary: Vocabulary, facet: QuizFacet, due: Instant) =
            QuizCard(vocabulary, facet, FsrsCard(due = due, lastReview = due - 1.days))
    }
}
