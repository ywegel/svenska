package de.ywegel.svenska.userflows

import dagger.hilt.android.testing.HiltAndroidTest
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.Gender
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.data.model.vocabulary
import one.felsen.fsrskt.fsrs6.FsrsRating
import org.junit.Test

@Suppress("TooManyFunctions")
@HiltAndroidTest
class ReworkedQuizFlowTest : UserFlowTest() {

    @Test
    fun `the quiz button opens the quiz start screen`() {
        // Given
        launchApp()

        // When
        container { openNewQuiz() }

        // Then
        quizStart { assertQuizStartIsVisible() }
    }

    @Test
    fun `start opens the first card`() {
        // Given
        givenTackIsDue()
        launchApp()
        container { openNewQuiz() }

        // When
        quizStart { start() }

        // Then
        quiz {
            assertTranslationQuestion(prompt = "tack")
        }
    }

    @Test
    fun `the settings button opens the quiz settings`() {
        // Given
        launchApp()
        container { openNewQuiz() }

        // When
        quizStart { openSettings() }

        // Then
        quizStart { assertSettingsAreShown() }
    }

    @Test
    fun `free practice opens the word group quiz`() {
        // Given
        launchApp()
        container { openNewQuiz() }

        // When
        quizStart { openFreePractice() }

        // Then
        freePractice { assertNoWordsAreFound() }
    }

    @Test
    fun `the pool opens even with no words in it`() {
        // Given
        launchApp()
        container { openNewQuiz() }

        // When
        quizStart { openPool() }

        // Then
        quizStart { assertPoolIsOpen() }
    }

    @Test
    fun `words with doubtful forms lead to the pool`() {
        // Given
        givenNewWord(givenContainer(name = "Words"), TACK.copy(formsNeedReview = true))
        launchApp()
        container { openNewQuiz() }

        // When
        quizStart { openFormsToCheck() }

        // Then
        quizStart { assertPoolIsOpen() }
    }

    @Test
    fun `a right answer is rated Good`() {
        // Given
        givenTackIsDue()
        startQuiz()

        // When
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("danke")
            check()

            // Then
            assertTranslationResult(FsrsRating.GOOD, solution = "danke")
        }
    }

    @Test
    fun `a wrong answer is rated Again and shows the right one`() {
        // Given
        givenTackIsDue()
        startQuiz()

        // When
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("bitte")
            check()

            // Then
            assertTranslationResult(FsrsRating.AGAIN, solution = "danke")
        }
    }

    @Test
    fun `show answer is rated Again and shows the right one`() {
        // Given
        givenTackIsDue()
        startQuiz()

        // When
        quiz {
            assertTranslationQuestion(prompt = "tack")
            showAnswer()

            // Then
            assertTranslationResult(FsrsRating.AGAIN, solution = "danke")
        }
    }

    @Test
    fun `I was right counts a wrong answer as right and undo takes it back`() {
        // Given
        givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("bitte")
            check()

            // When
            claimRight()

            // Then
            assertTranslationResultOverridden(FsrsRating.GOOD)

            // When
            undo()

            // Then
            assertTranslationResult(FsrsRating.AGAIN, solution = "danke")
        }
    }

    @Test
    fun `after a wrong answer, next asks the same word again with an empty field`() {
        // Given
        givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("bitte")
            check()
            assertTranslationResult(FsrsRating.AGAIN, solution = "danke")

            // When
            next()

            // Then
            assertTranslationQuestion(prompt = "tack")
            assertAnswerIsEmpty()
        }
    }

    @Test
    fun `after the intro of a new word, got it asks the word`() {
        // Given
        val words = givenContainer(name = "Words")
        givenNewWord(words, TACK)
        startQuiz()
        quiz {
            assertWordIntro(word = "tack")

            // When
            gotIt()

            // Then
            assertTranslationQuestion(prompt = "tack")
        }
    }

    @Test
    fun `a right Swedish word asks its forms next and show forms rates them Again`() {
        // Given
        val words = givenContainer(name = "Words")
        givenWordReadyForForms(words, BIL, dueDirection = QuizTranslationDirection.DE_SV)
        startQuiz()
        quiz {
            assertFormsIntro()
            gotIt()
            assertTranslationQuestion(prompt = "Auto")
            typeAnswer("bil")

            // When
            check()

            // Then
            assertNounFormsQuestion(translationRating = FsrsRating.GOOD)

            // When
            showForms()

            // Then
            assertFormsResult(FsrsRating.AGAIN)
        }
    }

    @Test
    fun `I was right on a wrong Swedish word above its forms counts the word as right`() {
        // Given
        val words = givenContainer(name = "Words")
        givenWordReadyForForms(words, BIL, dueDirection = QuizTranslationDirection.DE_SV)
        startQuiz()
        quiz {
            assertFormsIntro()
            gotIt()
            assertTranslationQuestion(prompt = "Auto")
            typeAnswer("vagn")
            check()
            assertNounFormsQuestion()

            // When
            claimRight()

            // Then
            assertNounFormsQuestion(translationRating = FsrsRating.GOOD)
            assertRightCannotBeClaimed()
        }
    }

    @Test
    fun `the forms of a noun are checked with article and plural`() {
        // Given
        val words = givenContainer(name = "Words")
        givenWordReadyForForms(words, BIL)
        startQuiz()
        quiz {
            assertFormsIntro()
            gotIt()
            assertNounFormsQuestion()

            // When
            selectArticle("en")
            typeForm(R.string.addEdit_form_noun_plural, "bilar")
            check()

            // Then
            assertFormsResult(FsrsRating.GOOD)
        }
    }

    @Test
    fun `enter checks the answer and then goes on to the next card`() {
        // Given
        givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("danke")

            // When
            pressEnter()

            // Then
            assertTranslationResult(FsrsRating.GOOD, solution = "danke")

            // When
            pressEnter()

            // Then
            assertSummary(rightCount = 1, repeatedCount = 0)
        }
    }

    @Test
    fun `enter in a form jumps to the next form and checks after the last one`() {
        // Given
        val words = givenContainer(name = "Words")
        givenWordReadyForForms(words, SPELA)
        startQuiz()
        quiz {
            assertFormsIntro()
            gotIt()
            assertFormFieldsQuestion()
            typeForm(R.string.addEdit_form_verb_past, "spelade")

            // When
            pressEnter()

            // Then
            assertFormFieldsQuestion()
            assertFormFieldIsFocused(R.string.reworkedQuiz_form_supine_with_har)

            // When
            typeForm(R.string.reworkedQuiz_form_supine_with_har, "spelat")
            pressEnter()

            // Then
            assertFormsResult(FsrsRating.GOOD)
        }
    }

    @Test
    fun `after the last card, the summary shows how it went`() {
        // Given
        givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("danke")
            check()
            assertTranslationResult(FsrsRating.GOOD, solution = "danke")

            // When
            next()

            // Then
            assertSummary(rightCount = 1, repeatedCount = 0)
        }
    }

    @Test
    fun `done on the summary goes back to the quiz start screen`() {
        // Given
        givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("danke")
            check()
            next()
            assertSummary(rightCount = 1, repeatedCount = 0)

            // When
            done()
        }

        // Then
        quizStart { assertQuizStartIsVisible() }
    }

    @Test
    fun `closing the quiz asks first and keep going stays on the card`() {
        // Given
        givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")

            // When
            close()

            // Then
            assertLeaveIsAsked()

            // When
            keepGoing()

            // Then
            assertLeaveIsNotAsked()
            assertTranslationQuestion(prompt = "tack")
        }
    }

    @Test
    fun `back asks before leaving the quiz`() {
        // Given
        givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")

            // When
            pressBack()

            // Then
            assertLeaveIsAsked()
        }
    }

    @Test
    fun `leaving goes back to the quiz start screen and saves the answered card`() {
        // Given
        val tack = givenTackIsDue()
        startQuiz()
        quiz {
            assertTranslationQuestion(prompt = "tack")
            typeAnswer("danke")
            check()
            assertTranslationResult(FsrsRating.GOOD, solution = "danke")

            // When
            close()
            leave()
        }

        // Then
        quizStart { assertQuizStartIsVisible() }
        assertReviewIsSaved(tack)
    }

    private fun givenTackIsDue() = givenDueWord(givenContainer(name = "Words"), TACK, QuizTranslationDirection.SV_DE)

    private fun startQuiz() {
        launchApp()
        container { openNewQuiz() }
        quizStart { start() }
    }

    private companion object {
        val TACK = vocabulary(id = 0, word = "tack", translation = "danke", wordGroup = WordGroup.Other)

        val BIL = vocabulary(
            id = 0,
            word = "bil",
            translation = "Auto",
            wordGroup = WordGroup.Noun(WordGroup.NounSubgroup.AR),
        ).copy(gender = Gender.Ultra, ending = "en ar arna", form1 = "bilen", form2 = "bilar", form3 = "bilarna")

        val SPELA = vocabulary(
            id = 0,
            word = "spela",
            translation = "spielen",
            wordGroup = WordGroup.Verb(WordGroup.VerbSubgroup.GROUP_1),
        ).copy(gender = null, ending = "r de t", form1 = "spelar", form2 = "spelade", form3 = "spelat")
    }
}
