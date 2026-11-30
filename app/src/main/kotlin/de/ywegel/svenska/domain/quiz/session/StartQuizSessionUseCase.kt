package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.QuizCardRepository
import de.ywegel.svenska.data.QuizPoolRepository
import kotlinx.datetime.TimeZone
import javax.inject.Inject
import kotlin.time.Instant

/** Plans a new quiz session, see [QuizSessionPlanner], and introduces its new cards. */
class StartQuizSessionUseCase @Inject constructor(
    quizCardRepository: QuizCardRepository,
    private val quizPoolRepository: QuizPoolRepository,
    timeZone: TimeZone,
) {
    private val planner = QuizSessionPlanner(quizCardRepository, quizPoolRepository, timeZone)

    /**
     * @param now The start of the session, truncated to milliseconds.
     */
    suspend operator fun invoke(now: Instant): List<QuizItem> {
        val plan = planner.plan(now)
        quizPoolRepository.introduce(plan.newCards.words, plan.newCards.forms, now)
        return plan.items
    }
}
