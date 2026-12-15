package com.mejvplayer.ui.screens

import com.mejvplayer.R
import com.mejvplayer.data.license.LicenseConfig
import com.mejvplayer.data.license.LicenseState
import com.mejvplayer.tr
import com.mejvplayer.ui.components.PrismButton
import com.mejvplayer.ui.components.PrismOutlinedButton
import com.mejvplayer.ui.components.PrismSpinner
import com.mejvplayer.ui.components.PrismTextButton
import com.mejvplayer.ui.components.PrismTextField
import com.mejvplayer.ui.components.SubPage
import com.mejvplayer.ui.theme.LocalContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mejvplayer.ui.theme.PrismIcons
import kotlinx.coroutines.launch

/**
 * The unlock: the 7-day trial, the US$5 key and its activation. With [gate] it is the screen the
 * app opens on when there is nothing valid; from Settings it has a back arrow and shows the state.
 */
@Composable
fun ActivateScreen(bottomPadding: Dp, gate: Boolean, onDone: () -> Unit) {
    val c = LocalContainer.current
    val uri = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val state by c.license.state.collectAsState()
    val message by c.license.message.collectAsState()

    var key by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var restoring by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var order by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(state, gate) {
        if (gate && (state is LicenseState.Pro || state is LicenseState.Trial)) onDone()
    }

    fun activate() {
        if (busy || key.isBlank()) return
        busy = true
        scope.launch {
            val result = c.license.activate(key)
            busy = false
            if (result.isSuccess && gate) onDone()
        }
    }

    SubPage(tr(R.string.mejv_pro), bottomPadding, subtitle = tr(R.string.pro_subtitle), showBack = !gate) {
        item {
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Icon(PrismIcons.Lock, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        when (val s = state) {
                            LicenseState.Loading -> tr(R.string.pro_checking)
                            is LicenseState.Pro -> tr(R.string.pro_active)
                            is LicenseState.Trial -> tr(R.string.pro_trial_left, s.daysLeft)
                            is LicenseState.Locked -> if (s.trialOver) tr(R.string.pro_trial_over) else tr(R.string.pro_offline_trial)
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                val pro = state as? LicenseState.Pro
                if (pro != null) {
                    if (pro.maxDevices > 0) {
                        Text(
                            tr(R.string.pro_devices, pro.devices, pro.maxDevices),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    PrismTextButton(onClick = {
                        scope.launch { c.license.deactivate() }
                    }) { Text(tr(R.string.pro_deactivate)) }
                    Text(
                        tr(R.string.pro_deactivate_info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    PrismButton(onClick = { uri.openUri(LicenseConfig.BUY_URL) }, Modifier.fillMaxWidth()) {
                        Icon(PrismIcons.Heart, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr(R.string.pro_buy))
                    }
                    Text(
                        tr(R.string.pro_buy_info),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (state is LicenseState.Trial) {
                    PrismOutlinedButton(onClick = onDone, Modifier.fillMaxWidth()) { Text(tr(R.string.pro_continue)) }
                }

                if ((state as? LicenseState.Locked)?.offline == true) {
                    PrismOutlinedButton(onClick = {
                        scope.launch { c.license.refresh() }
                    }, Modifier.fillMaxWidth()) { Text(tr(R.string.pro_retry)) }
                }

                if (pro == null) {
                    Text(tr(R.string.pro_key), style = MaterialTheme.typography.titleSmall)
                    PrismTextField(
                        key, { key = it.take(80) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        singleLine = true,
                        placeholder = { Text("ABCDE-FGHJK-MNPQR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { activate() }),
                    )
                    PrismButton(onClick = ::activate, enabled = !busy && key.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        if (busy) PrismSpinner(Modifier.size(16.dp), stroke = 2.dp)
                        else Icon(PrismIcons.Check, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr(R.string.pro_activate))
                    }
                }

                PrismTextButton(onClick = { restoring = !restoring }) { Text(tr(R.string.pro_restore)) }
                if (restoring) {
                    Text(tr(R.string.pro_restore_info), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PrismTextField(
                        email, { email = it.take(200) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(tr(R.string.pro_email)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    )
                    PrismTextField(
                        order, { order = it.take(120) }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(tr(R.string.pro_order)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = {
                            if (email.isNotBlank() && order.isNotBlank()) scope.launch { c.license.restore(email, order) }
                        }),
                    )
                    PrismOutlinedButton(
                        onClick = { scope.launch { c.license.restore(email, order) } },
                        enabled = email.isNotBlank() && order.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(tr(R.string.pro_send)) }
                }

                message?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Text(
                    tr(R.string.pro_privacy),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    tr(R.string.pro_gpl),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                PrismTextButton(onClick = { uri.openUri(LicenseConfig.HELP_URL) }) { Text(tr(R.string.pro_help)) }
            }
        }
    }
}
