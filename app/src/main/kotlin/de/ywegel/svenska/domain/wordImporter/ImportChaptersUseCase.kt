package de.ywegel.svenska.domain.wordImporter

import de.ywegel.svenska.data.ContainerRepository
import de.ywegel.svenska.data.model.ImporterChapter
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.VocabularyContainer
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.sample
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

class ImportChaptersUseCase @Inject constructor(
    private val containerRepository: ContainerRepository,
    private val wordParser: WordParser,
) {
    // TODO: containerId is ignored rn, because the importer only supports importing chapters
    @OptIn(FlowPreview::class)
    operator fun invoke(entries: List<ImporterChapter>, containerId: Int? = null): Flow<Int> = flow {
        var importedWords = 0

        entries.forEach { chapter ->
            saveChapter(chapter)
                .sample(100.milliseconds)
                .collect { savedWords -> emit(importedWords + savedWords) }

            importedWords += chapter.words.size
            emit(importedWords)
        }
    }

    private fun saveChapter(chapter: ImporterChapter): Flow<Int> = channelFlow {
        containerRepository.saveContainerWithWords(
            container = VocabularyContainer(name = chapter.chapter),
            createWords = { containerId -> chapter.words.map { parseWord(it, containerId) } },
            onWordSaved = { savedWords -> trySend(savedWords) },
        )
    }.conflate()

    private fun parseWord(wordPair: List<String>, containerId: Int): Vocabulary = wordParser.parseWord(
        word = wordPair.getOrNull(0),
        translation = wordPair.getOrNull(1),
        containerId = containerId,
    )
}
