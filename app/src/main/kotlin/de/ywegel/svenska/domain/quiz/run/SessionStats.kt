package de.ywegel.svenska.domain.quiz.run

import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.domain.quiz.step.QuizStep
import de.ywegel.svenska.domain.quiz.step.repeat
import de.ywegel.svenska.domain.quiz.step.reviews

/**
 * Counts each card once, by its first final rating, an override included. Like the rest of the run, a card is a quiz
 * item: DE→SV with its forms is one card. Repeats don't count, intros only count as new.
 *
 * @property toRepeatCount The cards whose first answer had to be repeated, even if a repeat was right later.
 */
data class SessionStats(
    val rightCount: Int = 0,
    val toRepeatCount: Int = 0,
    val newWordsCount: Int = 0,
    val newFormsCount: Int = 0,
    // A word can have two cards in one session, e.g. SV_DE and its new forms, so a repeat is told apart by its facets
    private val ratedFacets: Set<Pair<Int, QuizFacet>> = emptySet(),
) {
    val newCount: Int get() = newWordsCount + newFormsCount

    /** These stats with the done [step] counted. */
    fun counted(step: QuizStep): SessionStats = when (step) {
        is QuizStep.WordIntro -> copy(newWordsCount = newWordsCount + 1)
        is QuizStep.FormsIntro -> copy(newFormsCount = newFormsCount + 1)
        is QuizStep.TranslationAnswered, is QuizStep.FormsAnswered -> countedAnswer(step)
        is QuizStep.TranslationAsked, is QuizStep.FormsAsked -> error("A card still asking isn't done")
    }

    private fun countedAnswer(step: QuizStep): SessionStats {
        val facets = step.reviews.map { it.vocabulary.id to it.facet }
        // A repeat only asks facets its first answer already rated
        if (facets.any { it in ratedFacets }) return this
        val counted = copy(ratedFacets = ratedFacets + facets)
        return if (step.repeat == null) {
            counted.copy(rightCount = rightCount + 1)
        } else {
            counted.copy(toRepeatCount = toRepeatCount + 1)
        }
    }
}
