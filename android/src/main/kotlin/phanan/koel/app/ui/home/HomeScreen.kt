package phanan.koel.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import phanan.koel.app.AppSheet
import phanan.koel.app.ui.LocalAppModel
import phanan.koel.app.ui.components.CardCarousel
import phanan.koel.app.ui.library.AlbumCard
import phanan.koel.app.ui.library.ArtistCard
import phanan.koel.app.ui.library.PlayableCard
import phanan.koel.app.ui.player.PlaybackSettingsEntry
import phanan.koel.app.ui.components.Artwork
import phanan.koel.app.ui.components.ConfirmDialog
import phanan.koel.app.ui.components.ListPlaceholder
import phanan.koel.app.ui.components.MenuAction
import phanan.koel.app.ui.components.MenuItems
import phanan.koel.app.ui.components.RefreshableListScaffold
import phanan.koel.app.ui.components.SectionSpacing
import phanan.koel.app.ui.components.PlayableRow
import phanan.koel.app.ui.components.rememberLoading
import phanan.koel.app.ui.components.ScreenBottomPadding
import phanan.koel.app.ui.library.RemoveAllDownloadsConfirmation
import phanan.koel.app.ui.main.Route
import phanan.koel.app.ui.theme.KoelColors
import phanan.koel.shared.ui.HomeBlock

@Composable
fun HomeScreen() {
    val app = LocalAppModel.current
    val overview = app.core.overview
    val user by app.core.auth.currentUser.collectAsStateWithLifecycle()
    val recentlyPlayed by app.core.recentlyPlayed.items.collectAsStateWithLifecycle()
    val serverInfo by app.core.session.serverInfo.collectAsStateWithLifecycle()
    val blocks = HomeBlock.ordered(user?.preferences?.homeBlocksOrder.orEmpty())
    val blockItems = blocks.associateWith { block -> block.collectItems(overview) }
    val isEmpty = recentlyPlayed.isEmpty() && blockItems.values.all { it.isEmpty }
    val loading = rememberLoading { forceRefresh ->
        runCatching { overview.refresh() }
            .onFailure { if (forceRefresh && !isEmpty) app.messages.showError() }
            .getOrThrow()
    }

    RefreshableListScaffold(
        title = "Home",
        loading = loading,
        isEmpty = isEmpty,
        placeholder = {
            ListPlaceholder(
                loading,
                emptyTitle = "No activities… yet",
                emptyIcon = Icons.Default.MusicNote,
                emptyDescription = "Pull down to refresh this screen.",
            )
        },
        actions = {
            IconButton(onClick = { app.navigator.push(Route.RecentlyPlayed) }) {
                Icon(Icons.Outlined.Schedule, contentDescription = "Recently Played")
            }
            ProfileMenu()
        },
    ) { topPadding ->
        LazyColumn(
            contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = ScreenBottomPadding),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            if (recentlyPlayed.isNotEmpty()) {
                item(key = "recent") {
                    Column { recentlyPlayed.take(4).forEach { PlayableRow(it, hasQueueSwipes = false) } }
                }
            }
            if (serverInfo?.usesMoodMixes == true) item(key = "mood-mixes") { MoodMixSection() }
            blocks.forEach { block ->
                val items = blockItems.getValue(block)
                if (!items.isEmpty) item(key = block.name) { BlockShelf(block, items) }
            }
        }
    }
}

@Composable
private fun BlockShelf(block: HomeBlock, items: HomeBlockItems) {
    val app = LocalAppModel.current
    val onShowAll = { app.navigator.push(block.seeAll) }
    when (items) {
        is HomeBlockItems.Songs -> CardCarousel(block.title, items.playables, key = { it.id }, onShowAll = onShowAll) { PlayableCard(it) }
        is HomeBlockItems.Albums -> CardCarousel(block.title, items.albums, key = { it.id }, onShowAll = onShowAll) { AlbumCard(it) }
        is HomeBlockItems.Artists -> CardCarousel(block.title, items.artists, key = { it.id }, onShowAll = onShowAll) { ArtistCard(it) }
    }
}

/** The avatar on Home: who is logged in, Playback Settings, Remove All Downloads and Log out. */
@Composable
private fun ProfileMenu() {
    val app = LocalAppModel.current
    val user by app.core.auth.currentUser.collectAsStateWithLifecycle()
    val downloaded by app.core.downloads.downloadedIds.collectAsStateWithLifecycle()
    var isOpen by rememberSaveable { mutableStateOf(false) }
    var isConfirmingLogOut by rememberSaveable { mutableStateOf(false) }
    var isConfirmingRemoveDownloads by rememberSaveable { mutableStateOf(false) }

    Box {
        IconButton(onClick = { isOpen = true }) {
            val avatar = user?.avatar
            if (avatar.isNullOrBlank()) {
                Icon(Icons.Default.AccountCircle, contentDescription = "Profile")
            } else {
                Artwork(avatar, size = 30.dp, isCircle = true)
            }
        }
        DropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            user?.let {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(it.name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold), color = KoelColors.secondaryText)
                    Text(it.email, style = MaterialTheme.typography.labelMedium, color = KoelColors.secondaryText)
                }
                HorizontalDivider(color = KoelColors.hairline)
            }
            MenuItems(
                listOf(
                    MenuAction(PlaybackSettingsEntry.LABEL, PlaybackSettingsEntry.icon) { app.sheet = AppSheet.PlaybackSettings },
                    MenuAction("Remove all downloads", Icons.Outlined.DownloadForOffline, isDestructive = true, isEnabled = downloaded.isNotEmpty(), startsSection = true) {
                        isConfirmingRemoveDownloads = true
                    },
                    MenuAction("Log out", Icons.AutoMirrored.Filled.Logout, isDestructive = true) { isConfirmingLogOut = true },
                ),
            ) { isOpen = false }
        }
    }

    if (isConfirmingLogOut) {
        ConfirmDialog(title = "Log out?", confirmLabel = "Confirm", onDismiss = { isConfirmingLogOut = false }) {
            app.logOut()
        }
    }
    if (isConfirmingRemoveDownloads) RemoveAllDownloadsConfirmation { isConfirmingRemoveDownloads = false }
}
