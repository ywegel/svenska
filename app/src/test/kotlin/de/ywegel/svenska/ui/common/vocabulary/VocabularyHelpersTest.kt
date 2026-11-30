package de.ywegel.svenska.ui.common.vocabulary

import org.junit.jupiter.api.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo

class VocabularyHelpersTest {

    @Test
    fun `stringWithHighlightSeparators highlights every pair of stars on its own`() {
        // When
        val result = stringWithHighlightSeparators("nyck*el* → nyckl*ar*")

        // Then
        expectThat(result.text).isEqualTo("nyckel → nycklar")
        expectThat(result.spanStyles.map { it.start to it.end }).isEqualTo(listOf(4 to 6, 14 to 16))
    }
}
