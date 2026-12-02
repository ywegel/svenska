package de.ywegel.svenska.ui.reworkedquiz.question

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.ywegel.svenska.R
import de.ywegel.svenska.domain.quiz.step.TranslationQuestion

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
