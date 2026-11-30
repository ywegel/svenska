package de.ywegel.svenska.domain.quiz.session

import de.ywegel.svenska.data.model.quiz.QuizCard
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.vocabulary
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import one.felsen.fsrskt.fsrs6.FsrsCard
import org.junit.jupiter.api.Test
import strikt.api.expectThat
import strikt.assertions.containsExactly
import kotlin.time.Instant

class DueForecastTest {
    @Test
    fun `Overdue cards and cards due later today count for today`() {
        // When
        val forecast = forecastOf("2026-11-20T10:00", "2026-11-25T21:00")

        // Then
        expectThat(forecast).containsExactly(2, 0, 0)
    }

    @Test
    fun `A card due before 4 AM counts for the quiz day before`() {
        // When
        val forecast = forecastOf("2026-11-26T03:00", "2026-11-26T05:00")

        // Then
        expectThat(forecast).containsExactly(1, 1, 0)
    }

    @Test
    fun `Cards due after the last day are left out`() {
        // When
        val forecast = forecastOf("2026-11-27T12:00", "2026-11-28T12:00")

        // Then
        expectThat(forecast).containsExactly(0, 0, 1)
    }

    private fun forecastOf(vararg dues: String): List<Int> {
        val cards = dues.mapIndexed { id, due ->
            QuizCard(vocabulary(id = id), QuizFacet.SV_DE, FsrsCard(due = at(due)))
        }
        return dueForecast(cards, NOW, TIME_ZONE, days = 3)
    }

    private companion object {
        val TIME_ZONE = TimeZone.of("Europe/Stockholm")
        val NOW: Instant = at("2026-11-25T18:00")

        fun at(dateTime: String): Instant = LocalDateTime.parse(dateTime).toInstant(TIME_ZONE)
    }
}
