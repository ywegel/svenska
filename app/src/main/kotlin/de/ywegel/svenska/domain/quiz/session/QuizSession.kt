package de.ywegel.svenska.domain.quiz.session

// A few cards in between, so an answer is not just copied from memory or from the intro
private const val REPEAT_GAP = 4

private const val ITEMS_PER_ROUND = 25

/**
 * The queue of one quiz session, held by the ViewModel while the session runs. It ends when all items are answered,
 * wrong ones included.
 */
class QuizSession(items: List<QuizItem>) {
    private val queue = ArrayDeque(items)
    private var answeredInRound = 0

    /** The item to ask now, `null` once the session is done. */
    val current: QuizItem? get() = queue.firstOrNull()

    /** The open items, the [current] one and repeats included. */
    val remainingCount: Int get() = queue.size

    /**
     * Whether to ask "Continue or finish?" before the [current] item, until [continueRound] is called. Open items stay
     * due, nothing is lost.
     */
    val isEndOfRound: Boolean get() = answeredInRound >= ITEMS_PER_ROUND && current != null

    fun continueRound() {
        answeredInRound = 0
    }

    /**
     * Moves on from the [current] item. After a [QuizItem.Intro], its card comes a few items later.
     *
     * @param repeat The part to ask again a few items later, e.g. [QuizItem.Forms] if only the forms were wrong.
     * `null` if everything was right or for an intro. Must be of the same word.
     */
    fun answer(repeat: QuizItem? = null) {
        // Ignored once done, e.g. after a double tap on the last item
        val answered = queue.removeFirstOrNull() ?: return
        require(repeat == null || repeat.vocabulary.id == answered.vocabulary.id) { "Repeat of another word" }
        require(repeat == null || answered !is QuizItem.Intro) { "Repeat of an intro" }
        answeredInRound++
        val comesLater = if (answered is QuizItem.Intro) answered.card else repeat
        comesLater?.let { queue.add(minOf(REPEAT_GAP, queue.size), it) }
    }

    /**
     * Drops all open items of a word, the [current] one included, without an answer, e.g. when the word is opened in
     * the editor. The session holds a snapshot of its words, so it would ask the edited one with the old content. Its
     * cards stay due and come again in a later session.
     *
     * To keep the rating of a [current] item that is already answered, call [answer] first.
     */
    fun skipWord(vocabularyId: Int) {
        queue.removeAll { it.vocabulary.id == vocabularyId }
    }
}
