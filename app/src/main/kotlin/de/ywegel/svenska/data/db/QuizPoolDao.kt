package de.ywegel.svenska.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import de.ywegel.svenska.data.db.quiz.QuizPoolEntry
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.PoolCounts
import de.ywegel.svenska.data.model.quiz.QuizPoolStatus
import kotlinx.coroutines.flow.Flow

@Suppress("detekt:TooManyFunctions", "detekt:MaxLineLength")
@Dao
interface QuizPoolDao {
    @Insert
    suspend fun insert(entry: QuizPoolEntry)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoringExisting(entries: List<QuizPoolEntry>)

    @Update
    suspend fun update(entry: QuizPoolEntry)

    @Delete
    suspend fun delete(entry: QuizPoolEntry)

    @Query("SELECT * FROM QuizPoolEntry WHERE vocabularyId = :vocabularyId")
    suspend fun get(vocabularyId: Int): QuizPoolEntry?

    @Query("SELECT * FROM QuizPoolEntry")
    fun observeAll(): Flow<List<QuizPoolEntry>>

    /**
     * The rows of all [QuizPoolStatus.ACTIVE] words.
     */
    @Query(
        """
        SELECT Vocabulary.* FROM Vocabulary
        JOIN QuizPoolEntry ON QuizPoolEntry.vocabularyId = Vocabulary.id
        WHERE QuizPoolEntry.introducedAt IS NOT NULL AND NOT QuizPoolEntry.isPaused
        """,
    )
    suspend fun getActiveVocabularies(): List<Vocabulary>

    /**
     * The new cards since [since], in epoch milliseconds: introduced words and introduced forms cards together, as they
     * share the daily limit.
     */
    @Query(
        """
        SELECT (SELECT COUNT(*) FROM QuizPoolEntry WHERE introducedAt >= :since)
             + (SELECT COUNT(*) FROM QuizPoolEntry WHERE formsIntroducedAt >= :since)
        """,
    )
    suspend fun countIntroducedSince(since: Long): Int

    @Query(
        """
        SELECT COUNT(CASE WHEN QuizPoolEntry.introducedAt IS NULL THEN 1 END) AS queued,
            COUNT(CASE WHEN QuizPoolEntry.introducedAt IS NOT NULL AND NOT QuizPoolEntry.isPaused THEN 1 END) AS active,
            COUNT(CASE WHEN Vocabulary.formsNeedReview THEN 1 END) AS formsNeedReview
        FROM QuizPoolEntry
        JOIN Vocabulary ON Vocabulary.id = QuizPoolEntry.vocabularyId
        """,
    )
    suspend fun count(): PoolCounts

    /**
     * The next [limit] [QuizPoolStatus.QUEUED] words, first in, first out.
     */
    @Query(
        """
        SELECT Vocabulary.* FROM Vocabulary
        JOIN QuizPoolEntry ON QuizPoolEntry.vocabularyId = Vocabulary.id
        WHERE QuizPoolEntry.introducedAt IS NULL
        ORDER BY QuizPoolEntry.queuedAt, QuizPoolEntry.vocabularyId
        LIMIT :limit
        """,
    )
    suspend fun getQueued(limit: Int): List<Vocabulary>

    /**
     * Active rows that may introduce their forms card, longest introduced first. Rows whose forms card already exists
     * are not filtered out here, as the forms key is not stored. Not even by [QuizPoolEntry.formsIntroducedAt]: After
     * an edit of the forms, the row points to a new forms key, which needs its own card.
     */
    // TODO(formsKey column): Filter rows whose forms card exists with NOT EXISTS on FormsFacetCard
    @Query(
        """
        SELECT Vocabulary.* FROM Vocabulary
        JOIN QuizPoolEntry ON QuizPoolEntry.vocabularyId = Vocabulary.id
        WHERE QuizPoolEntry.introducedAt IS NOT NULL AND NOT QuizPoolEntry.isPaused
            AND QuizPoolEntry.svDeStreak >= :minSvDeStreak
            AND NOT Vocabulary.formsNeedReview
        ORDER BY QuizPoolEntry.introducedAt, QuizPoolEntry.vocabularyId
        """,
    )
    suspend fun getFormsCandidates(minSvDeStreak: Int): List<Vocabulary>

    @Query(
        "UPDATE QuizPoolEntry SET introducedAt = :now WHERE vocabularyId IN (:vocabularyIds) AND introducedAt IS NULL",
    )
    suspend fun markIntroduced(vocabularyIds: List<Int>, now: Long)

    @Query("UPDATE QuizPoolEntry SET formsIntroducedAt = :now WHERE vocabularyId IN (:vocabularyIds)")
    suspend fun markFormsIntroduced(vocabularyIds: List<Int>, now: Long)

    // Counted in SQL, so that several reviews of a word in one session build on each other
    @Query(
        """
        UPDATE QuizPoolEntry SET svDeStreak = CASE WHEN :passed THEN svDeStreak + 1 ELSE 0 END
        WHERE vocabularyId = :vocabularyId
        """,
    )
    suspend fun updateSvDeStreak(vocabularyId: Int, passed: Boolean)
}
