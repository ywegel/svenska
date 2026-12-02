package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.domain.quiz.session.QuizItem
import de.ywegel.svenska.domain.quiz.session.QuizSession
import de.ywegel.svenska.domain.quiz.step.firstStep
import kotlin.time.Instant

/** The next state, `null` if this state doesn't take the [event], e.g. a second tap after the state moved on. */
fun QuizRunState.on(event: QuizRunEvent): QuizRunState? = when (event) {
    is QuizRunEvent.Loaded -> (this as? QuizRunState.Loading)?.let { next(event.session, SessionStats(), event.now) }
    is QuizRunEvent.CardDone -> (this as? QuizRunState.Running)?.cardDone(event.repeat, event.now)
    is QuizRunEvent.Continue -> (this as? QuizRunState.Break)?.continueRound(event.now)
    QuizRunEvent.Finish -> (this as? QuizRunState.Break)?.let { QuizRunState.Summary(it.stats) }
}

private fun QuizRunState.Running.cardDone(repeat: QuizItem?, now: Instant) =
    next(session.answer(repeat), stats, now)

private fun QuizRunState.Break.continueRound(now: Instant) = next(session.continueRound(), stats, now)

private fun next(session: QuizSession, stats: SessionStats, now: Instant): QuizRunState {
    val item = session.current ?: return QuizRunState.Summary(stats)
    return if (session.isEndOfRound) {
        QuizRunState.Break(session, stats)
    } else {
        QuizRunState.Running(session, item.firstStep(shownAt = now), stats)
    }
}
