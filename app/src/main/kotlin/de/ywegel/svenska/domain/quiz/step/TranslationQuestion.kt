package de.ywegel.svenska.domain.quiz.step

import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.domain.quiz.FormsQuestion

/** Which way a translation card asks, with what only that way has. */
sealed interface TranslationQuestion {
    val direction: QuizTranslationDirection

    /**
     * @property rightInARow How many times in a row the word was answered right, while that unlocks its forms. `null`
     * once the forms are unlocked or if they can't be.
     */
    data class SvDe(val rightInARow: Int?) : TranslationQuestion {
        override val direction get() = QuizTranslationDirection.SV_DE
    }

    /**
     * @property formsQuestion The forms asked right after the translation, `null` if only the translation is asked.
     * @property rejectedSynonym A word the user typed that also means the translation, but isn't the wanted one. It
     * makes this the second and last try. `null` on the first try.
     */
    data class DeSv(val formsQuestion: FormsQuestion?, val rejectedSynonym: String? = null) : TranslationQuestion {
        override val direction get() = QuizTranslationDirection.DE_SV

        val withForms: Boolean get() = formsQuestion != null
    }
}

val TranslationQuestion.facets: List<QuizFacet>
    get() = when (this) {
        is TranslationQuestion.SvDe -> listOf(QuizFacet.SV_DE)
        is TranslationQuestion.DeSv -> listOfNotNull(QuizFacet.DE_SV, QuizFacet.FORMS.takeIf { withForms })
    }
