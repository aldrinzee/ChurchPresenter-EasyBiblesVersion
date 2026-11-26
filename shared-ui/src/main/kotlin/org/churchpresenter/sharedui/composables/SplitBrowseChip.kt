package org.churchpresenter.sharedui.composables

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.TooltipArea
import androidx.compose.foundation.TooltipPlacement
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.churchpresenter.strings.generated.resources.Res
import org.churchpresenter.strings.generated.resources.split_browse_chip
import org.churchpresenter.strings.generated.resources.split_browse_hint
import org.churchpresenter.theme.components.RaisedFilterChip
import org.churchpresenter.theme.liveColor
import org.churchpresenter.theme.onLiveColor
import org.jetbrains.compose.resources.stringResource

/**
 * The Split chip a tab's top bar carries: on, what is live keeps a column of its own while the
 * operator browses. Filled in the theme's live colour while on, so it reads as the switch for that
 * column.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SplitBrowseChip(on: Boolean, onToggle: () -> Unit) {
    TooltipArea(
        tooltip = {
            Surface(color = MaterialTheme.colorScheme.inverseSurface, shape = MaterialTheme.shapes.extraSmall) {
                Text(
                    stringResource(Res.string.split_browse_hint),
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        },
        tooltipPlacement = TooltipPlacement.ComponentRect(Alignment.BottomCenter, offset = DpOffset(0.dp, 4.dp)),
    ) {
        RaisedFilterChip(
            selected = on,
            onClick = onToggle,
            selectedContainerColor = MaterialTheme.liveColor,
            selectedLabelColor = MaterialTheme.onLiveColor,
            label = {
                Text(
                    stringResource(Res.string.split_browse_chip),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                )
            },
        )
    }
}
