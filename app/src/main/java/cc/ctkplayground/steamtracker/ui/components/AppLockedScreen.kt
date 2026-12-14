package cc.ctkplayground.steamtracker.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.AppKeys

/** String resource for an app key's display name. */
fun appNameRes(app: String): Int = when (app) {
    AppKeys.Games -> R.string.access_app_games
    AppKeys.Ebooks -> R.string.access_app_ebooks
    AppKeys.Gunpla -> R.string.access_app_gunpla
    else -> R.string.access_app_other
}

/**
 * Shown in place of an app the user may not open yet: a button to ask an admin,
 * or "Waiting for approval" once asked. Admins approve requests on the web.
 */
@Composable
fun AppLockedScreen(
    app: String,
    pending: Boolean,
    requesting: Boolean,
    error: String?,
    onRequest: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
) {
    Scaffold(bottomBar = bottomBar) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Filled.Lock,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(appNameRes(app)),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                stringResource(
                    if (pending) R.string.access_pending_note else R.string.access_locked_note,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
            )
            if (error != null) {
                ErrorText(error, Modifier.fillMaxWidth())
                Spacer(Modifier.height(12.dp))
            }
            Button(
                onClick = onRequest,
                enabled = !pending && !requesting,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    stringResource(
                        when {
                            pending -> R.string.access_pending
                            requesting -> R.string.access_requesting
                            else -> R.string.access_request
                        },
                    ),
                )
            }
        }
    }
}
