package de.ywegel.svenska.domain.quiz.compare

import de.ywegel.svenska.domain.quiz.compare.EditStep.Match
import de.ywegel.svenska.domain.quiz.compare.EditStep.SwappedLetters
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.argumentSet
import org.junit.jupiter.params.provider.MethodSource
import strikt.api.expectThat
import strikt.assertions.isA
import strikt.assertions.isEqualTo

class AnswerCheckerTest {
    private val checker = AnswerChecker(
        translationsByWord = listOf("andra", "ändra", "bil", "bilar", "s${NFD_A_RING}g").associateWith { emptyList() },
    )

    @ParameterizedTest
    @MethodSource("correctCases")
    fun `same answer is correct`(typed: String, expected: String) {
        // When
        val result = checker.check(typed, expected)

        // Then
        expectThat(result).isEqualTo(AnswerVerdict.Correct)
    }

    @ParameterizedTest
    @MethodSource("typoCases")
    fun `few edits for the word length are a typo`(typed: String, expected: String) {
        // When
        val result = checker.check(typed, expected)

        // Then
        expectThat(result).isA<AnswerVerdict.Typo>()
    }

    @ParameterizedTest
    @MethodSource("wrongCases")
    fun `too many edits or another known word are wrong`(typed: String, expected: String) {
        // When
        val result = checker.check(typed, expected)

        // Then
        expectThat(result).isEqualTo(AnswerVerdict.Wrong)
    }

    @Test
    fun `typo carries the alignment to mark the wrong letters`() {
        // When
        val result = checker.check("bialr", "bilar")

        // Then
        expectThat(result).isEqualTo(
            AnswerVerdict.Typo(listOf(Match("b", "b"), Match("i", "i"), SwappedLetters("al", "la"), Match("r", "r"))),
        )
    }

    @Test
    fun `phrase typo aligns correct words as one match each`() {
        // When
        val result = checker.check("tv\u00E5 bialr", "tv\u00E5 bilar")

        // Then
        expectThat(result).isEqualTo(
            AnswerVerdict.Typo(
                listOf(
                    Match("tv\u00E5", "tv\u00E5"),
                    Match(" ", " "),
                    Match("b", "b"),
                    Match("i", "i"),
                    SwappedLetters("al", "la"),
                    Match("r", "r"),
                ),
            ),
        )
    }

    @ParameterizedTest
    @MethodSource("sameTranslationCases")
    fun `only another known word with the same translation gets a second try`(
        typed: String,
        expected: Boolean,
    ) {
        // Given
        val checker = AnswerChecker(
            translationsByWord = mapOf(
                "bra" to listOf("gut"),
                "god" to listOf("Gut", "lecker"),
                "bil" to listOf("Auto"),
            ),
        )

        // When
        val result = checker.isOtherWordWithSameTranslation(typed, expected = "bra", translation = "gut")

        // Then
        expectThat(result).isEqualTo(expected)
    }

    companion object {
        @JvmStatic
        fun sameTranslationCases(): List<Arguments> = listOf(
            argumentSet("another word with the same translation", "god", true),
            argumentSet("in different case", " God ", true),
            argumentSet("the asked word itself", "bra", false),
            argumentSet("a typo of the other word", "godd", false),
            argumentSet("a known word with another translation", "bil", false),
        )

        private const val NFD_A_RING = "a\u030A"

        @JvmStatic
        fun correctCases(): List<Arguments> = listOf(
            argumentSet("equal", "bilar", "bilar"),
            argumentSet("different case", "Bilar", "bilar"),
            argumentSet("surrounding whitespace", " bilar ", "bilar"),
            argumentSet("decomposed å", "s${NFD_A_RING}g", "såg"),
            argumentSet("empty", "", ""),
            argumentSet("phrase", "tycka om", "tycka om"),
            argumentSet("phrase with extra whitespace", "tycka   om", "tycka om"),
            argumentSet("phrase without punctuation", "hur mår du", "Hur mår du?"),
        )

        @JvmStatic
        fun typoCases(): List<Arguments> = listOf(
            argumentSet("swapped letters", "bialr", "bilar"),
            argumentSet("one edit in a four letter word", "kat", "katt"),
            argumentSet("one edit in a seven letter word", "flicor", "flickor"),
            argumentSet("two edits in an eight letter word", "arbtaer", "arbetare"),
            argumentSet("a for ä when the typed word is unknown", "hamta", "hämta"),
            argumentSet("one edit in one word of a phrase", "att ha ont i huvdet", "att ha ont i huvudet"),
        )

        @JvmStatic
        fun wrongCases(): List<Arguments> = listOf(
            argumentSet("one edit in a three letter word", "bul", "bil"),
            argumentSet("two edits in a seven letter word", "flockar", "flickor"),
            argumentSet("three edits in an eight letter word", "arbetxyz", "arbetare"),
            argumentSet("length differs more than the tolerance", "bilarnas", "bilar"),
            argumentSet("another known word", "andra", "ändra"),
            argumentSet("another known word in different case", "Andra", "ändra"),
            argumentSet("another known word stored decomposed", "såg", "sågs"),
            argumentSet("wrong article in a phrase", "en bilar", "ett bilar"),
            argumentSet("missing word in a phrase", "tycka", "tycka om"),
            argumentSet("another known word in a phrase", "andra bilar", "ändra bilar"),
        )
    }
}
