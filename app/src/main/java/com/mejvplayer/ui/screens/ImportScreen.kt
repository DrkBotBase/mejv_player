package com.mejvplayer.ui.screens

import com.mejvplayer.R
import com.mejvplayer.tr
import com.mejvplayer.data.spotify.SpotifyLinkImport
import com.mejvplayer.ui.components.PrismButton
import com.mejvplayer.ui.components.PrismOutlinedButton
import com.mejvplayer.ui.components.PrismSpinner
import com.mejvplayer.ui.components.PrismTextButton
import com.mejvplayer.ui.components.PrismTextField
import com.mejvplayer.ui.theme.PrismIcons
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mejvplayer.data.SyncState
import com.mejvplayer.ui.LocalNavigator
import com.mejvplayer.ui.Routes
import com.mejvplayer.ui.components.EmptyState
import com.mejvplayer.ui.components.SubPage
import com.mejvplayer.ui.theme.LocalAppSettings
import com.mejvplayer.ui.theme.LocalContainer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val TMM = "https://www.tunemymusic.com/transfer"

/**
 * Library → Import playlist. The link import needs no account: MEJV's API reads the Spotify
 * playlist and its songs are matched on YouTube Music here. TuneMyMusic (the service YouTube
 * Music's own app uses) moves playlists into the YouTube Music account, for signed-in listeners.
 */
@Composable
fun ImportScreen(bottomPadding: Dp) {
    val c = LocalContainer.current
    val nav = LocalNavigator.current
    val settings = LocalAppSettings.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val sync by c.library.syncState.collectAsState()

    val linkImport = remember(c) { SpotifyLinkImport(c.http, c.ytm, c.prismLibrary) }
    var link by rememberSaveable { mutableStateOf("") }
    var running by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var progress by remember { mutableStateOf<SpotifyLinkImport.Progress?>(null) }
    var result by remember { mutableStateOf<SpotifyLinkImport.Result?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) { onDispose { job?.cancel() } }

    fun start() {
        if (running || link.isBlank()) return
        if (!SpotifyLinkImport.isLink(link)) { error = tr(R.string.import_link_bad_url); return }
        error = null
        result = null
        progress = null
        running = true
        job = scope.launch {
            try {
                result = linkImport.import(link) { progress = it }
            } catch (e: CancellationException) {
                progress = null
                throw e
            } catch (e: Exception) {
                error = e.message?.takeIf { it.isNotBlank() } ?: tr(R.string.import_link_failed)
            } finally {
                running = false
                job = null
            }
        }
    }

    // Set once TuneMyMusic was opened, so coming back to Prism pulls in the new playlists.
    var opened by remember { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME && opened) { opened = false; scope.launch { c.library.sync() } }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    fun open(path: String) { opened = true; uri.openUri("$TMM$path") }

    SubPage(tr(R.string.import_playlist), bottomPadding, subtitle = tr(R.string.from_spotify_apple_music_and_more)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr(R.string.import_from_a_link), style = MaterialTheme.typography.titleSmall)
                Text(
                    tr(R.string.import_from_a_link_note),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
                PrismTextField(
                    link, { link = it.take(2000) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !running,
                    label = { Text(tr(R.string.spotify_playlist_link)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { start() }),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PrismButton(onClick = ::start, enabled = !running && link.isNotBlank(), modifier = Modifier.weight(1f)) {
                        if (running) PrismSpinner(Modifier.size(16.dp), stroke = 2.dp)
                        else Icon(PrismIcons.PlaylistAdd, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr(R.string.import_link_action))
                    }
                    if (running) {
                        PrismTextButton(onClick = { job?.cancel() }) { Text(tr(R.string.cancel)) }
                    }
                }

                progress?.let { p ->
                    val fraction = if (p.total <= 0) 0f else p.done.toFloat() / p.total
                    Box(
                        Modifier.fillMaxWidth().height(6.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(scheme.onSurface.copy(alpha = 0.12f))
                    ) {
                        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(scheme.primary))
                    }
                    Text(
                        tr(R.string.import_link_progress, p.done, p.total),
                        style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                    )
                }

                error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.error) }

                result?.let { r ->
                    Text(
                        if (r.playlistId != null) tr(R.string.import_link_done, r.matched, r.total, r.name)
                        else tr(R.string.import_link_done_none),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (r.unsure.isNotEmpty()) {
                        Text(
                            tr(R.string.import_link_unsure, r.unsure.size) + ": " + r.unsure.take(3).joinToString(", "),
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                        )
                    }
                    if (r.missing.isNotEmpty()) {
                        Text(
                            tr(R.string.import_link_missing, r.missing.size) + ": " + r.missing.take(3).joinToString(", "),
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                        )
                    }
                    if (r.mayBeTruncated) {
                        Text(
                            tr(R.string.import_link_may_be_truncated),
                            style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                        )
                    }
                    r.playlistId?.let { id ->
                        PrismOutlinedButton(onClick = { nav.go(Routes.playlist(id)) }, Modifier.fillMaxWidth()) {
                            Text(tr(R.string.import_link_open))
                        }
                    }
                }
            }
        }

        if (!settings.isLoggedIn) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    EmptyState(PrismIcons.PlaylistAdd, tr(R.string.sign_in_to_import_playlists), tr(R.string.imported_playlists_go_to_your_youtube))
                    PrismButton(onClick = { nav.go(Routes.LOGIN) }) { Icon(PrismIcons.Login, null); Spacer(Modifier.width(8.dp)); Text(tr(R.string.sign_in)) }
                }
            }
            return@SubPage
        }

        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    tr(R.string.tunemymusic_copies_your_playlists_liked_songs_all),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
                PrismButton(onClick = { open("/spotify-to-youtube-music") }, Modifier.fillMaxWidth()) { Text(tr(R.string.from_spotify)) }
                PrismButton(onClick = { open("/apple-music-to-youtube-music") }, Modifier.fillMaxWidth()) { Text(tr(R.string.from_apple_music)) }
                PrismOutlinedButton(onClick = { open("") }, Modifier.fillMaxWidth()) {
                    Text(tr(R.string.from_another_service_or_a_file)); Spacer(Modifier.width(8.dp)); Icon(PrismIcons.OpenInNew, null, Modifier.size(18.dp))
                }
                Spacer(Modifier.size(4.dp))
                Text(tr(R.string.how_it_works), style = MaterialTheme.typography.titleSmall)
                Text(
                    tr(R.string.t_1_sign_in_to_spotify_or_all, settings.accountEmail.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()) + "\n" +
                        tr(R.string.t_3_when_the_transfer_finishes_come),
                    style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant,
                )
                PrismTextButton(onClick = { scope.launch { c.library.sync() } }, enabled = sync != SyncState.SYNCING) {
                    if (sync == SyncState.SYNCING) PrismSpinner(Modifier.size(16.dp), stroke = 2.dp)
                    else Icon(PrismIcons.Sync, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (sync == SyncState.SYNCING) tr(R.string.syncing) else tr(R.string.sync_library_now))
                }
                Text(
                    tr(R.string.tunemymusic_is_a_separate_service_not_all),
                    style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
