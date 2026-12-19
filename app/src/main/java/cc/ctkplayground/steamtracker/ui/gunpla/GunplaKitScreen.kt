package cc.ctkplayground.steamtracker.ui.gunpla

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.GunplaKitDetail
import cc.ctkplayground.steamtracker.data.GunplaKitStatus
import cc.ctkplayground.steamtracker.data.GunplaPart
import cc.ctkplayground.steamtracker.data.GunplaRunner
import cc.ctkplayground.steamtracker.data.GunplaSavedColor
import cc.ctkplayground.steamtracker.data.GunplaSection
import cc.ctkplayground.steamtracker.ui.components.CtkConfirmDialog
import cc.ctkplayground.steamtracker.ui.components.CtkPanel
import cc.ctkplayground.steamtracker.ui.components.CtkPanelPadding
import cc.ctkplayground.steamtracker.ui.components.ErrorText
import cc.ctkplayground.steamtracker.ui.components.LoadingBox
import cc.ctkplayground.steamtracker.ui.theme.CtkTheme
import cc.ctkplayground.steamtracker.ui.theme.CtkTypography
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.Edit
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GunplaKitScreen(
    state: GunplaKitUiState,
    summaryBlocks: List<SummarySectionBlock>,
    onBack: () -> Unit,
    onTab: (KitTab) -> Unit,
    onStatus: (String) -> Unit,
    onToggleRunner: (Int) -> Unit,
    onRunnerCode: (String) -> Unit,
    onRunnerColors: (String) -> Unit,
    onRunnerPlateCount: (String) -> Unit,
    onRunnerPieceCount: (String) -> Unit,
    onAddRunner: () -> Unit,
    onUpdateRunnerPieces: (Int, String) -> Unit,
    onUpdateRunnerColors: (Int, String) -> Unit,
    onSaveColor: (String, String) -> Unit,
    onDeleteRunner: (Int) -> Unit,
    onSectionName: (String) -> Unit,
    onAddSection: () -> Unit,
    onOpenSection: (Int) -> Unit,
    onBackToSections: () -> Unit,
    onPickRunner: (Int) -> Unit,
    onBackToPickRunner: () -> Unit,
    onSetPartLinked: (Int, Boolean) -> Unit,
    onSetPartCut: (Int, Boolean) -> Unit,
    onSetSectionRunnerCut: (Int, Int, Boolean) -> Unit,
    onOpenDuplicate: (GunplaSection) -> Unit,
    onCloseDuplicate: () -> Unit,
    onDuplicateName: (String) -> Unit,
    onConfirmDuplicate: () -> Unit,
    onRequestDeleteSection: (GunplaSection) -> Unit,
    onCancelDeleteSection: () -> Unit,
    onConfirmDeleteSection: () -> Unit,
    onOpenRename: (GunplaSection) -> Unit,
    onCloseRename: () -> Unit,
    onRenameName: (String) -> Unit,
    onConfirmRename: () -> Unit,
    onStartReorderSections: () -> Unit,
    onCancelReorderSections: () -> Unit,
    onSaveSectionOrder: (List<Int>) -> Unit,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: () -> Unit,
) {
    val colors = CtkTheme.colors
    val kit = state.kit

    state.deleteSection?.let { section ->
        CtkConfirmDialog(
            title = stringResource(R.string.gunpla_delete_section_header),
            body = stringResource(R.string.gunpla_delete_section_body, section.name),
            confirmLabel = stringResource(R.string.action_delete),
            cancelLabel = stringResource(R.string.action_cancel),
            confirming = state.busy,
            onConfirm = onConfirmDeleteSection,
            onDismiss = onCancelDeleteSection,
        )
    }

    state.duplicateSection?.let { section ->
        AlertDialog(
            onDismissRequest = { if (!state.busy) onCloseDuplicate() },
            title = { Text(stringResource(R.string.gunpla_duplicate_section)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.gunpla_duplicate_section_body, section.name),
                        style = CtkTypography.bodyMedium,
                        color = colors.mist,
                    )
                    OutlinedTextField(
                        value = state.duplicateName,
                        onValueChange = onDuplicateName,
                        label = { Text(stringResource(R.string.gunpla_section_name)) },
                        singleLine = true,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmDuplicate, enabled = !state.busy) {
                    Text(stringResource(R.string.gunpla_duplicate_section))
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseDuplicate, enabled = !state.busy) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    state.renameSection?.let {
        AlertDialog(
            onDismissRequest = { if (!state.busy) onCloseRename() },
            title = { Text(stringResource(R.string.gunpla_rename_section)) },
            text = {
                OutlinedTextField(
                    value = state.renameName,
                    onValueChange = onRenameName,
                    label = { Text(stringResource(R.string.gunpla_section_name)) },
                    singleLine = true,
                    enabled = !state.busy,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onConfirmRename() }),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmRename,
                    enabled = !state.busy && state.renameName.isNotBlank(),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = onCloseRename, enabled = !state.busy) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Scaffold(
        containerColor = colors.bg,
        bottomBar = {
            // While ticking parts, "Done" stays pinned above the system bar so a
            // long runner never needs a scroll to the end to move on.
            val linking = kit != null &&
                state.tab == KitTab.Sections &&
                state.sectionStep == SectionStep.Link &&
                kit.sections.any { it.id == state.activeSectionId }
            if (linking) {
                Surface(color = colors.bg, shadowElevation = 8.dp) {
                    Button(
                        onClick = onBackToPickRunner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(stringResource(R.string.gunpla_done_pick_another))
                    }
                }
            }
        },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(kit?.name ?: stringResource(R.string.gunpla_title))
                        if (kit != null) {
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
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onToggleKeepScreenOn) {
                        Icon(
                            Icons.Default.Lightbulb,
                            contentDescription = stringResource(R.string.nav_keep_screen_on),
                            tint = if (keepScreenOn) colors.games else colors.inkSoft,
                        )
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.loading && kit == null -> LoadingBox(Modifier.padding(padding))
            kit == null -> {
                Column(Modifier.padding(padding)) {
                    if (state.error != null) ErrorText(state.error)
                }
            }
            else -> {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                ) {
                    if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                    if (state.error != null) {
                        ErrorText(state.error, Modifier.padding(horizontal = 16.dp, vertical = 4.dp))
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KitTab.entries.forEach { tab ->
                            FilterChip(
                                selected = state.tab == tab,
                                onClick = { onTab(tab) },
                                label = {
                                    Text(
                                        when (tab) {
                                            KitTab.Overview -> stringResource(R.string.gunpla_tab_overview)
                                            KitTab.Runners -> stringResource(R.string.gunpla_tab_runners)
                                            KitTab.Sections -> stringResource(R.string.gunpla_tab_sections)
                                            KitTab.Summary -> stringResource(R.string.gunpla_tab_summary)
                                        },
                                    )
                                },
                            )
                        }
                    }
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (state.tab) {
                            KitTab.Overview -> OverviewTab(
                                kit = kit,
                                busy = state.busy,
                                onStatus = onStatus,
                                onTab = onTab,
                            )
                            KitTab.Runners -> RunnersTab(
                                kit = kit,
                                state = state,
                                onToggleRunner = onToggleRunner,
                                onRunnerCode = onRunnerCode,
                                onRunnerColors = onRunnerColors,
                                onRunnerPlateCount = onRunnerPlateCount,
                                onRunnerPieceCount = onRunnerPieceCount,
                                onAddRunner = onAddRunner,
                                onUpdateRunnerPieces = onUpdateRunnerPieces,
                                onUpdateRunnerColors = onUpdateRunnerColors,
                                onSaveColor = onSaveColor,
                                onDeleteRunner = onDeleteRunner,
                                onSetPartCut = onSetPartCut,
                            )
                            KitTab.Sections -> SectionsTab(
                                kit = kit,
                                state = state,
                                onSectionName = onSectionName,
                                onAddSection = onAddSection,
                                onOpenSection = onOpenSection,
                                onBackToSections = onBackToSections,
                                onPickRunner = onPickRunner,
                                onBackToPickRunner = onBackToPickRunner,
                                onSetPartLinked = onSetPartLinked,
                                onOpenDuplicate = onOpenDuplicate,
                                onRequestDeleteSection = onRequestDeleteSection,
                                onOpenRename = onOpenRename,
                                onStartReorder = onStartReorderSections,
                                onCancelReorder = onCancelReorderSections,
                                onSaveOrder = onSaveSectionOrder,
                            )
                            KitTab.Summary -> SummaryTab(
                                blocks = summaryBlocks,
                                onSetSectionRunnerCut = onSetSectionRunnerCut,
                                onSetPartCut = onSetPartCut,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OverviewTab(
    kit: GunplaKitDetail,
    busy: Boolean,
    onStatus: (String) -> Unit,
    onTab: (KitTab) -> Unit,
) {
    val colors = CtkTheme.colors
    val percent = if (kit.partCount > 0) kit.cutCount * 100 / kit.partCount else 0
    CtkPanel(padding = CtkPanelPadding.Md) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    "$percent%",
                    style = CtkTypography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = colors.ink,
                )
                Text(
                    stringResource(
                        R.string.gunpla_sections_done,
                        kit.completeSectionCount,
                        kit.sectionCount,
                    ),
                    style = CtkTypography.bodySmall,
                    color = colors.mist,
                )
            }
            LinearProgressIndicator(
                progress = { if (kit.partCount > 0) kit.cutCount.toFloat() / kit.partCount else 0f },
                modifier = Modifier.fillMaxWidth(),
            )
            KitStatusDropdown(status = kit.status, enabled = !busy, onChange = onStatus)
            if (kit.notes.isNotBlank()) {
                Text(kit.notes, style = CtkTypography.bodyMedium, color = colors.inkSoft)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onTab(KitTab.Runners) }) {
                    Text("${stringResource(R.string.gunpla_tab_runners)} (${kit.runners.size})")
                }
                TextButton(onClick = { onTab(KitTab.Sections) }) {
                    Text("${stringResource(R.string.gunpla_tab_sections)} (${kit.sections.size})")
                }
                TextButton(onClick = { onTab(KitTab.Summary) }) {
                    Text(stringResource(R.string.gunpla_tab_summary))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KitStatusDropdown(
    status: String,
    enabled: Boolean,
    onChange: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
    ) {
        OutlinedTextField(
            value = stringResource(gunplaStatusLabel(status)),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            enabled = enabled,
            label = { Text(stringResource(R.string.gunpla_status)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            GunplaKitStatus.all.forEach { value ->
                DropdownMenuItem(
                    text = { Text(stringResource(gunplaStatusLabel(value))) },
                    onClick = {
                        expanded = false
                        onChange(value)
                    },
                )
            }
        }
    }
}

@Composable
private fun RunnersTab(
    kit: GunplaKitDetail,
    state: GunplaKitUiState,
    onToggleRunner: (Int) -> Unit,
    onRunnerCode: (String) -> Unit,
    onRunnerColors: (String) -> Unit,
    onRunnerPlateCount: (String) -> Unit,
    onRunnerPieceCount: (String) -> Unit,
    onAddRunner: () -> Unit,
    onUpdateRunnerPieces: (Int, String) -> Unit,
    onUpdateRunnerColors: (Int, String) -> Unit,
    onSaveColor: (String, String) -> Unit,
    onDeleteRunner: (Int) -> Unit,
    onSetPartCut: (Int, Boolean) -> Unit,
) {
    val colors = CtkTheme.colors
    var showAdd by remember { mutableStateOf(false) }
    var showDone by rememberSaveable { mutableStateOf(false) }
    // Set once the user taps Add, so empty required fields only show their error after a submit.
    var submitted by remember(showAdd) { mutableStateOf(false) }
    val codeFocus = remember { FocusRequester() }
    val plateFocus = remember { FocusRequester() }
    val codeInvalid = submitted && state.runnerCode.trim().isEmpty()
    val plateInvalid = submitted && (state.runnerPlateCount.toIntOrNull() ?: 0) < 1

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { if (!state.busy) showAdd = false },
            title = { Text(stringResource(R.string.gunpla_add_runner)) },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.runnerCode,
                        onValueChange = onRunnerCode,
                        label = { Text(stringResource(R.string.gunpla_runner_code)) },
                        singleLine = true,
                        enabled = !state.busy,
                        isError = codeInvalid,
                        supportingText = if (codeInvalid) {
                            { Text(stringResource(R.string.gunpla_enter_runner_code)) }
                        } else {
                            null
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(codeFocus),
                    )
                    RunnerColorPicker(
                        value = state.runnerColors,
                        enabled = !state.busy,
                        onValueChange = onRunnerColors,
                        savedColors = state.savedColors,
                        presetUsage = state.presetUsage,
                        onSaveColor = onSaveColor,
                    )
                    OutlinedTextField(
                        value = state.runnerPlateCount,
                        onValueChange = { onRunnerPlateCount(it.filter(Char::isDigit)) },
                        label = { Text(stringResource(R.string.gunpla_plate_count)) },
                        singleLine = true,
                        enabled = !state.busy,
                        isError = plateInvalid,
                        supportingText = if (plateInvalid) {
                            { Text(stringResource(R.string.gunpla_enter_plate_count)) }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(plateFocus),
                    )
                    OutlinedTextField(
                        value = state.runnerPieceCount,
                        onValueChange = { onRunnerPieceCount(it.filter(Char::isDigit)) },
                        label = { Text(stringResource(R.string.gunpla_piece_count)) },
                        singleLine = true,
                        enabled = !state.busy,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        submitted = true
                        val noCode = state.runnerCode.trim().isEmpty()
                        val noPlates = (state.runnerPlateCount.toIntOrNull() ?: 0) < 1
                        when {
                            // Focus the first required field that is still empty.
                            noCode -> codeFocus.requestFocus()
                            noPlates -> plateFocus.requestFocus()
                            else -> {
                                onAddRunner()
                                showAdd = false
                            }
                        }
                    },
                    enabled = !state.busy,
                ) {
                    Text(stringResource(R.string.action_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }, enabled = !state.busy) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    Text(stringResource(R.string.gunpla_runners_hint), style = CtkTypography.bodyMedium, color = colors.mist)
    Button(
        onClick = { showAdd = true },
        enabled = !state.busy,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Default.Add, contentDescription = null)
        Text(stringResource(R.string.gunpla_add_runner), Modifier.padding(start = 4.dp))
    }
    val partsByRunner = kit.parts.groupBy { it.runnerId }
    var showDone by rememberSaveable { mutableStateOf(false) }
    DoneSplit(
        items = kit.runners,
        isDone = { runner -> partsByRunner[runner.id].orEmpty().let { it.isNotEmpty() && it.all(GunplaPart::isCut) } },
        doneExpanded = showDone,
        onToggleDone = { showDone = !showDone },
    ) { runner ->
        RunnerCard(
            runner = runner,
            parts = partsByRunner[runner.id].orEmpty(),
            expanded = state.expandedRunnerId == runner.id,
            busy = state.busy,
            onToggle = { onToggleRunner(runner.id) },
            onUpdatePieces = { onUpdateRunnerPieces(runner.id, it) },
            onUpdateColors = { onUpdateRunnerColors(runner.id, it) },
            savedColors = state.savedColors,
            presetUsage = state.presetUsage,
            onSaveColor = onSaveColor,
            onDelete = { onDeleteRunner(runner.id) },
            onSetPartCut = onSetPartCut,
        )
    }
    if (kit.runners.isEmpty()) {
        Text(stringResource(R.string.gunpla_runners_empty), color = colors.mist, style = CtkTypography.bodyMedium)
    }
}

@Composable
private fun RunnerCard(
    runner: GunplaRunner,
    parts: List<GunplaPart>,
    expanded: Boolean,
    busy: Boolean,
    onToggle: () -> Unit,
    onUpdatePieces: (String) -> Unit,
    onUpdateColors: (String) -> Unit,
    savedColors: List<GunplaSavedColor>,
    presetUsage: Map<String, Int>,
    onSaveColor: (String, String) -> Unit,
    onDelete: () -> Unit,
    onSetPartCut: (Int, Boolean) -> Unit,
) {
    val colors = CtkTheme.colors
    var pieceDraft by remember(runner.id, runner.pieceCountEstimate) {
        mutableStateOf(runner.pieceCountEstimate.toString())
    }
    var colorDraft by remember(runner.id, runner.colors) { mutableStateOf(runner.colors) }
    CtkPanel(padding = CtkPanelPadding.Md) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    val cut = parts.count { it.isCut }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    if (parts.isNotEmpty() && cut == parts.size) DoneIcon()
                    Text(
                        if (runner.plateCount <= 1) runner.code
                        else stringResource(R.string.gunpla_runner_with_plates, runner.code, runner.plateCount),
                        fontWeight = FontWeight.Bold,
                        color = colors.ink,
                    )
                    }
                    Text(
                        stringResource(R.string.gunpla_runner_part_stats, runner.partCount, runner.linkedCount),
                        style = CtkTypography.bodySmall,
                        color = colors.mist,
                    )
                    if (parts.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { cut.toFloat() / parts.size },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        )
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                )
            }
            if (expanded) {
                RunnerColorPicker(
                    value = colorDraft,
                    enabled = !busy,
                    onValueChange = { colorDraft = it },
                    savedColors = savedColors,
                    presetUsage = presetUsage,
                    onSaveColor = onSaveColor,
                )
                Button(
                    onClick = { onUpdateColors(colorDraft) },
                    enabled = !busy && colorDraft != runner.colors,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_save))
                }
                OutlinedTextField(
                    value = pieceDraft,
                    onValueChange = { pieceDraft = it.filter(Char::isDigit) },
                    label = { Text(stringResource(R.string.gunpla_piece_count)) },
                    singleLine = true,
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onUpdatePieces(pieceDraft) },
                    enabled = !busy && pieceDraft != runner.pieceCountEstimate.toString(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.action_save))
                }
                parts.forEach { part ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = part.isCut,
                            onCheckedChange = { onSetPartCut(part.id, it) },
                        )
                        Column {
                            Text(part.label, color = colors.ink)
                            if (part.sectionNames.isNotEmpty()) {
                                Text(
                                    part.sectionNames.joinToString(", "),
                                    style = CtkTypography.bodySmall,
                                    color = colors.mist,
                                )
                            }
                        }
                    }
                }
                Button(
                    onClick = onDelete,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null)
                    Text(stringResource(R.string.action_delete), Modifier.padding(start = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionsTab(
    kit: GunplaKitDetail,
    state: GunplaKitUiState,
    onSectionName: (String) -> Unit,
    onAddSection: () -> Unit,
    onOpenSection: (Int) -> Unit,
    onBackToSections: () -> Unit,
    onPickRunner: (Int) -> Unit,
    onBackToPickRunner: () -> Unit,
    onSetPartLinked: (Int, Boolean) -> Unit,
    onOpenDuplicate: (GunplaSection) -> Unit,
    onRequestDeleteSection: (GunplaSection) -> Unit,
    onOpenRename: (GunplaSection) -> Unit,
    onStartReorder: () -> Unit,
    onCancelReorder: () -> Unit,
    onSaveOrder: (List<Int>) -> Unit,
) {
    val colors = CtkTheme.colors
    val active = kit.sections.find { it.id == state.activeSectionId }
    var showAdd by remember { mutableStateOf(false) }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { if (!state.busy) showAdd = false },
            title = { Text(stringResource(R.string.gunpla_add_section)) },
            text = {
                OutlinedTextField(
                    value = state.sectionName,
                    onValueChange = onSectionName,
                    label = { Text(stringResource(R.string.gunpla_section_name)) },
                    singleLine = true,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val canSubmit = state.sectionName.trim().isNotEmpty()
                        onAddSection()
                        if (canSubmit) showAdd = false
                    },
                    enabled = !state.busy,
                ) {
                    Text(stringResource(R.string.action_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAdd = false }, enabled = !state.busy) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }

    when (state.sectionStep) {
        SectionStep.List -> if (state.reorderingSections) {
            SectionReorderList(
                sections = kit.sections,
                busy = state.busy,
                onCancel = onCancelReorder,
                onSave = onSaveOrder,
            )
        } else {
            Text(stringResource(R.string.gunpla_sections_hint), color = colors.mist, style = CtkTypography.bodyMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showAdd = true },
                    enabled = !state.busy,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text(stringResource(R.string.gunpla_add_section), Modifier.padding(start = 4.dp))
                }
                if (kit.sections.size > 1) {
                    OutlinedButton(onClick = onStartReorder, enabled = !state.busy) {
                        Icon(Icons.Default.SwapVert, contentDescription = null)
                        Text(stringResource(R.string.gunpla_reorder_sections), Modifier.padding(start = 4.dp))
                    }
                }
            }
            DoneSplit(
                items = kit.sections,
                isDone = { it.isComplete },
                doneExpanded = showDone,
                onToggleDone = { showDone = !showDone },
            ) { section ->
                CtkPanel(padding = CtkPanelPadding.Md) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(
                            Modifier
                                .weight(1f)
                                .clickable { onOpenSection(section.id) },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (section.isComplete) DoneIcon()
                                Text(section.name, fontWeight = FontWeight.Bold, color = colors.ink)
                            }
                            Text(
                                stringResource(
                                    R.string.gunpla_section_meta,
                                    section.partCount,
                                    if (section.runnerCodes.isEmpty()) {
                                        stringResource(R.string.gunpla_no_runners_linked)
                                    } else {
                                        section.runnerCodes.joinToString(", ")
                                    },
                                ),
                                style = CtkTypography.bodySmall,
                                color = colors.mist,
                            )
                            if (section.partCount > 0) {
                                LinearProgressIndicator(
                                    progress = { section.cutCount.toFloat() / section.partCount },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                )
                            }
                        }
                        IconButton(onClick = { onOpenDuplicate(section) }, enabled = !state.busy) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.gunpla_duplicate_section),
                            )
                        }
                    }
                }
            }
        }
        SectionStep.PickRunner -> if (active != null) {
            TextButton(onClick = onBackToSections) {
                Text("← ${stringResource(R.string.gunpla_back_to_sections)}")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(active.name, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = colors.ink)
                IconButton(onClick = { onOpenRename(active) }, enabled = !state.busy) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.gunpla_rename_section),
                    )
                }
                IconButton(onClick = { onOpenDuplicate(active) }, enabled = !state.busy) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                }
                IconButton(onClick = { onRequestDeleteSection(active) }, enabled = !state.busy) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = colors.watchlist)
                }
            }
            Text(stringResource(R.string.gunpla_choose_runner_hint), color = colors.mist)
            if (kit.runners.isEmpty()) {
                Text(stringResource(R.string.gunpla_need_runners_first), color = colors.mist)
            }
            kit.runners.forEach { runner ->
                CtkPanel(padding = CtkPanelPadding.Md) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPickRunner(runner.id) },
                    ) {
                        Text(
                            if (runner.plateCount <= 1) runner.code
                            else stringResource(R.string.gunpla_runner_with_plates, runner.code, runner.plateCount),
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                        )
                        Text(
                            stringResource(R.string.gunpla_runner_part_stats, runner.partCount, runner.linkedCount),
                            style = CtkTypography.bodySmall,
                            color = colors.mist,
                        )
                    }
                }
            }
        }
        SectionStep.Link -> if (active != null) {
            val linkRunner = kit.runners.find { it.id == state.linkRunnerId }
            TextButton(onClick = onBackToPickRunner) {
                Text("← ${stringResource(R.string.gunpla_choose_runner)}")
            }
            Text(
                "${active.name} · ${linkRunner?.code.orEmpty()}",
                fontWeight = FontWeight.Bold,
                color = colors.ink,
            )
            val linkParts = kit.parts
                .filter { it.runnerId == state.linkRunnerId }
                .sortedWith(gunplaPartOrder)
            linkParts.forEach { part ->
                val linked = part.sectionIds.contains(active.id)
                val otherNames = part.sectionIds
                    .mapIndexedNotNull { index, id ->
                        if (id != active.id) part.sectionNames.getOrNull(index) else null
                    }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = linked,
                        onCheckedChange = { onSetPartLinked(part.id, it) },
                    )
                    Column {
                        Text(part.label, color = colors.ink)
                        if (otherNames.isNotEmpty()) {
                            Text(
                                otherNames.joinToString(", "),
                                style = CtkTypography.bodySmall,
                                color = colors.mist,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummaryTab(
    blocks: List<SummarySectionBlock>,
    onSetSectionRunnerCut: (Int, Int, Boolean) -> Unit,
    onSetPartCut: (Int, Boolean) -> Unit,
) {
    val colors = CtkTheme.colors
    var viewingId by remember { mutableStateOf<Int?>(null) }
    val viewing = blocks.find { it.section.id == viewingId }

    viewing?.let { block ->
        AlertDialog(
            onDismissRequest = { viewingId = null },
            title = { Text(block.section.name) },
            text = {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummarySectionBody(
                        block = block,
                        onSetSectionRunnerCut = onSetSectionRunnerCut,
                        onSetPartCut = onSetPartCut,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewingId = null }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }

    var showDone by rememberSaveable { mutableStateOf(false) }

    Text(stringResource(R.string.gunpla_summary_hint), color = colors.mist, style = CtkTypography.bodyMedium)
    DoneSplit(
        items = blocks,
        isDone = { it.section.isComplete },
        doneExpanded = showDone,
        onToggleDone = { showDone = !showDone },
        allDoneText = stringResource(R.string.gunpla_summary_all_done),
    ) { block ->
        val section = block.section
        CtkPanel(padding = CtkPanelPadding.Md) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (section.isComplete) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = SummaryDoneColor,
                                modifier = Modifier.padding(end = 4.dp).size(18.dp),
                            )
                        }
                        Text(section.name, fontWeight = FontWeight.Bold, color = colors.ink)
                    }
                    if (section.partCount > 0) {
                        Text(
                            if (section.isComplete) stringResource(R.string.gunpla_summary_done)
                            else stringResource(R.string.gunpla_summary_cut_count, section.cutCount, section.partCount),
                            fontWeight = FontWeight.SemiBold,
                            style = CtkTypography.bodySmall,
                            color = if (section.isComplete) SummaryDoneColor else colors.ink,
                        )
                        LinearProgressIndicator(
                            progress = { section.cutCount.toFloat() / section.partCount },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        if (block.runners.isEmpty()) {
                            stringResource(R.string.gunpla_summary_empty_section)
                        } else {
                            stringResource(
                                R.string.gunpla_section_meta,
                                block.runners.sumOf { it.parts.size },
                                block.runners.joinToString(", ") { it.code },
                            )
                        },
                        style = CtkTypography.bodySmall,
                        color = colors.mist,
                    )
                }
                TextButton(onClick = { viewingId = block.section.id }) {
                    Text(stringResource(R.string.action_view))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SummarySectionBody(
    block: SummarySectionBlock,
    onSetSectionRunnerCut: (Int, Int, Boolean) -> Unit,
    onSetPartCut: (Int, Boolean) -> Unit,
) {
    val colors = CtkTheme.colors
    if (block.runners.isEmpty()) {
        Text(stringResource(R.string.gunpla_summary_empty_section), color = colors.mist)
        return
    }
    block.runners.forEach { runner ->
        val runnerCut = runner.parts.count { it.isCut }
        Row(verticalAlignment = Alignment.Top) {
            Checkbox(
                checked = runner.allCut,
                onCheckedChange = {
                    onSetSectionRunnerCut(block.section.id, runner.runnerId, it)
                },
            )
            Column {
                Text(
                    if (runner.plateCount <= 1) runner.code
                    else stringResource(
                        R.string.gunpla_runner_with_plates,
                        runner.code,
                        runner.plateCount,
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.ink,
                )
                Text(
                    if (runner.allCut) stringResource(R.string.gunpla_summary_done)
                    else stringResource(R.string.gunpla_summary_cut_count, runnerCut, runner.parts.size),
                    style = CtkTypography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (runner.allCut) SummaryDoneColor else colors.mist,
                )
                if (runner.colors.isNotBlank()) {
                    RunnerColorDots(runner.colors)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    runner.parts.forEach { part ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = part.isCut,
                                onCheckedChange = { onSetPartCut(part.id, it) },
                            )
                            // Cut numbers are struck through and muted so what is
                            // left to cut stands out at a glance.
                            Text(
                                part.partNumber,
                                color = if (part.isCut) colors.mist else colors.ink,
                                style = CtkTypography.bodySmall,
                                textDecoration = if (part.isCut) TextDecoration.LineThrough else null,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Green for "every part cut", matching the web Summary tab. */
private val SummaryDoneColor = Color(0xFF1F9D63)

/**
 * Reorder mode for the section list: drag a card by its handle, or tap ▲/▼.
 * The order stays local until Save, so one request writes the whole list.
 */
@Composable
private fun SectionReorderList(
    sections: List<GunplaSection>,
    busy: Boolean,
    onCancel: () -> Unit,
    onSave: (List<Int>) -> Unit,
) {
    val colors = CtkTheme.colors
    // A section added or removed elsewhere resets the draft to the server order.
    val orderState = rememberSaveable(sections.map { it.id }.sorted()) {
        mutableStateOf(sections.map { it.id })
    }
    var order by orderState
    val byId = sections.associateBy { it.id }
    val heights = remember { mutableStateMapOf<Int, Int>() }
    var draggingId by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val gapPx = with(LocalDensity.current) { 8.dp.toPx() }

    fun move(from: Int, to: Int) {
        if (from == to || from !in order.indices || to !in order.indices) return
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onCancel, enabled = !busy) {
            Text(stringResource(R.string.action_cancel))
        }
        Text(
            stringResource(R.string.gunpla_reorder_sections),
            Modifier.weight(1f),
            fontWeight = FontWeight.Bold,
            color = colors.ink,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = { onSave(order) }, enabled = !busy) {
            Text(stringResource(R.string.action_save))
        }
    }
    Text(stringResource(R.string.gunpla_reorder_hint), color = colors.mist, style = CtkTypography.bodyMedium)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        order.forEachIndexed { index, id ->
            val section = byId[id] ?: return@forEachIndexed
            key(id) {
                val dragging = draggingId == id
                CtkPanel(
                    padding = CtkPanelPadding.Sm,
                    modifier = Modifier
                        .zIndex(if (dragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (dragging) dragOffset else 0f
                            shadowElevation = if (dragging) 12f else 0f
                        }
                        .onSizeChanged { heights[id] = it.height },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.DragHandle,
                            contentDescription = stringResource(R.string.gunpla_reorder_drag, section.name),
                            tint = if (dragging) colors.games else colors.inkSoft,
                            modifier = Modifier
                                .size(40.dp)
                                .padding(8.dp)
                                .pointerInput(id, orderState) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingId = id
                                            dragOffset = 0f
                                        },
                                        onDragEnd = {
                                            draggingId = null
                                            dragOffset = 0f
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            // Swap with a neighbour once the card passes half of it.
                                            val at = order.indexOf(id)
                                            if (dragOffset > 0 && at < order.lastIndex) {
                                                val step = (heights[order[at + 1]] ?: 0) + gapPx
                                                if (dragOffset > step / 2) {
                                                    move(at, at + 1)
                                                    dragOffset -= step
                                                }
                                            } else if (dragOffset < 0 && at > 0) {
                                                val step = (heights[order[at - 1]] ?: 0) + gapPx
                                                if (-dragOffset > step / 2) {
                                                    move(at, at - 1)
                                                    dragOffset += step
                                                }
                                            }
                                        },
                                    )
                                },
                        )
                        Text(
                            section.name,
                            Modifier.weight(1f),
                            fontWeight = FontWeight.Bold,
                            color = colors.ink,
                        )
                        IconButton(onClick = { move(index, index - 1) }, enabled = !busy && index > 0) {
                            Icon(
                                Icons.Default.KeyboardArrowUp,
                                contentDescription = stringResource(R.string.gunpla_move_up, section.name),
                            )
                        }
                        IconButton(
                            onClick = { move(index, index + 1) },
                            enabled = !busy && index < order.lastIndex,
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.gunpla_move_down, section.name),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DoneIcon() {
    Icon(
        Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = SummaryDoneColor,
        modifier = Modifier.padding(end = 4.dp).size(18.dp),
    )
}

/**
 * Lists unfinished items first, then a collapsible "done" group,
 * the way the build summary splits fully cut sections.
 */
@Composable
private fun <T> DoneSplit(
    items: List<T>,
    isDone: (T) -> Boolean,
    doneExpanded: Boolean,
    onToggleDone: () -> Unit,
    allDoneText: String? = null,
    item: @Composable (T) -> Unit,
) {
    if (items.isEmpty()) return
    val colors = CtkTheme.colors
    val (done, open) = items.partition(isDone)
    Text(
        stringResource(R.string.gunpla_group_open, open.size),
        fontWeight = FontWeight.Bold,
        color = colors.inkSoft,
        style = CtkTypography.bodyMedium,
    )
    if (open.isEmpty() && allDoneText != null) {
        Text(allDoneText, color = colors.mist)
    }
    open.forEach { item(it) }
    if (done.isNotEmpty()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleDone)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.gunpla_group_done, done.size),
                Modifier.weight(1f),
                fontWeight = FontWeight.Bold,
                color = colors.inkSoft,
                style = CtkTypography.bodyMedium,
            )
            Text(
                stringResource(if (doneExpanded) R.string.gunpla_group_hide else R.string.gunpla_group_show),
                color = colors.ink,
                style = CtkTypography.bodySmall,
            )
            Icon(
                if (doneExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
            )
        }
        if (doneExpanded) done.forEach { item(it) }
    }
}
