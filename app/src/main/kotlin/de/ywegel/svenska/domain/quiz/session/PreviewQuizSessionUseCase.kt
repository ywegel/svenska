package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.QuizCardRepository
import de.ywegel.svenska.data.QuizPoolRepository
import de.ywegel.svenska.data.model.quiz.PoolCounts
import kotlinx.datetime.TimeZone
import javax.inject.Inject
import kotlin.math.ceil
import kotlin.time.Duration
import kotlin.time.Instant

const val DUE_FORECAST_DAYS = 7

// Rough guesses: a new card brings its intro on top of its question
private const val SECONDS_PER_DUE_ITEM = 15
private const val SECONDS_PER_NEW_ITEM = 30
private const val SECONDS_PER_MINUTE = 60.0

/** What a session started now would bring, see [QuizSessionPlanner]. Introduces nothing. */
class PreviewQuizSessionUseCase @Inject constructor(
    quizCardRepository: QuizCardRepository,
    private val quizPoolRepository: QuizPoolRepository,
    private val timeZone: TimeZone,
) {
    private val planner = QuizSessionPlanner(quizCardRepository, quizPoolRepository, timeZone)

    suspend operator fun invoke(now: Instant): QuizSessionPreview {
        val plan = planner.plan(now)
        val forecast = dueForecast(plan.activeCards, now, timeZone, DUE_FORECAST_DAYS)
        val pool = quizPoolRepository.countPool()

        if (plan.items.isEmpty()) {
            return QuizSessionPreview.NothingDue(
                nextDueIn = plan.activeCards.filter { it.fsrs.due > now }.minOfOrNull { it.fsrs.due }?.let { it - now },
                dueTomorrowCount = forecast[1],
                pool = pool,
            )
        }
        val dueCount = plan.items.count { it !is QuizItem.Intro }
        return QuizSessionPreview.Ready(
            dueCount = dueCount,
            newWordsCount = plan.newCards.words.size,
            newFormsCount = plan.newCards.forms.size,
            estimatedMinutes = estimateMinutes(dueCount = dueCount, newCount = plan.items.size - dueCount),
            backlogCount = plan.backlogCount,
            pool = pool,
            dueForecast = forecast,
        )
    }

    private fun estimateMinutes(dueCount: Int, newCount: Int): Int =
        ceil((dueCount * SECONDS_PER_DUE_ITEM + newCount * SECONDS_PER_NEW_ITEM) / SECONDS_PER_MINUTE).toInt()
}

sealed interface QuizSessionPreview {
    /** The words in the pool right now, also the queued ones that come today. */
    val pool: PoolCounts

    /**
     * @property dueCount The quiz items of the session without the intros of the new cards.
     * @property backlogCount The due cards that decide whether new cards may come, see [BACKLOG_LIMIT].
     * @property dueForecast Due cards per quiz day, starting with today, see [dueForecast].
     */
    data class Ready(
        val dueCount: Int,
        val newWordsCount: Int,
        val newFormsCount: Int,
        val estimatedMinutes: Int,
        val backlogCount: Int,
        override val pool: PoolCounts,
        val dueForecast: List<Int>,
    ) : QuizSessionPreview

    /** @property nextDueIn `null` if no card is scheduled at all yet. */
    data class NothingDue(
        val nextDueIn: Duration?,
        val dueTomorrowCount: Int,
        override val pool: PoolCounts,
    ) : QuizSessionPreview
}
