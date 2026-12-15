package com.mejvplayer.ui.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mejvplayer.R
import com.mejvplayer.data.license.LicenseConfig
import com.mejvplayer.data.license.LicenseState
import com.mejvplayer.tr
import com.mejvplayer.ui.screens.QrCode
import com.mejvplayer.ui.theme.LocalContainer
import kotlinx.coroutines.launch

/**
 * The TV's unlock: the trial's state, a QR to buy on the phone, and the key (typed with the
 * remote's keyboard). Shown instead of the TV's screens while nothing valid is on it.
 */
@Composable
fun TvLicenseScreen(modifier: Modifier = Modifier) {
    val c = LocalContainer.current
    val state by c.license.state.collectAsState()
    val message by c.license.message.collectAsState()
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun activate() {
        if (busy || key.isBlank()) return
        busy = true
        scope.launch {
            c.license.activate(key)
            busy = false
        }
    }

    val status = when (val s = state) {
        LicenseState.Loading -> tr(R.string.pro_checking)
        is LicenseState.Pro -> tr(R.string.pro_active)
        is LicenseState.Trial -> tr(R.string.pro_trial_left, s.daysLeft)
        is LicenseState.Locked -> if (s.trialOver) tr(R.string.pro_trial_over) else tr(R.string.pro_offline_trial)
    }

    Box(modifier.fillMaxSize().padding(horizontal = 72.dp, vertical = 40.dp), contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(56.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Image(painterResource(R.drawable.mejv_logo), null, Modifier.size(120.dp))
                Spacer(Modifier.height(14.dp))
                Text(
                    tr(R.string.mejv_pro),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = scheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(status, style = MaterialTheme.typography.titleMedium, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(tr(R.string.pro_subtitle), style = MaterialTheme.typography.bodyLarge, color = scheme.onSurfaceVariant)
                Spacer(Modifier.height(26.dp))

                BasicTextField(
                    value = key,
                    onValueChange = { key = it.uppercase().take(80) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = scheme.onBackground),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { activate() }),
                    modifier = Modifier.tvItem("license/key").fillMaxWidth()
                        .background(scheme.surfaceVariant, RoundedCornerShape(12.dp))
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    decorationBox = { inner ->
                        if (key.isEmpty()) {
                            Text(
                                tr(R.string.pro_key),
                                style = MaterialTheme.typography.titleMedium,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    },
                )
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TvButton(
                        tr(R.string.pro_activate), ::activate,
                        Modifier.tvItem("license/activate", entry = true),
                        primary = true,
                    )
                    TvButton(
                        tr(R.string.pro_retry),
                        { scope.launch { c.license.refresh() } },
                        Modifier.tvItem("license/retry"),
                    )
                }
                message?.let {
                    Spacer(Modifier.height(12.dp))
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.background(Color.White, RoundedCornerShape(18.dp)).padding(16.dp)
                ) { QrCode(LicenseConfig.BUY_URL, Modifier.size(230.dp)) }
                Spacer(Modifier.height(14.dp))
                Text(
                    tr(R.string.pro_buy),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Text(
                    tr(R.string.pro_buy_info),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.width(280.dp),
                )
            }
        }
    }
}
