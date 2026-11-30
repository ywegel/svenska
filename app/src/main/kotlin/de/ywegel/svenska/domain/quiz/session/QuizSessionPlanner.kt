package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.QuizCardRepository
import de.ywegel.svenska.data.QuizPoolRepository
import de.ywegel.svenska.data.model.quiz.QuizCard
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.formsKey
import de.ywegel.svenska.domain.quiz.startOfQuizDay
import kotlinx.datetime.TimeZone
import one.felsen.fsrskt.fsrs6.FsrsCard
import kotlin.math.ceil
import kotlin.time.Instant

/**
 * Plans the items of a quiz session started at a given time, without writing anything. First picks the new cards the
 * daily limit allows, forms cards before queued words, as those words are already known. Then plans the due cards
 * together with the new ones, so a new forms card is asked along with a due DE_SV card of its word. The new items are
 * spread evenly between the due ones, as intros that bring their card a few items later.
 *
 * Starting a session and previewing it both use this, so the preview shows exactly what a session brings.
 */
internal class QuizSessionPlanner(
    private val quizCardRepository: QuizCardRepository,
    quizPoolRepository: QuizPoolRepository,
    private val timeZone: TimeZone,
) {
    private val newCardsPlanner = NewCardsPlanner(quizPoolRepository, timeZone)

    suspend fun plan(now: Instant): QuizSessionPlan {
        val cards = quizCardRepository.getActiveCards()
        val backlogCount = cards.count { it.fsrs.due <= now }
        val newCards = newCardsPlanner.plan(dueCount = backlogCount, now)

        val newWordIds = newCards.words.mapTo(HashSet()) { it.id }
        val newFormsKeys = newCards.forms.mapNotNullTo(HashSet()) { it.formsKey }
        val (new, due) = planDueCards(cards + newCards.toQuizCards(now), now, now.startOfQuizDay(timeZone))
            .partition { it.isNew(newWordIds, newFormsKeys) }
        return QuizSessionPlan(
            activeCards = cards,
            backlogCount = backlogCount,
            newCards = newCards,
            items = spread(new.map(::introOf), due),
        )
    }

    // Like the cards the pool creates when introducing them: due right away and never reviewed
    private fun NewCards.toQuizCards(now: Instant): List<QuizCard> {
        val newCard = FsrsCard(due = now)
        val wordCards = words.map { QuizCard(it, QuizFacet.SV_DE, newCard) }
        return wordCards + forms.map { QuizCard(it, QuizFacet.FORMS, newCard) }
    }

    // A due SV_DE card of a word whose forms are new is no new card, it needs no intro
    private fun QuizItem.isNew(newWordIds: Set<Int>, newFormsKeys: Set<String>): Boolean = when (this) {
        is QuizItem.SvDe -> vocabulary.id in newWordIds
        is QuizItem.DeSv -> withForms && vocabulary.formsKey in newFormsKeys
        is QuizItem.Forms -> vocabulary.formsKey in newFormsKeys
        is QuizItem.Intro -> false
    }

    private fun introOf(item: QuizItem): QuizItem.Intro =
        if (item is QuizItem.SvDe) QuizItem.WordIntro(item) else QuizItem.FormsIntro(item)

    // New words between the due ones instead of at the end, so they come even in a short session
    private fun spread(new: List<QuizItem>, due: List<QuizItem>): List<QuizItem> {
        if (new.isEmpty()) return due
        val dueChunks = due.chunked(ceil(due.size / new.size.toDouble()).toInt().coerceAtLeast(1))
        return new.flatMapIndexed { index, item -> listOf(item) + dueChunks.getOrElse(index) { emptyList() } }
    }
}

/**
 * @property activeCards The cards of the active words before the session, without the new ones.
 * @property backlogCount The due cards that decide whether new cards may come, see [BACKLOG_LIMIT].
 * @property newCards The words and forms the session introduces.
 */
internal data class QuizSessionPlan(
    val activeCards: List<QuizCard>,
    val backlogCount: Int,
    val newCards: NewCards,
    val items: List<QuizItem>,
)
