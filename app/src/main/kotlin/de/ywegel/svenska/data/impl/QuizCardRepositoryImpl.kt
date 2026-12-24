package de.ywegel.svenska.data.impl

import androidx.room.withTransaction
import de.ywegel.svenska.data.QuizCardRepository
import de.ywegel.svenska.data.db.QuizPoolDao
import de.ywegel.svenska.data.db.ReviewDao
import de.ywegel.svenska.data.db.VocabularyDatabase
import de.ywegel.svenska.data.db.quiz.FacetCard
import de.ywegel.svenska.data.db.quiz.FormsFacetCard
import de.ywegel.svenska.data.db.quiz.FsrsColumns
import de.ywegel.svenska.data.db.quiz.TranslationFacetCard
import de.ywegel.svenska.data.impl.quiz.toFacetCard
import de.ywegel.svenska.data.impl.quiz.toQuizCard
import de.ywegel.svenska.data.impl.quiz.toReviewLog
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.QuizCard
import de.ywegel.svenska.data.model.quiz.QuizFacet
import de.ywegel.svenska.data.model.quiz.QuizTranslationDirection
import de.ywegel.svenska.data.model.quiz.SvDeOutcome
import de.ywegel.svenska.data.model.quiz.formsKey
import de.ywegel.svenska.data.model.quiz.toTranslationDirection
import one.felsen.fsrskt.fsrs6.FsrsReviewLog
import javax.inject.Inject

class QuizCardRepositoryImpl @Inject constructor(
    private val database: VocabularyDatabase,
    private val reviewDao: ReviewDao,
    private val poolDao: QuizPoolDao,
) : QuizCardRepository {

    // TODO(formsKey column): Join the forms cards to their active row with the smallest id in SQL, instead of loading all of them
    override suspend fun getActiveCards(): List<QuizCard> {
        val activeRows = poolDao.getActiveVocabularies()
        val rowsById = activeRows.associateBy { it.id }
        val translationCards = reviewDao.getActiveTranslationCards()
            .mapNotNull { card -> rowsById[card.vocabularyId]?.let(card::toQuizCard) }

        val formsRowByKey = activeRows
            .filter { it.formsKey != null }
            .groupBy { checkNotNull(it.formsKey) }
            .mapValues { (_, rows) -> rows.minBy { it.id } }
        val formsCards = reviewDao.getAllFormsCards()
            .mapNotNull { card -> formsRowByKey[card.formsKey]?.let(card::toQuizCard) }

        return translationCards + formsCards
    }

    override suspend fun getCard(vocabulary: Vocabulary, facet: QuizFacet): QuizCard? =
        when (val direction = facet.toTranslationDirection()) {
            null -> vocabulary.formsKey?.let { reviewDao.getFormsCard(it) }?.toQuizCard(vocabulary)
            else -> reviewDao.getTranslationCard(vocabulary.id, direction)?.toQuizCard(vocabulary)
        }

    override suspend fun saveReview(card: QuizCard, log: FsrsReviewLog, rawAnswer: String, svDe: SvDeOutcome?) {
        database.withTransaction {
            if (!updateExistingCard(card.toFacetCard())) return@withTransaction
            reviewDao.insertLog(log.toReviewLog(card, rawAnswer))
            svDe?.let { saveSvDeOutcome(card.vocabulary.id, it) }
        }
    }

    private suspend fun updateExistingCard(card: FacetCard): Boolean {
        val updatedRows = when (card) {
            is FormsFacetCard -> reviewDao.updateFormsCard(card)
            is TranslationFacetCard -> reviewDao.updateTranslationCard(card)
        }
        return updatedRows > 0
    }

    private suspend fun saveSvDeOutcome(vocabularyId: Int, outcome: SvDeOutcome) = when (outcome) {
        SvDeOutcome.Failed -> poolDao.updateSvDeStreak(vocabularyId, passed = false)

        is SvDeOutcome.Passed -> {
            poolDao.updateSvDeStreak(vocabularyId, passed = true)
            reviewDao.insertTranslationCardIfAbsent(
                TranslationFacetCard(
                    vocabularyId = vocabularyId,
                    direction = QuizTranslationDirection.DE_SV,
                    fsrs = FsrsColumns.newCard(due = outcome.deSvDue.toEpochMilliseconds()),
                ),
            )
        }
    }
}
