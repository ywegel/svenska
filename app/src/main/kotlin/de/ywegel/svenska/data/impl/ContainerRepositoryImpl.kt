package de.ywegel.svenska.data.impl

import androidx.room.withTransaction
import de.ywegel.svenska.data.ContainerRepository
import de.ywegel.svenska.data.db.ContainerDao
import de.ywegel.svenska.data.db.VocabularyDao
import de.ywegel.svenska.data.db.VocabularyDatabase
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.VocabularyContainer
import de.ywegel.svenska.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ContainerRepositoryImpl @Inject constructor(
    private val database: VocabularyDatabase,
    private val containerDao: ContainerDao,
    private val vocabularyDao: VocabularyDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ContainerRepository {
    override suspend fun getContainerById(id: Int): VocabularyContainer? = withContext(ioDispatcher) {
        return@withContext containerDao.getContainerById(id)
    }

    override suspend fun upsertContainer(container: VocabularyContainer): Long = withContext(ioDispatcher) {
        return@withContext containerDao.upsertContainer(container)
    }

    override suspend fun saveContainerWithWords(
        container: VocabularyContainer,
        createWords: (containerId: Int) -> List<Vocabulary>,
        onWordSaved: (savedWords: Int) -> Unit,
    ) = withContext(ioDispatcher) {
        database.withTransaction {
            val containerId = containerDao.upsertContainer(container).toInt()
            createWords(containerId).forEachIndexed { index, word ->
                vocabularyDao.upsertVocabulary(word)
                onWordSaved(index + 1)
            }
        }
    }

    override suspend fun deleteContainerWithAllVocabulary(container: VocabularyContainer) = withContext(ioDispatcher) {
        containerDao.deleteContainerWithVocabulary(container)
    }

    override fun getAllContainers(): Flow<List<VocabularyContainer>> {
        return containerDao.getAllContainers()
    }
}
