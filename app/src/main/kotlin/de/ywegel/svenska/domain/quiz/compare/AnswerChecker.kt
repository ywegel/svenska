package de.ywegel.svenska.domain.quiz.compare

import kotlin.math.abs

sealed interface AnswerVerdict {
    data object Correct : AnswerVerdict

    data class Typo(val alignment: List<EditStep>) : AnswerVerdict

    data object Wrong : AnswerVerdict
}

/**
 * Decides whether a typed answer is correct, close enough to count as a typo, or wrong. Both words and sentences are
 * accepted. Typing a different known word is never a typo, even if it is only one letter away: andra is no typo of
 * ändra.
 *
 * @param translationsByWord The known words with their translations, to tell another word with the same translation. A
 * word can be known without a translation.
 */
class AnswerChecker(translationsByWord: Map<String, Collection<String>>) {
    private val translationsByWord = translationsByWord.entries
        .groupBy({ it.key.comparable() }, { it.value })
        .mapValues { (_, translations) -> translations.flatten().mapTo(HashSet()) { it.comparable() } }

    /**
     * Whether [typed] is another known word with the same [translation] as [expected], e.g. god when bra is asked for
     * "gut". Such an answer is not wrong, just not the wanted word, so the user gets a second try. Only an exact match
     * counts, a typo of another word is not guessed at.
     */
    fun isOtherWordWithSameTranslation(typed: String, expected: String, translation: String): Boolean {
        val comparableTyped = typed.comparable()
        return comparableTyped != expected.comparable() &&
            translation.comparable() in translationsByWord[comparableTyped].orEmpty()
    }

    /**
     * Checks each word on its own, so short words keep their strict tolerance: en is no typo of ett, even in a long
     * phrase. Punctuation and extra whitespace are ignored, a missing or extra word is wrong. A [AnswerVerdict.Typo]
     * aligns the whole phrase, with each correct word as a single [EditStep.Match].
     */
    fun check(typed: String, expected: String): AnswerVerdict {
        val typedWords = typed.words()
        val expectedWords = expected.words()
        if (typedWords.size != expectedWords.size) return AnswerVerdict.Wrong

        val alignment = typedWords
            .zip(expectedWords) { t, e ->
                when (val verdict = checkWord(t, e)) {
                    AnswerVerdict.Wrong -> return AnswerVerdict.Wrong
                    AnswerVerdict.Correct -> listOf(EditStep.Match(t, e))
                    is AnswerVerdict.Typo -> verdict.alignment
                }
            }
            .reduceOrNull { joined, word -> joined + EditStep.Match(" ", " ") + word }
            .orEmpty()

        return if (alignment.all { it is EditStep.Match }) AnswerVerdict.Correct else AnswerVerdict.Typo(alignment)
    }

    private fun checkWord(typed: String, expected: String): AnswerVerdict {
        val comparableTyped = typed.comparable()
        val comparableExpected = expected.comparable()
        val allowedEdits = allowedEdits(comparableExpected.length)

        return when {
            comparableTyped == comparableExpected -> AnswerVerdict.Correct
            comparableTyped in translationsByWord -> AnswerVerdict.Wrong
            // Each letter of length difference costs at least one edit, so the table is not needed
            abs(comparableTyped.length - comparableExpected.length) > allowedEdits -> AnswerVerdict.Wrong
            else -> typoOrWrong(typed.trim(), expected.trim(), allowedEdits)
        }
    }

    private fun typoOrWrong(typed: String, expected: String, allowedEdits: Int): AnswerVerdict {
        val alignment = OptimalStringAlignment.alignment(typed, expected)
        val edits = alignment.count { it !is EditStep.Match }
        return if (edits <= allowedEdits) AnswerVerdict.Typo(alignment) else AnswerVerdict.Wrong
    }

    // One edit is a third of a three letter word, so short words like bil or hus get no tolerance
    private fun allowedEdits(expectedLength: Int): Int = when {
        expectedLength <= SHORT_WORD_MAX_LENGTH -> 0
        expectedLength <= MEDIUM_WORD_MAX_LENGTH -> 1
        else -> 2
    }

    // Hyphens and apostrophes stay part of the word
    private val wordRegex = Regex("""[^\s.,!?;:]+""")

    private fun String.words(): List<String> = wordRegex.findAll(this).map { it.value }.toList()

    private companion object {
        const val SHORT_WORD_MAX_LENGTH = 3
        const val MEDIUM_WORD_MAX_LENGTH = 7
    }
}
