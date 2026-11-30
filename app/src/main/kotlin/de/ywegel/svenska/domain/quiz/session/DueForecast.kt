package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.model.quiz.QuizCard
import de.ywegel.svenska.domain.quiz.quizDayNumber
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/**
 * How many cards fall due on each of the next [days] quiz days, starting with today. Today also holds the overdue cards
 * and those due later today. Counts cards, not quiz items, as it doesn't know which cards are asked together.
 */
fun dueForecast(cards: List<QuizCard>, now: Instant, timeZone: TimeZone, days: Int): List<Int> {
    val today = now.quizDayNumber(timeZone)
    val countsByDay = cards
        .groupingBy { (it.fsrs.due.quizDayNumber(timeZone) - today).toInt().coerceAtLeast(0) }
        .eachCount()
    return List(days) { day -> countsByDay[day] ?: 0 }
}
