package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.QuizCardRepository
import de.ywegel.svenska.data.QuizPoolRepository
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.formsKey
import de.ywegel.svenska.domain.quiz.DAY_CUTOFF_HOUR
import de.ywegel.svenska.domain.quiz.FORMS_UNLOCK_STREAK
import de.ywegel.svenska.domain.quiz.formsQuestion
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import one.felsen.fsrskt.helper.DateTimeHelper.toDayNumber
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.time.Instant

// TODO: Make both a setting
private const val NEW_PER_DAY = 10
private const val BACKLOG_LIMIT = 100

/**
 * Plans the items of a new quiz session. First introduces the new cards the daily limit allows, forms cards before
 * queued words, as those words are already known. Then plans the due cards together with the new ones, so a new forms
 * card is asked along with a due DE_SV card of its word. The new items are spread evenly between the due ones, as
 * intros that bring their card a few items later.
 */
class StartQuizSessionUseCase @Inject constructor(
    private val quizCardRepository: QuizCardRepository,
    private val quizPoolRepository: QuizPoolRepository,
    private val timeZone: TimeZone,
) {
    /**
     * @param now The start of the session, truncated to milliseconds.
     */
    suspend operator fun invoke(now: Instant): List<QuizItem> {
        val startOfToday = now.startOfDay()
        val cards = quizCardRepository.getActiveCards()

        val budget = newWordsAllowedToday(
            introducedToday = quizPoolRepository.countIntroducedSince(startOfToday),
            dueCount = cards.count { it.fsrs.due <= now },
            newPerDay = NEW_PER_DAY,
            backlogLimit = BACKLOG_LIMIT,
        )
        val formsToIntroduce = quizPoolRepository.formsCandidates(minSvDeStreak = FORMS_UNLOCK_STREAK)
            .filter { it.formsQuestion() != null }
            // Rows that share their forms introduce one card through the smallest id. Filtered before, so that a row
            // without forms to ask doesn't hide another row with the same forms key
            .groupBy { it.formsKey }
            .values
            .map { rows -> rows.minBy { it.id } }
            .take(budget)
        val wordsToIntroduce = quizPoolRepository.queuedWords(limit = budget - formsToIntroduce.size)
        val introduced = quizPoolRepository.introduce(wordsToIntroduce, formsToIntroduce, now)

        val (newForms, newWords) = introduced.partition { it.facet == QuizFacet.FORMS }
        val newWordIds = newWords.mapTo(HashSet()) { it.vocabulary.id }
        val newFormsKeys = newForms.mapNotNullTo(HashSet()) { it.vocabulary.formsKey }
        val (new, due) = planDueCards(cards + introduced, now, startOfToday)
            .partition { it.isNew(newWordIds, newFormsKeys) }
        return spread(new.map(::introOf), due)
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

    private fun Instant.startOfDay(): Instant =
        LocalDate.fromEpochDays(toDayNumber(DAY_CUTOFF_HOUR, timeZone)).atTime(DAY_CUTOFF_HOUR, 0).toInstant(timeZone)
}
