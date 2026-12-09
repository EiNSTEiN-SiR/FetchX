package org.fetchx.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.fetchx.app.engine.CodecPref
import org.fetchx.app.engine.ContainerPref
import org.fetchx.app.engine.MediaType
import org.fetchx.app.engine.PLAYLIST_HEIGHTS
import org.fetchx.app.engine.PlaylistInfo
import org.fetchx.app.ui.AddState
import org.fetchx.app.ui.AppViewModel

private fun duration(sec: Long): String {
    if (sec <= 0) return ""
    val h = sec / 3600
    val m = (sec % 3600) / 60
    val s = sec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

/** Playlist mode: tick the videos to download, pick one set of options, and each video becomes its own queue item. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPanel(vm: AppViewModel, st: AddState, info: PlaylistInfo) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(info.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            listOfNotNull(info.uploader, "${st.playlistSelected.size} of ${info.entries.size} selected").joinToString(" • "),
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { vm.selectAllPlaylist(true) }) { Text("Select all") }
            TextButton(onClick = { vm.selectAllPlaylist(false) }) { Text("Select none") }
        }

        // Nested scrolling inside the sheet's own scroll column needs a bounded height, so the list is capped.
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 280.dp)) {
            items(info.entries, key = { it.url }) { e ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = e.available) { vm.togglePlaylistItem(e.url) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = e.url in st.playlistSelected,
                        onCheckedChange = { vm.togglePlaylistItem(e.url) },
                        enabled = e.available,
                    )
                    Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                        Text(e.title, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val d = duration(e.durationSec)
                        if (d.isNotEmpty()) {
                            Text(d, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            MediaType.entries.forEachIndexed { i, t ->
                SegmentedButton(
                    selected = st.type == t,
                    onClick = { vm.updateAdd { it.copy(type = t) } },
                    shape = SegmentedButtonDefaults.itemShape(i, MediaType.entries.size),
                ) { Text(t.label, maxLines = 1, fontSize = 12.sp) }
            }
        }
        if (st.type != MediaType.AUDIO_ONLY) {
            Label("Resolution (applies to every video)")
            val heights = listOf(0) + PLAYLIST_HEIGHTS
            ChipRow(heights, st.playlistHeight, { if (it == 0) "Best" else "${it}p" }) { h ->
                vm.updateAdd { it.copy(playlistHeight = h) }
            }
            Label("Video codec")
            ChipRow(CodecPref.entries, st.codec, { it.label }) { c -> vm.updateAdd { it.copy(codec = c) } }
            Label("Container")
            ChipRow(ContainerPref.entries, st.container, { it.label }) { c -> vm.updateAdd { it.copy(container = c) } }
        } else {
            AudioChips(vm, st)
        }
        ExtrasSection(vm, st)
    }
}
