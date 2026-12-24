package de.ywegel.svenska.data

import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.VocabularyContainer
import kotlinx.coroutines.flow.Flow

interface ContainerRepository {
    fun getAllContainers(): Flow<List<VocabularyContainer>>

    suspend fun getContainerById(id: Int): VocabularyContainer?

    suspend fun upsertContainer(container: VocabularyContainer): Long

    /**
     * Saves the container and all its words, or nothing if anything fails.
     *
     * @param createWords Receives the id of the saved container.
     * @param onWordSaved Receives the number of words saved so far. They can still be rolled back.
     */
    suspend fun saveContainerWithWords(
        container: VocabularyContainer,
        createWords: (containerId: Int) -> List<Vocabulary>,
        onWordSaved: (savedWords: Int) -> Unit,
    )

    suspend fun deleteContainerWithAllVocabulary(container: VocabularyContainer)
}
