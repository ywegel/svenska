package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.domain.quiz.compare.AnswerChecker
import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.QuizStep
import de.ywegel.svenska.domain.quiz.step.firstStep
import de.ywegel.svenska.domain.quiz.step.on
import de.ywegel.svenska.domain.quiz.step.repeat
import kotlin.time.Instant

/** The next state, `null` if this state doesn't take the [event], e.g. a second tap after the state moved on. */
fun QuizRunState.on(event: QuizRunEvent, checker: AnswerChecker): QuizRunState? = when (event) {
    is QuizRunEvent.Loaded -> (this as? QuizRunState.Loading)?.let { next(event.session, SessionStats(), event.now) }
    is QuizRunEvent.Step -> (this as? QuizRunState.Running)?.let { running ->
        running.step.on(event.event, checker)?.let { running.copy(step = it) }
    }
    is QuizRunEvent.CardDone -> (this as? QuizRunState.Running)?.takeIf { it.step.isDone }?.cardDone(event.now)
    is QuizRunEvent.Continue -> (this as? QuizRunState.Break)?.continueRound(event.now)
    QuizRunEvent.Finish -> (this as? QuizRunState.Break)?.let { QuizRunState.Summary(it.stats) }
}

private fun QuizRunState.Running.cardDone(now: Instant) =
    next(session.answer(step.repeat), stats.counted(step), now)

// A card still asking would move on unanswered
private val QuizStep.isDone: Boolean
    get() = when (this) {
        is QuizStep.WordIntro,
        is QuizStep.FormsIntro,
        is QuizStep.TranslationAnswered,
        is QuizStep.FormsAnswered,
        -> true

        is QuizStep.TranslationAsked, is QuizStep.FormsAsked -> false
    }

private fun QuizRunState.Break.continueRound(now: Instant) = next(session.continueRound(), stats, now)

private fun next(session: QuizSession, stats: SessionStats, now: Instant): QuizRunState {
    val item = session.current ?: return QuizRunState.Summary(stats)
    return if (session.isEndOfRound) {
        QuizRunState.Break(session, stats)
    } else {
        QuizRunState.Running(session, item.firstStep(shownAt = now), stats)
    }
}
