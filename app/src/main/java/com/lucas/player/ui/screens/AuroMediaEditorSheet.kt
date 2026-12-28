package com.lucas.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lucas.player.data.LibraryRepository
import com.lucas.player.data.MusicDatabase
import com.lucas.player.ui.theme.AuroType

@Composable
fun AuroMediaEditorSheet(
    entityType: String,
    entityKey: String,
    entityTitle: String,
    initialMedia: MusicDatabase.CustomMedia?,
    libraryRepository: LibraryRepository = LibraryRepository.getInstance(),
    onSaved: (MusicDatabase.CustomMedia?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entityTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Media editor wireframe ($entityType)", style = AuroType.Subtitle)
                OutlinedButton(
                    onClick = {
                        libraryRepository.deleteCustomMedia(entityType, entityKey)
                        onSaved(null)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear custom media")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
