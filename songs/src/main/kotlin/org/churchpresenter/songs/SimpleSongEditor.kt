package org.churchpresenter.songs

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogModalityType
import androidx.compose.ui.window.DialogWindow
import org.churchpresenter.core.models.songs.LyricSection
import org.churchpresenter.core.models.songs.SongItem
import org.churchpresenter.sharedui.utils.AppWindowRoot
import org.churchpresenter.songchords.SecondVoice
import org.churchpresenter.sharedui.utils.LocalMainWindowState
import org.churchpresenter.sharedui.utils.rememberCenteredDialogState
import org.churchpresenter.sharedui.utils.sectionLabelOf
import org.churchpresenter.strings.generated.resources.Res
import org.churchpresenter.strings.generated.resources.author
import org.churchpresenter.strings.generated.resources.cancel
import org.churchpresenter.strings.generated.resources.ccli_number
import org.churchpresenter.strings.generated.resources.duplicate_song_error
import org.churchpresenter.strings.generated.resources.edit_song
import org.churchpresenter.strings.generated.resources.new_song
import org.churchpresenter.strings.generated.resources.save
import org.churchpresenter.strings.generated.resources.simple_editor_full_editor
import org.churchpresenter.strings.generated.resources.simple_editor_help
import org.churchpresenter.strings.generated.resources.simple_editor_lyrics
import org.churchpresenter.strings.generated.resources.simple_editor_no_slides
import org.churchpresenter.strings.generated.resources.simple_editor_slide_count
import org.churchpresenter.strings.generated.resources.simple_editor_slides
import org.churchpresenter.strings.generated.resources.simple_editor_untitled_section
import org.churchpresenter.strings.generated.resources.song_number
import org.churchpresenter.strings.generated.resources.song_title
import org.churchpresenter.theme.AppShape
import org.churchpresenter.theme.ThemeMode
import org.churchpresenter.theme.components.GhostButton
import org.churchpresenter.theme.components.RaisedButton
import org.jetbrains.compose.resources.stringResource

/**
 * The simplified song editor's window: title, number, song book, author and CCLI number, one plain
 * lyrics box, and the slides it makes. The window stays a single call so the content below can be
 * driven by a test, as [EditSongDialog]'s is.
 *
 * [onUseFullEditor] hands the song as typed so far to the full editor, so switching keeps the edit.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SimpleSongEditorDialog(
    isVisible: Boolean,
    song: SongItem?,
    songbooks: List<String>,
    existingSongs: List<SongItem>,
    isNewSong: Boolean,
    theme: ThemeMode,
    onDismiss: () -> Unit,
    onSave: (SongItem) -> Unit,
    onUseFullEditor: (SongItem) -> Unit,
    /** Why the last Save did not go through, shown beside the buttons; null when it did. */
    saveError: String? = null,
    /** Set while Save waits for a songs folder: the warning asking for one. */
    folderPrompt: SongsFolderPrompt? = null,
    windowContent: @Composable (content: @Composable () -> Unit) -> Unit = { it() },
) {
    if (!isVisible || song == null) return
    DialogWindow(
        onCloseRequest = onDismiss,
        state = rememberCenteredDialogState(LocalMainWindowState.current, 1040.dp, 760.dp),
        title = if (isNewSong) stringResource(Res.string.new_song) else stringResource(Res.string.edit_song),
        resizable = true,
        // Above the main window but not blocking it, as the full editor is.
        modalityType = DialogModalityType.Modeless,
    ) {
        windowContent {
            SimpleSongEditorContent(
                song, songbooks, existingSongs, isNewSong, theme, isVisible, onDismiss, onSave, onUseFullEditor,
                saveError = saveError,
            )
        }
        SongsFolderPromptDialog(folderPrompt)
    }
}

@Suppress("LongParameterList")
@Composable
fun SimpleSongEditorContent(
    song: SongItem,
    songbooks: List<String>,
    existingSongs: List<SongItem>,
    isNewSong: Boolean,
    theme: ThemeMode,
    isVisible: Boolean = true,
    onDismiss: () -> Unit,
    onSave: (SongItem) -> Unit,
    onUseFullEditor: (SongItem) -> Unit,
    saveError: String? = null,
) {
    val state = remember(isVisible, song) { SimpleSongState(song) }
    val duplicates = remember(existingSongs) { SongDuplicateIndex(existingSongs) }
    val isDuplicate = remember(duplicates, state.number, state.title, state.songbook) {
        state.isDuplicateIn(duplicates)
    }
    val slides = remember(state.lyrics, state.title, state.number) {
        lyricSlidesOf(lyricsFromSimpleText(state.lyrics), state.title, state.number)
    }
    AppWindowRoot(theme = theme) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                SimpleSongFields(state, songbooks, isVisible, isDuplicate)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    SimpleLyricsBox(state, isNewSong, Modifier.weight(LYRICS_WEIGHT).fillMaxHeight())
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SimpleSlideList(slides, Modifier.weight(1f).fillMaxHeight())
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                SimpleSongFooter(
                    slideCount = slides.size,
                    saveError = saveError,
                    saveEnabled = !isDuplicate && (!isNewSong || state.title.isNotBlank()),
                    onUseFullEditor = { onUseFullEditor(state.toSongItem()) },
                    onDismiss = onDismiss,
                    onSave = { onSave(state.toSongItem()) },
                )
            }
        }
    }
}

@Composable
private fun SimpleSongFields(
    state: SimpleSongState,
    songbooks: List<String>,
    isVisible: Boolean,
    isDuplicate: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldCard(
                stringResource(Res.string.song_title),
                state.title,
                state::editTitle,
                weight = TITLE_WEIGHT,
                emphasis = true,
            )
            FieldCard(
                stringResource(Res.string.song_number), state.number,
                { v -> if (v.all { it.isDigit() }) state.number = v }, weight = 0.7f,
            )
            SongbookCard(
                songbook = state.songbook,
                songbooks = songbooks,
                isVisible = isVisible,
                originalSongbook = state.originalSongbook,
                onSongbookChange = { state.songbook = it },
                weight = 1f,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FieldCard(stringResource(Res.string.author), state.author, { state.author = it }, weight = 2f)
            FieldCard(stringResource(Res.string.ccli_number), state.ccli, { state.ccli = it }, weight = 1f)
        }
        if (isDuplicate) {
            Text(
                text = stringResource(Res.string.duplicate_song_error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** The one lyrics box, with the two rules it follows written above it. */
@Composable
private fun SimpleLyricsBox(state: SimpleSongState, isNewSong: Boolean, modifier: Modifier) {
    val label = stringResource(Res.string.simple_editor_lyrics)
    Column(modifier = modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CardLabel(label)
        Text(
            stringResource(Res.string.simple_editor_help),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val scroll = rememberScrollState()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, EditSongCardShape)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, EditSongCardShape),
        ) {
            BasicTextField(
                value = state.lyrics,
                onValueChange = { state.editLyrics(it, isNewSong) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(12.dp)
                    .testTag(SIMPLE_LYRICS_TAG)
                    .semantics { contentDescription = label },
            )
            VerticalScrollbar(
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                adapter = rememberScrollbarAdapter(scroll),
            )
        }
    }
}

/** The slides the lyrics make, in order, each under its section's name -- what the Songs tab will list. */
@Composable
private fun SimpleSlideList(slides: List<LyricSection>, modifier: Modifier) {
    Column(modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp)) {
        CardLabel(stringResource(Res.string.simple_editor_slides))
        if (slides.isEmpty()) {
            Text(
                stringResource(Res.string.simple_editor_no_slides),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            return@Column
        }
        val listState = rememberLazyListState()
        val untitled = stringResource(Res.string.simple_editor_untitled_section)
        Box(Modifier.weight(1f).padding(top = 8.dp)) {
            LazyColumn(state = listState, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(slides) { index, slide ->
                    SlideCard(index + 1, slideLabel(slide, untitled), slide.lines)
                }
            }
            VerticalScrollbar(
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                adapter = rememberScrollbarAdapter(listState),
            )
        }
    }
}

private fun slideLabel(slide: LyricSection, untitled: String): String {
    val name = slide.header?.let(::sectionLabelOf) ?: untitled
    return if (slide.slideCount > 1) "$name (${slide.slideIndex + 1}/${slide.slideCount})" else name
}

@Composable
private fun SlideCard(position: Int, label: String, lines: List<String>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, AppShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AppShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            "$position · $label",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        lines.forEach { Text(SecondVoice.plain(it), style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
private fun SimpleSongFooter(
    slideCount: Int,
    saveError: String?,
    saveEnabled: Boolean,
    onUseFullEditor: () -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .height(58.dp)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        GhostButton(shape = AppShape(9.dp), onClick = onUseFullEditor) {
            Text(stringResource(Res.string.simple_editor_full_editor))
        }
        FooterMessage(stringResource(Res.string.simple_editor_slide_count, slideCount), saveError)
        GhostButton(shape = AppShape(9.dp), onClick = onDismiss) {
            Text(stringResource(Res.string.cancel))
        }
        RaisedButton(
            shape = AppShape(9.dp),
            enabled = saveEnabled,
            onClick = onSave,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Text(stringResource(Res.string.save))
        }
    }
}

private const val LYRICS_WEIGHT = 1.4f
private const val TITLE_WEIGHT = 2.4f

/** The lyrics box, for tests to type into. */
const val SIMPLE_LYRICS_TAG = "simple_song_lyrics"
