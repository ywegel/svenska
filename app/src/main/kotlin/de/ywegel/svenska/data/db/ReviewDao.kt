package de.ywegel.svenska.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.ywegel.svenska.data.db.quiz.FormsFacetCard
import de.ywegel.svenska.data.db.quiz.QuizPoolEntry
import de.ywegel.svenska.data.db.quiz.ReviewLog
import de.ywegel.svenska.data.db.quiz.TranslationFacetCard
import de.ywegel.svenska.data.model.quiz.QuizPoolStatus
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import kotlinx.coroutines.flow.Flow

@Suppress("detekt:TooManyFunctions")
@Dao
interface ReviewDao {
    @Query("SELECT * FROM TranslationFacetCard WHERE vocabularyId = :vocabularyId AND direction = :direction")
    suspend fun getTranslationCard(vocabularyId: Int, direction: QuizTranslationDirection): TranslationFacetCard?

    @Query("SELECT * FROM FormsFacetCard WHERE formsKey = :formsKey")
    suspend fun getFormsCard(formsKey: String): FormsFacetCard?

    /**
     * The translation cards of all [QuizPoolStatus.ACTIVE] words.
     */
    @Query(
        """
        SELECT TranslationFacetCard.* FROM TranslationFacetCard
        JOIN QuizPoolEntry ON QuizPoolEntry.vocabularyId = TranslationFacetCard.vocabularyId
        WHERE QuizPoolEntry.introducedAt IS NOT NULL AND NOT QuizPoolEntry.isPaused
        """,
    )
    suspend fun getActiveTranslationCards(): List<TranslationFacetCard>

    // All of them, as the forms key of the rows is not stored, so the active ones can't be joined in SQL
    // TODO(formsKey column): Remove, replaced by joins in getActiveCards and getFormsCandidates
    @Query("SELECT * FROM FormsFacetCard")
    suspend fun getAllFormsCards(): List<FormsFacetCard>

    /**
     * The translation logs of a row that still count for its cards, oldest first. A reset of the row
     * ([QuizPoolEntry.resetAt]) drops the logs before it. Forms logs are not included, as they belong to the shared
     * forms card and are found by its [ReviewLog.formsKey].
     */
    @Query(
        """
        SELECT ReviewLog.* FROM ReviewLog
        LEFT JOIN QuizPoolEntry ON QuizPoolEntry.vocabularyId = ReviewLog.vocabularyId
        WHERE ReviewLog.vocabularyId = :vocabularyId
            AND ReviewLog.facet != 'FORMS'
            AND (QuizPoolEntry.resetAt IS NULL OR ReviewLog.reviewAt >= QuizPoolEntry.resetAt)
        ORDER BY ReviewLog.reviewAt, ReviewLog.id
        """,
    )
    suspend fun getLogs(vocabularyId: Int): List<ReviewLog>

    // Returns the number of updated rows, 0 if the card no longer exists
    @Update
    suspend fun updateTranslationCard(card: TranslationFacetCard): Int

    @Update
    suspend fun updateFormsCard(card: FormsFacetCard): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTranslationCardIfAbsent(card: TranslationFacetCard)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFormsCardIfAbsent(card: FormsFacetCard)

    @Insert
    suspend fun insertLog(log: ReviewLog)

    @Query("SELECT vocabularyId FROM TranslationFacetCard WHERE direction = :direction")
    fun observeVocabularyIdsWithCard(direction: QuizTranslationDirection): Flow<List<Int>>

    // TODO(formsKey column): Remove, withPoolStates then checks for the forms card with EXISTS on Vocabulary.formsKey
    @Query("SELECT formsKey FROM FormsFacetCard")
    fun observeFormsKeys(): Flow<List<String>>
}
