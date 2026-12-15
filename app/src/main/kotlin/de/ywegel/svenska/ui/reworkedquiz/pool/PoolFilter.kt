package de.ywegel.svenska.ui.reworkedquiz.pool

import de.ywegel.svenska.data.model.quiz.QuizPoolStatus

/**
 * Which pool words the list shows. The [statuses] are OR among themselves, [checkForms] narrows them further down.
 * Nothing selected shows all words.
 */
data class PoolFilter(val statuses: Set<QuizPoolStatus> = emptySet(), val checkForms: Boolean = false) {
    val isActive: Boolean get() = statuses.isNotEmpty() || checkForms
}
