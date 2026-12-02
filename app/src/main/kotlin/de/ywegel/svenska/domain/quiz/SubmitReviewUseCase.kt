package de.ywegel.svenska.domain.quiz

import de.ywegel.svenska.data.QuizCardRepository
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.SvDeOutcome
import kotlinx.datetime.TimeZone
import one.felsen.fsrskt.fsrs6.FsrsRating
import one.felsen.fsrskt.fsrs6.FsrsScheduler
import one.felsen.fsrskt.helper.DateTimeHelper.startOfNextDay
import javax.inject.Inject
import kotlin.time.Instant

/**
 * Reviews a facet of a vocabulary with its final [FsrsRating] and saves the result. A passing SV_DE review raises the
 * streak and unlocks DE_SV, due at the start of the next quiz day. A locked or deleted card is not reviewed.
 */
class SubmitReviewUseCase @Inject constructor(
    private val quizCardRepository: QuizCardRepository,
    private val fsrsScheduler: FsrsScheduler,
    private val timeZone: TimeZone,
) {
    suspend operator fun invoke(review: Review) {
        val card = quizCardRepository.getCard(review.vocabulary, review.facet) ?: return
        val (reviewed, log) = fsrsScheduler.review(card.fsrs, review.rating, review.reviewAt, review.duration)

        quizCardRepository.saveReview(
            card = card.copy(fsrs = reviewed),
            log = log,
            rawAnswer = review.rawAnswer,
            svDe = svDeOutcome(review.facet, review.rating, review.reviewAt),
        )
    }

    private fun svDeOutcome(facet: QuizFacet, rating: FsrsRating, reviewAt: Instant): SvDeOutcome? = when {
        facet != QuizFacet.SV_DE -> null
        rating.isPassing -> SvDeOutcome.Passed(deSvDue = reviewAt.startOfNextDay(DAY_CUTOFF_HOUR, timeZone))
        else -> SvDeOutcome.Failed
    }
}
