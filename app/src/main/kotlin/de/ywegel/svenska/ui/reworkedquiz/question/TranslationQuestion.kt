package de.ywegel.svenska.ui.reworkedquiz.question

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.quiz.QuizFacet

/** Which way a translation card asks, with what only that way has. */
sealed interface TranslationQuestion {
    /**
     * @property rightInARow How many times in a row the word was answered right, while that unlocks its forms. `null`
     * once the forms are unlocked or if they can't be.
     */
    data class SvDe(val rightInARow: Int?) : TranslationQuestion

    /**
     * @property withForms The forms are asked right after the translation.
     * @property rejectedSynonym A word the user typed that also means the translation, but isn't the wanted one. It
     * makes this a second try. `null` on the first try.
     */
    data class DeSv(val withForms: Boolean, val rejectedSynonym: String? = null) : TranslationQuestion
}

internal val TranslationQuestion.facets: List<QuizFacet>
    get() = when (this) {
        is TranslationQuestion.SvDe -> listOf(QuizFacet.SV_DE)
        is TranslationQuestion.DeSv -> listOfNotNull(QuizFacet.DE_SV, QuizFacet.FORMS.takeIf { withForms })
    }

@Composable
internal fun TranslationQuestion.promptLabel(): String = stringResource(
    when (this) {
        is TranslationQuestion.SvDe -> R.string.reworkedQuiz_label_swedish
        is TranslationQuestion.DeSv -> R.string.reworkedQuiz_label_german
    },
)

@Composable
internal fun TranslationQuestion.answerLabel(): String = stringResource(
    when (this) {
        is TranslationQuestion.SvDe -> R.string.reworkedQuiz_label_german
        is TranslationQuestion.DeSv -> R.string.reworkedQuiz_label_swedish
    },
)
