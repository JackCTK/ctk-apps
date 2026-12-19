package cc.ctkplayground.steamtracker.ui.gunpla

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.GunplaKitStatus
import cc.ctkplayground.steamtracker.data.GunplaKitSummary
import cc.ctkplayground.steamtracker.ui.components.CtkConfirmDialog
import cc.ctkplayground.steamtracker.ui.components.CtkPanel
import cc.ctkplayground.steamtracker.ui.components.CtkPanelPadding
import cc.ctkplayground.steamtracker.ui.components.ErrorText
import cc.ctkplayground.steamtracker.ui.components.LoadingBox
import cc.ctkplayground.steamtracker.ui.theme.CtkTheme
import cc.ctkplayground.steamtracker.ui.theme.CtkTypography

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GunplaListScreen(
    state: GunplaListUiState,
    onOpen: (Int) -> Unit,
    onRefresh: () -> Unit,
    onOpenCreate: () -> Unit,
    onCloseCreate: () -> Unit,
    onCreateNameChange: (String) -> Unit,
    onCreate: () -> Unit,
    onRequestDelete: (GunplaKitSummary) -> Unit,
    onCancelDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
    onOpenColors: () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
) {
    val colors = CtkTheme.colors

    LaunchedEffect(Unit) { onRefresh() }

    // null = all statuses
    var statusFilter by rememberSaveable { mutableStateOf<String?>(GunplaKitStatus.BUILDING) }
    val visibleKits = if (statusFilter == null) state.kits else state.kits.filter { it.status == statusFilter }
    // Shown under the name field only after Add was tapped on an empty name.
    var createSubmitted by remember(state.createOpen) { mutableStateOf(false) }
    val nameFocus = remember { FocusRequester() }
    val nameInvalid = createSubmitted && state.createName.trim().isEmpty()

    state.deleteTarget?.let { target ->
        CtkConfirmDialog(
            title = stringResource(R.string.gunpla_delete_kit_header),
            body = stringResource(R.string.gunpla_delete_kit_body, target.name),
            confirmLabel = stringResource(R.string.action_delete),
            cancelLabel = stringResource(R.string.action_cancel),
            confirming = state.deleting,
            onConfirm = onConfirmDelete,
            onDismiss = onCancelDelete,
        )
    }

    if (state.createOpen) {
        AlertDialog(
            onDismissRequest = { if (!state.creating) onCloseCreate() },
            title = { Text(stringResource(R.string.gunpla_create_title)) },
            text = {
                OutlinedTextField(
                    value = state.createName,
                    onValueChange = onCreateNameChange,
                    label = { Text(stringResource(R.string.gunpla_kit_name)) },
                    singleLine = true,
                    enabled = !state.creating,
                    isError = nameInvalid,
                    supportingText = if (nameInvalid) {
                        { Text(stringResource(R.string.gunpla_enter_name)) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(nameFocus),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        createSubmitted = true
                        if (state.createName.trim().isEmpty()) nameFocus.requestFocus() else onCreate()
                    },
                    enabled = !state.creating,
                ) {
                    Text(stringResource(R.string.action_add))
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseCreate, enabled = !state.creating) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        containerColor = colors.bg,
        bottomBar = bottomBar,
        floatingActionButton = {
            FloatingActionButton(onClick = onOpenCreate) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.gunpla_create_title))
            }
        },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.gunpla_title)) },
                actions = {
                    IconButton(onClick = onOpenColors) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = stringResource(R.string.saved_colors_title),
                        )
                    }
                    IconButton(
                        onClick = onRefresh,
                        enabled = !state.loading && !state.refreshing && !state.deleting,
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.action_refresh),
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.loading && state.kits.isEmpty() -> LoadingBox(Modifier.padding(padding))
            state.error != null && state.kits.isEmpty() -> {
                Column(Modifier.padding(padding)) {
                    ErrorText(state.error)
                    Text(
                        stringResource(R.string.gunpla_retry),
                        modifier = Modifier
                            .padding(16.dp)
                            .clickable(onClick = onRefresh),
                        color = colors.games,
                    )
                }
            }
            else -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (state.refreshing) {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    if (state.error != null) {
                        ErrorText(state.error, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                    if (state.kits.isEmpty()) {
                        Text(
                            stringResource(R.string.gunpla_empty),
                            modifier = Modifier.padding(16.dp),
                            style = CtkTypography.bodyMedium,
                            color = colors.mist,
                        )
                    } else {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            val tabs = listOf<String?>(null) + GunplaKitStatus.all
                            tabs.forEach { status ->
                                val count = if (status == null) {
                                    state.kits.size
                                } else {
                                    state.kits.count { it.status == status }
                                }
                                val label = if (status == null) {
                                    stringResource(R.string.gunpla_filter_all)
                                } else {
                                    stringResource(gunplaStatusLabel(status))
                                }
                                FilterChip(
                                    selected = statusFilter == status,
                                    onClick = { statusFilter = status },
                                    label = { Text("$label ($count)") },
                                )
                            }
                        }
                        if (visibleKits.isEmpty()) {
                            Text(
                                stringResource(R.string.gunpla_empty_filter),
                                modifier = Modifier.padding(16.dp),
                                style = CtkTypography.bodyMedium,
                                color = colors.mist,
                            )
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(visibleKits, key = { it.id }) { kit ->
                                KitSummaryRow(
                                    kit = kit,
                                    onOpen = { onOpen(kit.id) },
                                    onDelete = { onRequestDelete(kit) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KitSummaryRow(
    kit: GunplaKitSummary,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = CtkTheme.colors
    CtkPanel(padding = CtkPanelPadding.Md) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    kit.name,
                    style = CtkTypography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.ink,
                )
                Text(
                    if (kit.partCount == 0) {
                        stringResource(R.string.gunpla_no_parts_yet)
                    } else {
                        stringResource(
                            R.string.gunpla_cut_progress,
                            kit.cutCount,
                            kit.partCount,
                            kit.completeSectionCount,
                            kit.sectionCount,
                        )
                    },
                    style = CtkTypography.bodySmall,
                    color = colors.mist,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = colors.watchlist,
                )
            }
        }
    }
}
