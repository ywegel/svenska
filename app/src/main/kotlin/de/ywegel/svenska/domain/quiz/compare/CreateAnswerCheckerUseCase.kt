package de.ywegel.svenska.domain.quiz.compare

import de.ywegel.svenska.data.VocabularyRepository
import javax.inject.Inject

/**
 * Builds the [AnswerChecker] of a quiz session with the words of all vocabulary rows as known words, and their
 * translations to tell another word with the same translation. Built once per
 * session, as the vocabulary grows over time.
 */
class CreateAnswerCheckerUseCase @Inject constructor(
    private val vocabularyRepository: VocabularyRepository,
) {
    suspend operator fun invoke(): AnswerChecker {
        val vocabularies = vocabularyRepository.getAllVocabulariesSnapshot(containerId = null)
        return AnswerChecker(translationsByWord = vocabularies.groupBy({ it.word }, { it.translation }))
    }
}
