package de.ywegel.svenska.domain.quiz

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import one.felsen.fsrskt.helper.DateTimeHelper.toDayNumber
import kotlin.time.Instant

/** The start of the quiz day this instant belongs to, at [DAY_CUTOFF_HOUR]. */
fun Instant.startOfQuizDay(timeZone: TimeZone): Instant =
    LocalDate.fromEpochDays(toDayNumber(DAY_CUTOFF_HOUR, timeZone)).atTime(DAY_CUTOFF_HOUR, 0).toInstant(timeZone)
