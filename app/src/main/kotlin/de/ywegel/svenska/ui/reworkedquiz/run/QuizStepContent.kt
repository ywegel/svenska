package de.ywegel.svenska.ui.reworkedquiz.run

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.domain.quiz.FormsQuestion
import de.ywegel.svenska.domain.quiz.RatingOverride
import de.ywegel.svenska.domain.quiz.compare.AnswerVerdict
import de.ywegel.svenska.domain.quiz.step.QuizStep
import de.ywegel.svenska.domain.quiz.step.TranslationCheck
import de.ywegel.svenska.domain.quiz.step.TypedForms
import de.ywegel.svenska.domain.words.withAffixes
import de.ywegel.svenska.ui.reworkedquiz.answer.AnsweredTranslationRow
import de.ywegel.svenska.ui.reworkedquiz.answer.answerLine
import de.ywegel.svenska.ui.reworkedquiz.answer.toAnswered
import de.ywegel.svenska.ui.reworkedquiz.intro.FormsIntroScreen
import de.ywegel.svenska.ui.reworkedquiz.intro.WordIntroScreen
import de.ywegel.svenska.ui.reworkedquiz.question.FormFieldsQuestionScreen
import de.ywegel.svenska.ui.reworkedquiz.question.FormsResultScreen
import de.ywegel.svenska.ui.reworkedquiz.question.NounFormsQuestionScreen
import de.ywegel.svenska.ui.reworkedquiz.question.TranslationQuestionScreen
import de.ywegel.svenska.ui.reworkedquiz.question.TranslationResultScreen
import one.felsen.fsrskt.fsrs6.FsrsRating
import kotlin.time.Instant

// TODO: Count today's new cards against the daily limit, the chip shows these until then
private const val NEW_CARD_NUMBER_PLACEHOLDER = 0
private const val DAILY_LIMIT_PLACEHOLDER = 0

/**
 * Draws the screen of one [step] of a card. What is typed stays here until it is checked, so call it in a `key` of
 * the card: a new card starts with empty fields.
 */
@Suppress("detekt:LongParameterList", "detekt:LongMethod")
@Composable
fun QuizStepContent(
    step: QuizStep,
    onCheckTranslation: (String) -> Unit,
    onCheckForms: (TypedForms) -> Unit,
    onRevealAnswer: () -> Unit,
    onRevealForms: () -> Unit,
    onOverride: (RatingOverride) -> Unit,
    onUndoOverride: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
) {
    // One per card: the answer field keeps the keyboard open from the question to the result
    val focusRequester = remember { FocusRequester() }
    RatingHaptics(step)

    when (step) {
        is QuizStep.WordIntro -> WordIntroScreen(
            vocabulary = step.vocabulary,
            numberToday = NEW_CARD_NUMBER_PLACEHOLDER,
            dailyLimit = DAILY_LIMIT_PLACEHOLDER,
            onGotIt = onNext,
            modifier = modifier.testTag(QuizTestTags.WORD_INTRO),
            topBar = topBar,
        )

        is QuizStep.FormsIntro -> FormsIntroScreen(
            vocabulary = step.vocabulary,
            numberToday = NEW_CARD_NUMBER_PLACEHOLDER,
            dailyLimit = DAILY_LIMIT_PLACEHOLDER,
            onGotIt = onNext,
            // TODO: Show the rule of the word's group
            ruleHint = null,
            modifier = modifier.testTag(QuizTestTags.FORMS_INTRO),
            topBar = topBar,
        )

        is QuizStep.TranslationAsked -> {
            // A second try starts empty
            var answer by rememberSaveable(step.question) { mutableStateOf("") }
            TranslationQuestionScreen(
                vocabulary = step.vocabulary,
                question = step.question,
                answer = answer,
                onAnswerChange = { answer = it },
                onCheck = { onCheckTranslation(answer) },
                onRevealAnswer = onRevealAnswer,
                // TODO: Open the word for editing, once the session can skip an edited word
                onFormsNeedReviewClick = {},
                focusRequester = focusRequester,
                modifier = modifier.testTag(QuizTestTags.TRANSLATION_QUESTION),
                topBar = topBar,
            )
        }

        is QuizStep.TranslationAnswered -> TranslationResultScreen(
            vocabulary = step.vocabulary,
            question = step.check.question,
            answer = step.check.typed,
            result = step.check.toAnswered(),
            isOverridden = step.check.override != null,
            availableOverride = step.check.availableOverride,
            onNext = onNext,
            onOverride = onOverride,
            onUndoOverride = onUndoOverride,
            focusRequester = focusRequester,
            modifier = modifier.testTag(QuizTestTags.TRANSLATION_RESULT),
            topBar = topBar,
        )

        is QuizStep.FormsAsked -> {
            // Only the translation can be overridden here, and only to right: undo comes with the forms result
            val answeredTranslation = step.translation?.let { translation ->
                val onActuallyCorrect = { onOverride(RatingOverride.ACTUALLY_CORRECT) }
                @Composable {
                    AnsweredTranslation(
                        vocabulary = step.vocabulary,
                        check = translation,
                        onActuallyCorrect = onActuallyCorrect.takeIf {
                            translation.availableOverride == RatingOverride.ACTUALLY_CORRECT
                        },
                    )
                }
            }
            when (val question = step.question) {
                is FormsQuestion.Noun -> {
                    var gender by rememberSaveable { mutableStateOf<Gender?>(null) }
                    var plural by rememberSaveable { mutableStateOf("") }
                    NounFormsQuestionScreen(
                        vocabulary = step.vocabulary,
                        answeredTranslation = answeredTranslation,
                        gender = gender,
                        onGenderSelect = { gender = it },
                        plural = plural,
                        onPluralChange = { plural = it },
                        onCheck = { onCheckForms(TypedForms(gender, listOf(plural))) },
                        onRevealForms = onRevealForms,
                        focusRequester = focusRequester,
                        modifier = modifier.testTag(QuizTestTags.NOUN_FORMS_QUESTION),
                        topBar = topBar,
                    )
                }

                is FormsQuestion.Verb, is FormsQuestion.Adjective -> {
                    var answers by rememberSaveable { mutableStateOf(List(question.forms.size) { "" }) }
                    FormFieldsQuestionScreen(
                        vocabulary = step.vocabulary,
                        answeredTranslation = answeredTranslation,
                        answers = answers,
                        onAnswerChange = { index, answer ->
                            answers = answers.toMutableList().apply { set(index, answer) }
                        },
                        onCheck = { onCheckForms(TypedForms(gender = null, answers)) },
                        onRevealForms = onRevealForms,
                        focusRequester = focusRequester,
                        modifier = modifier.testTag(QuizTestTags.FORM_FIELDS_QUESTION),
                        topBar = topBar,
                    )
                }
            }
        }

        is QuizStep.FormsAnswered -> FormsResultScreen(
            vocabulary = step.vocabulary,
            answeredTranslation = step.translation?.let { translation ->
                @Composable { AnsweredTranslation(step.vocabulary, translation, onActuallyCorrect = null) }
            },
            answer = step.check.answerLine,
            result = step.check.toAnswered(),
            isOverridden = step.check.override != null,
            availableOverride = step.check.availableOverride,
            // TODO: Show the rule of the word's group and when the word comes again
            rule = null,
            onRuleClick = {},
            nextReviews = null,
            onNext = onNext,
            onOverride = onOverride,
            onUndoOverride = onUndoOverride,
            focusRequester = focusRequester,
            modifier = modifier.testTag(QuizTestTags.FORMS_RESULT),
            topBar = topBar,
        )
    }
}

/** The Swedish word asked before its forms, shrunk to one line above them. */
@Composable
private fun AnsweredTranslation(vocabulary: Vocabulary, check: TranslationCheck, onActuallyCorrect: (() -> Unit)?) {
    AnsweredTranslationRow(
        prompt = vocabulary.translation,
        // "Reveal answer" typed nothing, so there is nothing to cross out
        wrongAnswer = check.typed.takeIf { check.verdict != AnswerVerdict.Correct && it.isNotBlank() },
        expected = vocabulary.withAffixes(),
        rating = check.rating,
        onActuallyCorrect = onActuallyCorrect,
    )
}

/**
 * A short vibration when a check shows its rating: confirm for Good and Easy, reject for Again, none for Hard. Only
 * once per check, an override doesn't vibrate again.
 */
@Composable
private fun RatingHaptics(step: QuizStep) {
    val (checkedAt, rating) = step.newestRating() ?: return
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(checkedAt) {
        when (rating) {
            FsrsRating.GOOD, FsrsRating.EASY -> haptics.performHapticFeedback(HapticFeedbackType.Confirm)
            FsrsRating.AGAIN -> haptics.performHapticFeedback(HapticFeedbackType.Reject)
            FsrsRating.HARD -> Unit
        }
    }
}

/** When the newest check of the step was made, with its rating. `null` while nothing of it is checked. */
private fun QuizStep.newestRating(): Pair<Instant, FsrsRating>? = when (this) {
    is QuizStep.TranslationAnswered -> check.checkedAt to check.rating
    is QuizStep.FormsAsked -> translation?.let { it.checkedAt to it.rating }
    is QuizStep.FormsAnswered -> check.checkedAt to check.rating
    is QuizStep.WordIntro, is QuizStep.FormsIntro, is QuizStep.TranslationAsked -> null
}
