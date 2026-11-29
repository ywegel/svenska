package de.ywegel.svenska.ui.reworkedquiz.question

/** Which way a translation card asks, with what only that way has. */
sealed interface TranslationQuestion {
    /**
     * @property rightInARow How many times in a row the word was answered right, while that unlocks its forms. `null`
     * once the forms are unlocked or if they can't be.
     */
    data class SvDe(val rightInARow: Int?) : TranslationQuestion

    /** @property withForms The forms are asked right after the translation. */
    data class DeSv(val withForms: Boolean) : TranslationQuestion
}
