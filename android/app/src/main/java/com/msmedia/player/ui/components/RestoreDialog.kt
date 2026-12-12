package com.msmedia.player.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.msmedia.player.playback.RestorePromptInfo
import com.msmedia.player.playback.RestoreSelection
import com.msmedia.player.util.TimeFormat

@Composable
fun RestoreDialog(
    info: RestorePromptInfo,
    onDismiss: () -> Unit,
    onApply: (RestoreSelection) -> Unit
) {
    var preferences by remember(info) { mutableStateOf(true) }
    var playlists by remember(info) { mutableStateOf(true) }
    var history by remember(info) { mutableStateOf(true) }
    var bookmarks by remember(info) { mutableStateOf(true) }
    var favorites by remember(info) { mutableStateOf(true) }
    var resume by remember(info) { mutableStateOf(true) }

    val selection = RestoreSelection(
        preferences = preferences,
        playlists = playlists,
        history = history,
        bookmarks = bookmarks,
        favorites = favorites,
        resumePositions = resume
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(str("backup_restore_title"), modifier = Modifier.semantics { heading() }) },
        text = {
            Column(
                Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    str(
                        "backup_restore_message",
                        TimeFormat.formatDateTime(info.createdAt)
                    )
                )
                Spacer(Modifier.height(6.dp))
                SwitchRow(
                    title = str("backup_restore_prefs"),
                    checked = preferences,
                    onCheckedChange = { preferences = it }
                )
                SwitchRow(
                    title = str("backup_restore_playlists"),
                    checked = playlists,
                    onCheckedChange = { playlists = it }
                )
                SwitchRow(
                    title = str("backup_restore_history"),
                    checked = history,
                    onCheckedChange = { history = it }
                )
                SwitchRow(
                    title = str("backup_restore_bookmarks"),
                    checked = bookmarks,
                    onCheckedChange = { bookmarks = it }
                )
                SwitchRow(
                    title = str("backup_restore_favorites"),
                    checked = favorites,
                    onCheckedChange = { favorites = it }
                )
                SwitchRow(
                    title = str("backup_restore_resume"),
                    checked = resume,
                    onCheckedChange = { resume = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selection) },
                enabled = selection.hasAny,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text(str("restore")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) { Text(str("cancel")) }
        }
    )
}
