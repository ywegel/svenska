package de.ywegel.svenska.domain.quiz

import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.QuizFacet
import one.felsen.fsrskt.fsrs6.FsrsRating
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * One answered facet of a [vocabulary], as [SubmitReviewUseCase] saves it.
 *
 * @property rating The final rating, an override included.
 * @property rawAnswer What was typed, empty for "Reveal answer".
 */
data class Review(
    val vocabulary: Vocabulary,
    val facet: QuizFacet,
    val rating: FsrsRating,
    val rawAnswer: String,
    val reviewAt: Instant,
    val duration: Duration,
)
