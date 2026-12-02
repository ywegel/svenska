package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.toQuizFacet
import de.ywegel.svenska.domain.quiz.Review
import de.ywegel.svenska.domain.quiz.session.QuizItem
import one.felsen.fsrskt.fsrs6.FsrsRating

/** What to ask again a few cards later, `null` if nothing. Only a final Again repeats, and only the wrong part. */
val QuizStep.repeat: QuizItem?
    get() = when (this) {
        is QuizStep.TranslationAnswered -> when (check.question) {
            is TranslationQuestion.SvDe -> QuizItem.SvDe(vocabulary)
            is TranslationQuestion.DeSv -> QuizItem.DeSv(vocabulary)
        }.takeIf { check.rating == FsrsRating.AGAIN }

        is QuizStep.FormsAnswered -> {
            val translationWrong = translation?.rating == FsrsRating.AGAIN
            val formsWrong = check.rating == FsrsRating.AGAIN
            when {
                translationWrong -> QuizItem.DeSv(vocabulary, withForms = formsWrong)
                formsWrong -> QuizItem.Forms(vocabulary)
                else -> null
            }
        }

        // An intro brings its card back by itself, see QuizSession.answer
        is QuizStep.WordIntro, is QuizStep.FormsIntro -> null
        is QuizStep.TranslationAsked, is QuizStep.FormsAsked -> null
    }

/** The reviews to save when the card is left now. In the forms question, only the translation above them counts. */
val QuizStep.reviews: List<Review>
    get() = when (this) {
        is QuizStep.TranslationAnswered -> listOf(check.review(vocabulary))
        is QuizStep.FormsAsked -> listOfNotNull(translation?.review(vocabulary))
        is QuizStep.FormsAnswered -> listOfNotNull(translation?.review(vocabulary), check.review(vocabulary))
        is QuizStep.WordIntro, is QuizStep.FormsIntro, is QuizStep.TranslationAsked -> emptyList()
    }

private fun TranslationCheck.review(vocabulary: Vocabulary) = Review(
    vocabulary = vocabulary,
    facet = question.direction.toQuizFacet(),
    rating = rating,
    rawAnswer = typed,
    reviewAt = checkedAt,
    duration = duration,
)

private fun FormsCheck.review(vocabulary: Vocabulary) = Review(
    vocabulary = vocabulary,
    facet = QuizFacet.FORMS,
    rating = rating,
    rawAnswer = rawAnswer(),
    reviewAt = checkedAt,
    duration = duration,
)

/** The forms as the review log stores them: all answered parts in the order they were asked, separated by `|`. */
private fun FormsCheck.rawAnswer(): String {
    // An asked gender keeps its part when none was picked, so the forms stay at their place
    val gender = if (verdict.genderCorrect != null) listOf(typed.gender?.article.orEmpty()) else emptyList()
    return (gender + typed.forms).joinToString("|")
}

private val Gender.article: String
    get() = when (this) {
        Gender.Ultra -> "en"
        Gender.Neutra -> "ett"
    }
