package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.QuizPoolRepository
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.formsKey
import de.ywegel.svenska.domain.quiz.FORMS_UNLOCK_STREAK
import de.ywegel.svenska.domain.quiz.formsQuestion
import de.ywegel.svenska.domain.quiz.startOfQuizDay
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

// TODO: Make both a setting
/** How many new cards a day brings at most, new words and new forms together. */
const val NEW_PER_DAY = 10
/** Above this many due cards, no new cards come. */
const val BACKLOG_LIMIT = 100

/**
 * The new cards of today, within the daily limit: forms cards first, as their words are already known, then queued
 * words. Kept apart from starting the session, so a preview of the session can count the same.
 */
internal class NewCardsPlanner(private val quizPoolRepository: QuizPoolRepository, private val timeZone: TimeZone) {
    suspend fun plan(dueCount: Int, now: Instant): NewCards {
        val budget = newWordsAllowedToday(
            introducedToday = quizPoolRepository.countIntroducedSince(now.startOfQuizDay(timeZone)),
            dueCount = dueCount,
            newPerDay = NEW_PER_DAY,
            backlogLimit = BACKLOG_LIMIT,
        )
        val forms = quizPoolRepository.formsCandidates(minSvDeStreak = FORMS_UNLOCK_STREAK)
            .filter { it.formsQuestion() != null }
            // Rows that share their forms introduce one card through the smallest id. Filtered before, so that a row
            // without forms to ask doesn't hide another row with the same forms key
            .groupBy { it.formsKey }
            .values
            .map { rows -> rows.minBy { it.id } }
            .take(budget)
        val words = quizPoolRepository.queuedWords(limit = budget - forms.size)
        return NewCards(words, forms)
    }
}

internal data class NewCards(val words: List<Vocabulary>, val forms: List<Vocabulary>)
