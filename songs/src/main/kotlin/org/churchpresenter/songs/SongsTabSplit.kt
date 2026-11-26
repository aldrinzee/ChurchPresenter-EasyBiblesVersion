package org.churchpresenter.songs

import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.churchpresenter.core.models.songs.LyricSection
import org.churchpresenter.core.models.songs.SongItem
import org.churchpresenter.sharedui.composables.BibleListRowShape
import org.churchpresenter.sharedui.composables.LiveColumnHeader
import org.churchpresenter.sharedui.composables.bibleLiveTint
import org.churchpresenter.sharedui.composables.bibleRowColors
import org.churchpresenter.sharedui.composables.liveColumnCard
import org.churchpresenter.sharedui.composables.rememberRowHover
import org.churchpresenter.sharedui.composables.rowPad
import org.churchpresenter.sharedui.models.Presenting
import org.churchpresenter.sharedui.utils.sectionLabelOf
import org.churchpresenter.songchords.SecondVoice
import org.churchpresenter.strings.generated.resources.Res
import org.churchpresenter.strings.generated.resources.live_preview_title
import org.churchpresenter.strings.generated.resources.simple_editor_untitled_section
import org.jetbrains.compose.resources.stringResource

/*
 * Split browse in the Songs tab: while a song is on screen, its sections stay in a column of their
 * own, in the theme's live colour, whatever song is selected for browsing beside it. A click there
 * puts that section of the live song on screen without moving the browsing selection.
 */

/** The song on screen, when split browse has something to show. */
internal val SongsTabController.liveSong: SongItem?
    get() {
        val id = live.songId ?: return null
        if (!isPresenting) return null
        return live.song?.takeIf { it.songId == id }
            ?: viewModel.allSongItemsState.value.firstOrNull { it.songId == id }
    }

/** Whether the live column is drawn: split browse is on and a song is on screen. */
internal val SongsTabController.showsLiveColumn: Boolean
    get() = appSettings.songSplitBrowse && liveSong != null

/** Puts section [index] of the live song on screen, leaving the browsing selection where it is. */
internal fun SongsTabController.showLiveSection(index: Int) {
    val song = liveSong ?: return
    val sections = viewModel.getLyricSections(song)
    val section = sections.getOrNull(index) ?: return
    val tuning = appSettings.tuningFor(song.songId)
    onAllSectionsChanged(sections)
    onSectionIndexChanged(index)
    onLineIndexChanged(0)
    onSongItemSelected(section.copy(bpm = tuning.bpm, capo = tuning.capo))
    onInstanceLinkSendSongSection?.invoke(song.number, index, 0)
    live.titleSlideSelected = false
    live.live(song.songId, index, 0)
    onPresenting(Presenting.LYRICS)
    // The browsing selection follows only when it is the live song, so its own panel agrees.
    if (selectedSong?.songId == song.songId) {
        viewModel.selectSection(index)
        viewModel.setLineIndex(0)
    }
}

/** The live song's sections, beside the lyrics panel. */
@Composable
internal fun SongsTabController.SongLiveColumn(row: RowScope) = with(row) {
    val song = liveSong ?: return@with
    val sections = remember(song, appSettings) { viewModel.getLyricSections(song) }
    val liveIndex = if (live.titleSlideSelected) -1 else live.sectionIndex
    val untitled = stringResource(Res.string.simple_editor_untitled_section)
    val listState = rememberLazyListState()
    LaunchedEffect(liveIndex, song.songId) {
        if (liveIndex in sections.indices) listState.animateScrollToItem(liveIndex)
    }
    Column(
        modifier = Modifier
            .width(LIVE_COLUMN_WIDTH)
            .fillMaxHeight()
            .padding(top = 4.dp, end = 4.dp, bottom = 4.dp)
            .liveColumnCard(),
    ) {
        LiveColumnHeader(stringResource(Res.string.live_preview_title), song.title)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 8.dp, top = 4.dp, end = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(rowPad(4.dp)),
            ) {
                itemsIndexed(sections) { index, section ->
                    LiveSectionRow(section, untitled, isLive = index == liveIndex) { showLiveSection(index) }
                }
            }
            VerticalScrollbar(
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
                adapter = rememberScrollbarAdapter(listState),
            )
        }
    }
}

@Composable
private fun LiveSectionRow(section: LyricSection, untitled: String, isLive: Boolean, onClick: () -> Unit) {
    val (hover, hovered) = rememberRowHover()
    val name = section.header?.let(::sectionLabelOf) ?: untitled
    val label = if (section.slideCount > 1) "$name ${section.slideIndex + 1}/${section.slideCount}" else name
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BibleListRowShape)
            .background(
                when {
                    isLive -> bibleLiveTint()
                    hovered -> bibleRowColors(selected = false, hovered = true).background
                    else -> Color.Transparent
                },
            )
            .hoverable(hover)
            .clickable(interactionSource = hover, indication = null, onClick = onClick)
            .padding(horizontal = rowPad(10.dp), vertical = rowPad(6.dp)),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        section.lines.take(PREVIEW_LINES).forEach { line ->
            Text(
                SecondVoice.plain(line),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val LIVE_COLUMN_WIDTH = 240.dp
private const val PREVIEW_LINES = 2
