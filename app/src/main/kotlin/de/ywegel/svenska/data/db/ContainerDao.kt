package de.ywegel.svenska.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import de.ywegel.svenska.data.model.VocabularyContainer
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ContainerDao {
    @Upsert
    abstract suspend fun upsertContainer(container: VocabularyContainer): Long

    @Query("SELECT * FROM vocabularycontainer WHERE id = :containerId")
    abstract suspend fun getContainerById(containerId: Int): VocabularyContainer?

    @Query("SELECT * FROM vocabularycontainer")
    abstract fun getAllContainers(): Flow<List<VocabularyContainer>>

    @Query("DELETE FROM vocabulary WHERE containerId = :containerId")
    protected abstract suspend fun deleteVocabularyByContainerId(containerId: Int)

    @Delete
    protected abstract suspend fun deleteContainer(container: VocabularyContainer)

    @Transaction
    open suspend fun deleteContainerWithVocabulary(container: VocabularyContainer) {
        deleteVocabularyByContainerId(container.id)
        deleteContainer(container)
    }
}
