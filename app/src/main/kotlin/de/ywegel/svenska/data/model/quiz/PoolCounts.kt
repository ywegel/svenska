package de.ywegel.svenska.data.model.quiz

/**
 * How many words of the quiz pool are in which state.
 *
 * @property formsNeedReview Words whose forms the user has to check, whatever their [QuizPoolStatus] is.
 */
data class PoolCounts(val queued: Int, val active: Int, val formsNeedReview: Int)
