package de.ywegel.svenska.domain.quiz

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import one.felsen.fsrskt.helper.DateTimeHelper.toDayNumber
import kotlin.time.Instant

/** The start of the quiz day this instant belongs to, at [DAY_CUTOFF_HOUR]. */
fun Instant.startOfQuizDay(timeZone: TimeZone): Instant =
    LocalDate.fromEpochDays(quizDayNumber(timeZone)).atTime(DAY_CUTOFF_HOUR, 0).toInstant(timeZone)

/** The quiz day this instant belongs to, counted in days since the epoch. Quiz days start at [DAY_CUTOFF_HOUR]. */
fun Instant.quizDayNumber(timeZone: TimeZone) = toDayNumber(DAY_CUTOFF_HOUR, timeZone)
