@file:OptIn(ExperimentalMaterial3Api::class)

package de.ywegel.svenska.ui.search

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.ArrowOutward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.generated.destinations.EditVocabularyScreenDestination
import com.ramcosta.composedestinations.generated.destinations.WordGroupsScreenDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import de.ywegel.svenska.R
import de.ywegel.svenska.data.model.GeneratorConstants
import de.ywegel.svenska.data.model.OnlineSearchType
import de.ywegel.svenska.data.model.Vocabulary
import de.ywegel.svenska.data.model.quiz.VocabularyWithPoolState
import de.ywegel.svenska.data.model.vocabulariesWithPoolState
import de.ywegel.svenska.navigation.SvenskaGraph
import de.ywegel.svenska.navigation.transitions.LateralTransition
import de.ywegel.svenska.ui.common.IconButton
import de.ywegel.svenska.ui.common.NavigationIconButton
import de.ywegel.svenska.ui.common.rememberColumnScaffoldInsets
import de.ywegel.svenska.ui.common.vocabulary.VocabularyList
import de.ywegel.svenska.ui.common.vocabulary.VocabularyListCallbacks
import de.ywegel.svenska.ui.common.vocabulary.VocabularyListCallbacksFake
import de.ywegel.svenska.ui.theme.Spacings
import de.ywegel.svenska.ui.theme.SvenskaIcons
import de.ywegel.svenska.ui.theme.SvenskaTheme
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val TAG = "SearchScreen"

@Destination<SvenskaGraph>(navArgs = SearchScreenNavArgs::class, style = LateralTransition::class)
@Composable
fun SearchScreen(navigator: DestinationsNavigator) {
    val viewModel = hiltViewModel<SearchViewModel>()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val containerId by viewModel.containerId.collectAsStateWithLifecycle()
    val containerName by viewModel.containerName.collectAsStateWithLifecycle()
    val vocabularyWithPoolStates by viewModel.vocabularyWithPoolStatesFlow.collectAsStateWithLifecycle()

    SearchScreen(
        uiState = uiState,
        vocabularyWithPoolStates = vocabularyWithPoolStates,
        currentSearchQuery = searchQuery,
        containerId = containerId,
        containerName = containerName,
        onRemoveContainerFilter = viewModel::removeContainerFilter,
        onSearchChanged = viewModel::updateSearchQuery,
        onSearch = viewModel::onSearch,
        navigateUp = navigator::navigateUp,
        navigateToEdit = { item ->
            navigator.navigate(
                EditVocabularyScreenDestination(
                    containerId = item.containerId,
                    initialVocabulary = item,
                ),
            )
        },
        navigateToWordGroupScreen = { navigator.navigate(WordGroupsScreenDestination) },
        vocabularyListCallbacks = viewModel,
    )
}

/**
 * @param containerId the container the search is limited to, or null to search in all containers
 * @param onSearchChanged is called everytime the search input changes
 * @param onSearch is only called if the user actively clicks the keyboard search button
 */
@Composable
private fun SearchScreen(
    uiState: SearchUiState,
    vocabularyWithPoolStates: List<VocabularyWithPoolState>,
    currentSearchQuery: String,
    containerId: Int?,
    containerName: String?,
    onRemoveContainerFilter: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSearch: (String) -> Unit,
    navigateUp: () -> Unit,
    vocabularyListCallbacks: VocabularyListCallbacks,
    navigateToEdit: (vocabulary: Vocabulary) -> Unit,
    navigateToWordGroupScreen: () -> Unit,
) {
    val snackBarHostState = remember { SnackbarHostState() }
    val uriHandle = LocalUriHandler.current
    val coroutineScope = rememberCoroutineScope()
    val resources = LocalResources.current

    Scaffold(
        topBar = {
            SearchToolbar(
                currentSearchQuery = currentSearchQuery,
                containerName = containerName,
                onRemoveContainerFilter = onRemoveContainerFilter,
                onSearchChanged = onSearchChanged,
                onSearch = onSearch,
                navigateUp = navigateUp,
            )
        },
        snackbarHost = { SnackbarHost(snackBarHostState) },
    ) { contentPadding ->
        ItemList(
            outerPadding = contentPadding,
            vocabularyWithPoolStates = vocabularyWithPoolStates,
            uiState = uiState,
            searchQuery = currentSearchQuery,
            containerId = containerId,
            navigateToEdit = navigateToEdit,
            navigateToWordGroupScreen = navigateToWordGroupScreen,
            onRecentSearchedClicked = onSearch,
            onOnlineRedirectClicked = { baseUrl, query ->
                try {
                    uriHandle.openUri(baseUrl + query)
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "SearchScreen: onOnlineRedirectClicked (${e.javaClass.simpleName})", e)
                    coroutineScope.launch {
                        snackBarHostState.showSnackbar(resources.getString(R.string.search_uri_parsing_error))
                    }
                }
            },
            vocabularyListCallbacks = vocabularyListCallbacks,
        )
    }
}

@Composable
private fun ItemList(
    outerPadding: PaddingValues,
    vocabularyWithPoolStates: List<VocabularyWithPoolState>,
    uiState: SearchUiState,
    searchQuery: String,
    containerId: Int?,
    vocabularyListCallbacks: VocabularyListCallbacks,
    navigateToEdit: (vocabulary: Vocabulary) -> Unit,
    navigateToWordGroupScreen: () -> Unit,
    onRecentSearchedClicked: (String) -> Unit = {},
    onOnlineRedirectClicked: (baseUrl: String, query: String) -> Unit,
) {
    if (searchQuery.isBlank()) {
        EmptySearchScreen(
            outerPadding = outerPadding,
            uiState = uiState,
            onRecentSearchedClicked = onRecentSearchedClicked,
        )
    } else {
        val outerPadding = rememberColumnScaffoldInsets(outerPadding, Spacings.xs)
        val listState = rememberLazyListState()
        val firstVocabularyId = vocabularyWithPoolStates.firstOrNull()?.vocabulary?.id

        ScrollToTopOnChange(listState, key = containerId to firstVocabularyId)

        VocabularyList(
            vocabularies = vocabularyWithPoolStates,
            showContainerInformation = true,
            vocabularyDetailState = uiState.detailViewState,
            listState = listState,
            headerItems = {
                if (uiState.showOnlineRedirectFirst && uiState.onlineSearchType != null) {
                    item {
                        OnlineRedirectItem(uiState.onlineSearchType) {
                            onOnlineRedirectClicked(uiState.onlineSearchType.toUrl(), searchQuery)
                        }
                    }
                }
            },
            footerItems = {
                if (!uiState.showOnlineRedirectFirst && uiState.onlineSearchType != null) {
                    item {
                        OnlineRedirectItem(uiState.onlineSearchType) {
                            onOnlineRedirectClicked(uiState.onlineSearchType.toUrl(), searchQuery)
                        }
                    }
                }
            },
            scrollBehavior = null,
            contentPadding = outerPadding,
            vocabularyListCallbacks = vocabularyListCallbacks,
            navigateToEdit = navigateToEdit,
            navigateToWordGroupScreen = navigateToWordGroupScreen,
        )
    }
}

/** Scrolls to the top when [key] changes, but keeps the position when the list is shown again. */
@Composable
private fun ScrollToTopOnChange(listState: LazyListState, key: Any?) {
    val currentKey by rememberUpdatedState(key)

    LaunchedEffect(listState) {
        snapshotFlow { currentKey }
            .drop(1)
            .collect { listState.scrollToItem(0) }
    }
}

@Composable
private fun EmptySearchScreen(
    outerPadding: PaddingValues,
    uiState: SearchUiState,
    onRecentSearchedClicked: (String) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(outerPadding),
    ) {
        if (uiState.lastSearchedItems.isEmpty()) {
            Text(
                text = stringResource(R.string.search_no_searches),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(horizontal = Spacings.m, vertical = Spacings.l)
                    .fillMaxWidth(),
            )
        } else {
            LastSearchedHeader()
            uiState.lastSearchedItems.forEach { lastSearch ->
                LastSearchedItem(lastSearch, onRecentSearchedClicked)
            }
        }
    }
}

@Composable
fun LastSearchedHeader() {
    Text(
        text = stringResource(R.string.search_recent_searches),
        style = SvenskaTheme.typography.titleSmall,
        color = SvenskaTheme.colors.onSurfaceVariant,
        modifier = Modifier
            .padding(start = Spacings.m, end = Spacings.m, top = Spacings.m, bottom = Spacings.xs)
            .semantics { heading() },
    )
}

@Composable
private fun LastSearchedItem(query: String, onItemClick: (String) -> Unit) {
    ListItem(
        modifier = Modifier.clickable { onItemClick(query) },
        leadingContent = { Icon(SvenskaIcons.History, null) },
    ) {
        Text(query)
    }
}

@Composable
private fun OnlineRedirectItem(onlineSearchType: OnlineSearchType, onClick: () -> Unit) {
    ListItem(
        modifier = Modifier
            .padding(bottom = Spacings.m)
            .clip(SvenskaTheme.shapes.small)
            .clickable(onClick = onClick),
        leadingContent = { Icon(SvenskaIcons.Language, null) },
        trailingContent = { Icon(SvenskaIcons.ArrowOutward, null) },
    ) {
        Text(onlineSearchType.searchLabel())
    }
}

/** A custom url has no name */
@ReadOnlyComposable
@Composable
private fun OnlineSearchType.searchLabel(): String = when (this) {
    is OnlineSearchType.Custom -> stringResource(R.string.search_online)
    else -> stringResource(R.string.search_online_provider, userFacingTitle())
}

@Composable
private fun SearchToolbar(
    currentSearchQuery: String,
    containerName: String?,
    onRemoveContainerFilter: () -> Unit,
    onSearchChanged: (String) -> Unit,
    onSearch: (String) -> Unit,
    navigateUp: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    // TODO: retest this and decide if it should be kept
    BackHandler(currentSearchQuery.isNotBlank()) {
        onSearchChanged("")
        focusManager.clearFocus(true)
    }

    Column(Modifier.background(SvenskaTheme.colors.surfaceContainer)) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = SvenskaTheme.colors.surfaceContainer),
            title = {
                SearchTextField(
                    currentSearchQuery = currentSearchQuery,
                    focusManager = focusManager,
                    onSearchChanged = onSearchChanged,
                    onSearch = onSearch,
                )
            },
            navigationIcon = {
                NavigationIconButton(
                    onNavigateUp = {
                        // Clear user input and navigate up on second click
                        if (currentSearchQuery.isNotBlank()) {
                            onSearchChanged("")
                            focusManager.clearFocus(true)
                        } else {
                            navigateUp()
                        }
                    },
                    navigationIcon = Icons.AutoMirrored.Default.ArrowBack,
                )
            },
            actions = {
                if (currentSearchQuery.isNotBlank()) {
                    IconButton(SvenskaIcons.Close, null) { onSearchChanged("") }
                }
            },
        )
        containerName?.let {
            ContainerFilterChip(
                containerName = it,
                onRemove = onRemoveContainerFilter,
                modifier = Modifier
                    .windowInsetsPadding(TopAppBarDefaults.windowInsets.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = Spacings.s),
            )
        }
    }
}

@Composable
private fun ContainerFilterChip(containerName: String, onRemove: () -> Unit, modifier: Modifier = Modifier) {
    InputChip(
        selected = true,
        onClick = onRemove,
        label = { Text(containerName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        leadingIcon = {
            Icon(SvenskaIcons.Folder, null, Modifier.size(InputChipDefaults.IconSize))
        },
        trailingIcon = {
            Icon(
                imageVector = SvenskaIcons.Close,
                contentDescription = stringResource(R.string.accessibility_search_remove_container_filter),
                modifier = Modifier.size(InputChipDefaults.IconSize),
            )
        },
    )
}

@Composable
private fun SearchTextField(
    currentSearchQuery: String,
    focusManager: FocusManager,
    onSearchChanged: (String) -> Unit,
    onSearch: (String) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    BasicTextField(
        value = currentSearchQuery,
        onValueChange = onSearchChanged,
        modifier = Modifier
            .focusRequester(focusRequester)
            .fillMaxWidth()
            .padding(horizontal = Spacings.s),
        textStyle = searchBarTextStyle(SvenskaTheme.colors.onSurface),
        decorationBox = { innerTextField ->
            if (currentSearchQuery.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_search_label),
                    style = searchBarTextStyle(SvenskaTheme.colors.onSurfaceVariant),
                )
            }
            innerTextField()
        },
        cursorBrush = SolidColor(SvenskaTheme.colors.primary),
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                onSearch(currentSearchQuery)
            },
        ),
    )
}

@ReadOnlyComposable
@Composable
private fun searchBarTextStyle(color: Color): TextStyle {
    return SvenskaTheme.typography.titleLarge.copy(
        fontSize = 20.sp,
        color = color,
    )
}

data class SearchScreenNavArgs(
    val containerId: Int? = null,
)

@PreviewLightDark
@Composable
private fun ToolbarPreviewEmpty() {
    SvenskaTheme {
        SearchToolbar("", null, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun ToolbarPreviewFilled() {
    SvenskaTheme {
        SearchToolbar("asdf", null, {}, {}, {}, {})
    }
}

@PreviewLightDark
@Composable
private fun ToolbarPreviewContainerFilter() {
    SvenskaTheme {
        SearchToolbar("asdf", "Chapter 1", {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun ToolbarPreviewLongContainerName() {
    SvenskaTheme {
        SearchToolbar("asdf", GeneratorConstants.LONG_STRING, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun SearchScreenPreviewNoSearches() {
    SearchScreenPreview()
}

@Preview
@Composable
private fun SearchScreenPreviewEmpty() {
    SearchScreenPreview(lastSearchedItems = listOf("abc", "def", "ghi"))
}

@Preview
@Composable
private fun SearchScreenPreviewEmptyWithContainerFilter() {
    SearchScreenPreview(lastSearchedItems = listOf("abc", "def", "ghi"), containerName = "Chapter 1")
}

@VisibleForTesting
@PreviewLightDark
@Composable
private fun SearchScreenPreviewFilled() {
    SearchScreenPreview(searchQuery = "abc")
}

@VisibleForTesting
@PreviewLightDark
@Composable
private fun SearchScreenPreviewFilledAndItemsAvailable() {
    SearchScreenPreview(searchQuery = "abc", vocabularyWithPoolStates = vocabulariesWithPoolState())
}

@VisibleForTesting
@PreviewLightDark
@Composable
private fun SearchScreenPreviewItemsAvailableWithContainerFilter() {
    SearchScreenPreview(
        searchQuery = "abc",
        vocabularyWithPoolStates = vocabulariesWithPoolState(),
        containerName = "Chapter 1",
    )
}

/** Preview Helper */
@VisibleForTesting
@Composable
private fun SearchScreenPreview(
    searchQuery: String = "",
    vocabularyWithPoolStates: List<VocabularyWithPoolState> = emptyList(),
    lastSearchedItems: List<String> = emptyList(),
    containerName: String? = null,
) {
    SvenskaTheme {
        SearchScreen(
            uiState = SearchUiState(lastSearchedItems = lastSearchedItems, onlineSearchType = OnlineSearchType.DictCC),
            vocabularyWithPoolStates = vocabularyWithPoolStates,
            currentSearchQuery = searchQuery,
            containerId = containerName?.let { 1 },
            containerName = containerName,
            onRemoveContainerFilter = {},
            onSearchChanged = {},
            onSearch = {},
            navigateUp = {},
            navigateToEdit = {},
            navigateToWordGroupScreen = {},
            vocabularyListCallbacks = VocabularyListCallbacksFake,
        )
    }
}

@Preview
@Composable
private fun OnlineRedirectItemCustomUrlPreview() {
    SvenskaTheme {
        OnlineRedirectItem(OnlineSearchType.Custom("https://example.com/?q=")) {}
    }
}
