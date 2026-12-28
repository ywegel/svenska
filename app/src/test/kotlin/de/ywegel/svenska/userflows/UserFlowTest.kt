package de.ywegel.svenska.userflows

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.ramcosta.composedestinations.generated.destinations.ContainerScreenDestination
import com.ramcosta.composedestinations.spec.Direction
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltTestApplication
import de.ywegel.svenska.HiltTestActivity
import de.ywegel.svenska.data.ContainerRepository
import de.ywegel.svenska.data.VocabularyRepository
import de.ywegel.svenska.data.db.VocabularyDatabase
import de.ywegel.svenska.data.db.quiz.FsrsColumns
import de.ywegel.svenska.data.db.quiz.QuizPoolEntry
import de.ywegel.svenska.data.db.quiz.TranslationFacetCard
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.VocabularyContainer
import de.ywegel.svenska.data.model.WordGroup
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.data.model.vocabulary
import de.ywegel.svenska.di.ApplicationScope
import de.ywegel.svenska.domain.quiz.FORMS_UNLOCK_STREAK
import de.ywegel.svenska.navigation.AppNavigation
import de.ywegel.svenska.ui.theme.SvenskaTheme
import de.ywegel.svenska.userflows.robots.AddEditRobot
import de.ywegel.svenska.userflows.robots.ContainerRobot
import de.ywegel.svenska.userflows.robots.FreePracticeRobot
import de.ywegel.svenska.userflows.robots.OverviewRobot
import de.ywegel.svenska.userflows.robots.QuizRobot
import de.ywegel.svenska.userflows.robots.QuizStartRobot
import de.ywegel.svenska.userflows.robots.SearchRobot
import de.ywegel.svenska.userflows.robots.SettingsRobot
import de.ywegel.svenska.userflows.robots.VocabularyDetailRobot
import de.ywegel.svenska.userflows.robots.WordGroupsRobot
import de.ywegel.svenska.userflows.robots.WordImporterRobot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import strikt.api.expectThat
import strikt.assertions.isEmpty
import strikt.assertions.isEqualTo
import strikt.assertions.single
import javax.inject.Inject
import kotlin.time.Duration.Companion.days

// Subclasses still need @HiltAndroidTest, Hilt does not pick it up from the base class
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class, sdk = [Config.TARGET_SDK])
abstract class UserFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    // Outside of the compose rule, because leaving the quiz by closing the activity still saves reviews
    @get:Rule(order = 1)
    val closeDatabaseRule = object : ExternalResource() {
        override fun after() {
            awaitBackgroundSaves()
            database.close()
        }
    }

    @get:Rule(order = 2)
    val composeRule = createAndroidComposeRule<HiltTestActivity>()

    @Inject
    lateinit var containerRepository: ContainerRepository

    @Inject
    lateinit var vocabularyRepository: VocabularyRepository

    @Inject
    lateinit var database: VocabularyDatabase

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Before
    fun injectDependencies() {
        hiltRule.inject()
    }

    private fun awaitBackgroundSaves() = runBlocking {
        applicationScope.coroutineContext.job.children.forEach { it.join() }
    }

    // Bypasses MainActivity, so onboarding and the consent sheet never show up
    protected fun launchApp(startRoute: Direction = ContainerScreenDestination) {
        composeRule.setContent {
            SvenskaTheme {
                AppNavigation(startRoute = startRoute)
            }
        }
    }

    protected fun givenContainer(name: String): VocabularyContainer = runBlocking {
        val id = containerRepository.upsertContainer(VocabularyContainer(name = name))
        VocabularyContainer(id = id.toInt(), name = name)
    }

    protected fun givenVocabulary(
        container: VocabularyContainer,
        word: String,
        translation: String,
        wordGroup: WordGroup,
    ): Unit = runBlocking {
        vocabularyRepository.upsertVocabulary(
            vocabulary(
                id = 0,
                containerId = container.id,
                word = word,
                translation = translation,
                wordGroup = wordGroup,
            ),
        )
    }

    /** Stores the [vocabulary] as it is and returns it with its generated id. */
    protected fun givenVocabulary(vocabulary: Vocabulary): Vocabulary = runBlocking {
        val id = vocabularyRepository.upsertVocabulary(vocabulary)
        vocabulary.copy(id = id.toInt())
    }

    /** Ignores id and timestamps, the database and the save generate them. */
    protected fun assertSavedVocabularyIs(container: VocabularyContainer, expected: Vocabulary) {
        val saved = runBlocking { vocabularyRepository.getAllVocabulariesSnapshot(container.id) }
        expectThat(saved).single().get { withoutGeneratedValues() }.isEqualTo(expected.withoutGeneratedValues())
    }

    protected fun assertNoVocabularyIsSaved(container: VocabularyContainer) {
        val saved = runBlocking { vocabularyRepository.getAllVocabulariesSnapshot(container.id) }
        expectThat(saved).isEmpty()
    }

    /** In the quiz pool, but not introduced yet, so the next session introduces it. */
    protected fun givenNewWord(container: VocabularyContainer, vocabulary: Vocabulary): Vocabulary = runBlocking {
        val word = givenVocabulary(vocabulary.copy(containerId = container.id))
        database.quizPool().insert(QuizPoolEntry(vocabularyId = word.id, queuedAt = System.currentTimeMillis()))
        word
    }

    /** Introduced a day ago, with the card of its [direction] due. */
    protected fun givenDueWord(
        container: VocabularyContainer,
        vocabulary: Vocabulary,
        direction: QuizTranslationDirection,
    ): Vocabulary = givenIntroducedWord(container, vocabulary, svDeStreak = 0, dueDirection = direction)

    /**
     * Right often enough in a row to unlock its forms, so the next session introduces them. With a [dueDirection],
     * the card of that direction is due as well, a due DE_SV card asks the forms right after the Swedish word.
     */
    protected fun givenWordReadyForForms(
        container: VocabularyContainer,
        vocabulary: Vocabulary,
        dueDirection: QuizTranslationDirection? = null,
    ): Vocabulary = givenIntroducedWord(container, vocabulary, svDeStreak = FORMS_UNLOCK_STREAK, dueDirection)

    private fun givenIntroducedWord(
        container: VocabularyContainer,
        vocabulary: Vocabulary,
        svDeStreak: Int,
        dueDirection: QuizTranslationDirection?,
    ): Vocabulary = runBlocking {
        val word = givenVocabulary(vocabulary.copy(containerId = container.id))
        val dayAgo = System.currentTimeMillis() - 1.days.inWholeMilliseconds
        database.quizPool().insert(
            QuizPoolEntry(vocabularyId = word.id, queuedAt = dayAgo, introducedAt = dayAgo, svDeStreak = svDeStreak),
        )
        dueDirection?.let {
            database.reviewDao().insertTranslationCardIfAbsent(
                TranslationFacetCard(word.id, it, FsrsColumns.newCard(due = dayAgo)),
            )
        }
        word
    }

    // Leaving the quiz saves in the background, after the screen is gone
    protected fun assertReviewIsSaved(vocabulary: Vocabulary) {
        composeRule.waitUntil(SAVE_TIMEOUT_MS) {
            runBlocking { database.reviewDao().getLogs(vocabulary.id) }.isNotEmpty()
        }
    }

    private fun Vocabulary.withoutGeneratedValues() = copy(id = 0, created = 0, lastEdited = 0)

    protected fun container(block: ContainerRobot.() -> Unit) = ContainerRobot(composeRule).block()

    protected fun overview(block: OverviewRobot.() -> Unit) = OverviewRobot(composeRule).block()

    protected fun vocabularyDetail(block: VocabularyDetailRobot.() -> Unit) = VocabularyDetailRobot(composeRule).block()

    protected fun addEdit(block: AddEditRobot.() -> Unit) = AddEditRobot(composeRule).block()

    protected fun search(block: SearchRobot.() -> Unit) = SearchRobot(composeRule).block()

    protected fun settings(block: SettingsRobot.() -> Unit) = SettingsRobot(composeRule).block()

    protected fun wordGroups(block: WordGroupsRobot.() -> Unit) = WordGroupsRobot(composeRule).block()

    protected fun wordImporter(block: WordImporterRobot.() -> Unit) = WordImporterRobot(composeRule).block()

    protected fun quizStart(block: QuizStartRobot.() -> Unit) = QuizStartRobot(composeRule).block()

    protected fun quiz(block: QuizRobot.() -> Unit) = QuizRobot(composeRule).block()

    protected fun freePractice(block: FreePracticeRobot.() -> Unit) = FreePracticeRobot(composeRule).block()

    private companion object {
        const val SAVE_TIMEOUT_MS = 5_000L
    }
}
