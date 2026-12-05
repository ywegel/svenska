package de.ywegel.svenska.userflows.robots

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.AnnotatedString
import de.ywegel.svenska.R
import de.ywegel.svenska.ui.reworkedquiz.run.QuizTestTags
import one.felsen.fsrskt.fsrs6.FsrsRating

/**
 * The screens of a quiz session, from the first card to the summary. Each `assert…` of a screen waits for the screen's
 * [QuizTestTags] tag, so it also waits for the card to change, and looks for the given content only on that screen.
 */
@Suppress("TooManyFunctions")
class QuizRobot(composeRule: AndroidComposeTestRule<*, *>) : Robot(composeRule) {

    fun assertWordIntro(word: String) = assertScreen(QuizTestTags.WORD_INTRO, hasText(word))

    fun assertFormsIntro() = assertScreen(QuizTestTags.FORMS_INTRO)

    fun assertTranslationQuestion(prompt: String) = assertScreen(QuizTestTags.TRANSLATION_QUESTION, hasText(prompt))

    fun assertTranslationResult(rating: FsrsRating, solution: String) =
        assertScreen(QuizTestTags.TRANSLATION_RESULT, answerFieldRated(ratingLabel(rating)), hasText(solution))

    /** After "I was right" or "Easy", the rating is marked as the user's. */
    fun assertTranslationResultOverridden(rating: FsrsRating) =
        assertScreen(QuizTestTags.TRANSLATION_RESULT, answerFieldRated(overriddenRatingLabel(rating)))

    /** @param translationRating The rating of the Swedish word asked above the forms, `null` if none is shown. */
    fun assertNounFormsQuestion(translationRating: FsrsRating? = null) = assertScreen(
        QuizTestTags.NOUN_FORMS_QUESTION,
        *listOfNotNull(translationRating?.let { hasText(ratingLabel(it)) }).toTypedArray(),
    )

    fun assertFormFieldsQuestion() = assertScreen(QuizTestTags.FORM_FIELDS_QUESTION)

    // The rating of the forms, not the one of the Swedish word in the row above them
    fun assertFormsResult(rating: FsrsRating) =
        assertScreen(QuizTestTags.FORMS_RESULT, answerFieldRated(ratingLabel(rating)))

    fun assertSummary(rightCount: Int, repeatedCount: Int) = assertScreen(
        QuizTestTags.SUMMARY,
        hasContentDescription(string(R.string.reworkedQuiz_answer_split, rightCount, repeatedCount)),
    )

    /** Into the only field of a translation question. */
    fun typeAnswer(answer: String) {
        composeRule.onNode(hasSetTextAction()).performTextReplacement(answer)
    }

    fun assertAnswerIsEmpty() {
        composeRule.onNode(hasSetTextAction()).assert(hasEditableText(""))
    }

    fun selectArticle(article: String) = clickOn(hasText(article) and hasClickAction())

    /** Into the field of the form with the label [field], e.g. the plural. */
    fun typeForm(@StringRes field: Int, form: String) {
        composeRule.onNode(formField(field)).performTextReplacement(form)
    }

    fun assertFormFieldIsFocused(@StringRes field: Int) {
        composeRule.onNode(formField(field)).assertIsFocused()
    }

    fun check() = clickOnText(string(R.string.reworkedQuiz_action_check))

    /** The enter key of the keyboard, in the field that has the focus. */
    fun pressEnter() {
        composeRule.onNode(isFocused()).performImeAction()
    }

    fun showAnswer() = clickOnText(string(R.string.reworkedQuiz_action_show_answer))

    fun showForms() = clickOnText(string(R.string.reworkedQuiz_action_show_forms))

    fun claimRight() = clickOnText(string(R.string.reworkedQuiz_action_actually_correct))

    fun assertRightCannotBeClaimed() =
        assertDoesNotExist(hasText(string(R.string.reworkedQuiz_action_actually_correct)))

    fun undo() = clickOnText(string(R.string.reworkedQuiz_action_undo))

    fun next() = clickOnText(string(R.string.reworkedQuiz_action_next))

    fun gotIt() = clickOnText(string(R.string.reworkedQuiz_action_got_it))

    fun done() = clickOnText(string(R.string.reworkedQuiz_action_done))

    fun close() = clickOnDescription(R.string.reworkedQuiz_close)

    fun assertLeaveIsAsked() = assertEventuallyDisplayed(hasText(string(R.string.reworkedQuiz_leave_title)))

    fun assertLeaveIsNotAsked() = assertDoesNotExist(hasText(string(R.string.reworkedQuiz_leave_title)))

    fun keepGoing() = clickOnText(string(R.string.reworkedQuiz_leave_keep_going))

    fun leave() = clickOnText(string(R.string.reworkedQuiz_leave_confirm))

    // The content only has to exist: on Robolectric's small screen, e.g. the summary's numbers are below the fold
    private fun assertScreen(tag: String, vararg content: SemanticsMatcher) {
        assertEventuallyDisplayed(hasTestTag(tag))
        content.forEach { assertEventuallyExists(it and hasAnyAncestor(hasTestTag(tag))) }
    }

    // A result shows its rating at the end of the answer field, which merges it into the field's texts
    private fun answerFieldRated(label: String) = hasSetTextAction() and hasText(label)

    private fun formField(@StringRes field: Int) = hasSetTextAction() and hasText(string(field))

    private fun hasEditableText(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString(text))

    private fun overriddenRatingLabel(rating: FsrsRating) = string(
        R.string.reworkedQuiz_rating_with_note,
        ratingLabel(rating),
        string(R.string.reworkedQuiz_rating_note_overridden),
    )

    private fun ratingLabel(rating: FsrsRating): String = string(
        when (rating) {
            FsrsRating.AGAIN -> R.string.reworkedQuiz_rating_again
            FsrsRating.HARD -> R.string.reworkedQuiz_rating_hard
            FsrsRating.GOOD -> R.string.reworkedQuiz_rating_good
            FsrsRating.EASY -> R.string.reworkedQuiz_rating_easy
        },
    )
}
