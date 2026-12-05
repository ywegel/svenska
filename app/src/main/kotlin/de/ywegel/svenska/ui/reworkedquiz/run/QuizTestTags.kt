package de.ywegel.svenska.ui.reworkedquiz.run

/**
 * Marks which screen of a quiz run is shown, one tag per screen of [QuizStepContent] and [QuizRunScreen]. Tests find
 * the screen by it, so they don't depend on the texts of its buttons.
 */
object QuizTestTags {
    const val WORD_INTRO = "quiz_word_intro"
    const val FORMS_INTRO = "quiz_forms_intro"
    const val TRANSLATION_QUESTION = "quiz_translation_question"
    const val TRANSLATION_RESULT = "quiz_translation_result"
    const val NOUN_FORMS_QUESTION = "quiz_noun_forms_question"
    const val FORM_FIELDS_QUESTION = "quiz_form_fields_question"
    const val FORMS_RESULT = "quiz_forms_result"
    const val BREAK = "quiz_break"
    const val SUMMARY = "quiz_summary"
}
