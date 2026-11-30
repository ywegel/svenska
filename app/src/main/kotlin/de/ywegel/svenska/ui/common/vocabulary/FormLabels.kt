package de.ywegel.svenska.ui.common.vocabulary

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.WordGroup

/** The names of a word's base form and of its forms, in the order of form1 to form3. */
class FormLabels(val base: String, val forms: List<String>)

/** `null` for [WordGroup.Other], which has no forms. */
@Composable
fun formLabels(wordGroup: WordGroup): FormLabels? = when (wordGroup) {
    is WordGroup.Noun -> FormLabels(
        base = stringResource(R.string.addEdit_form_noun_indefinite),
        forms = listOf(
            stringResource(R.string.addEdit_form_noun_definite),
            stringResource(R.string.addEdit_form_noun_plural),
            stringResource(R.string.addEdit_form_noun_definite_plural),
        ),
    )

    is WordGroup.Verb -> FormLabels(
        base = stringResource(R.string.addEdit_form_verb_infinitive),
        forms = listOf(
            stringResource(R.string.addEdit_form_verb_present),
            stringResource(R.string.addEdit_form_verb_past),
            stringResource(R.string.addEdit_form_verb_supine),
        ),
    )

    WordGroup.Adjective -> FormLabels(
        base = stringResource(R.string.addEdit_form_adjective_base),
        forms = listOf(
            stringResource(R.string.addEdit_form_adjective_neuter),
            stringResource(R.string.addEdit_form_adjective_plural),
        ),
    )

    WordGroup.Other -> null
}
