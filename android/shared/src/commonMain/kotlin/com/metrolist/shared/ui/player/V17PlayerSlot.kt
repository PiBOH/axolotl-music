package com.metrolist.shared.ui.player

import androidx.compose.runtime.Composable
import com.metrolist.shared.viewmodels.PlayerViewModel

/**
 * Where the Android app hands its Apple Music v17 player to the shared player
 * screen.
 *
 * The v17 player is imported from BitChord and lives in an Android/JVM module
 * with this app's Compose, so `PlayerScreen` — which is common code — cannot
 * reference it. The app installs the composable once at startup; where nothing
 * is installed, the shared screen falls back to the in-module
 * [ApplePlayerScreen].
 */
object V17PlayerSlot {
    var content:
        (
            @Composable
            (
                viewModel: PlayerViewModel,
                onClose: () -> Unit,
                onNavigateToAlbum: (String) -> Unit,
                onNavigateToArtist: (String) -> Unit,
                onNavigateToListenTogether: () -> Unit,
            ) -> Unit
        )? = null
}
