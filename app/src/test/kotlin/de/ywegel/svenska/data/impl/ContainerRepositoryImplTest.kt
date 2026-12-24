package de.ywegel.svenska.data.impl

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import de.ywegel.svenska.RobolectricTest
import de.ywegel.svenska.data.db.VocabularyDatabase
import de.ywegel.svenska.data.model.VocabularyContainer
import de.ywegel.svenska.data.model.vocabulary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import strikt.api.expectCatching
import strikt.api.expectThat
import strikt.assertions.containsExactly
import strikt.assertions.isEmpty
import strikt.assertions.isFailure

class ContainerRepositoryImplTest : RobolectricTest() {
    private lateinit var db: VocabularyDatabase
    private lateinit var repository: ContainerRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), VocabularyDatabase::class.java)
            .build()
        repository = ContainerRepositoryImpl(db, db.container(), db.vocabulary(), Dispatchers.IO)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `Saving a container with words stores the words in it and reports each one`() = runTest {
        // Given
        val reportedProgress = mutableListOf<Int>()

        // When
        repository.saveContainerWithWords(
            container = VocabularyContainer(name = "Kapitel 1"),
            createWords = { containerId -> twoWordsIn(containerId) },
            onWordSaved = { reportedProgress += it },
        )

        // Then
        val container = db.container().getAllContainers().first().single()
        val savedWords = db.vocabulary().getAllVocabulariesSnapshot(container.id)
        expectThat(savedWords.map { it.word }).containsExactly("hund", "katt")
        expectThat(reportedProgress).containsExactly(1, 2)
    }

    @Test
    fun `A failure after the first saved word leaves neither the container nor the word behind`() = runTest {
        // When
        expectCatching {
            repository.saveContainerWithWords(
                container = VocabularyContainer(name = "Kapitel 1"),
                createWords = { containerId -> twoWordsIn(containerId) },
                onWordSaved = { error("Failed after the first word") },
            )
        }.isFailure()

        // Then
        expectThat(db.container().getAllContainers().first()).isEmpty()
        expectThat(db.vocabulary().getAllVocabulariesSnapshot()).isEmpty()
    }

    private fun twoWordsIn(containerId: Int) = listOf(
        vocabulary(id = 0, word = "hund", containerId = containerId),
        vocabulary(id = 0, word = "katt", containerId = containerId),
    )
}
