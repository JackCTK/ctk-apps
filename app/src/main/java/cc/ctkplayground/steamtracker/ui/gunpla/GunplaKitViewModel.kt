package cc.ctkplayground.steamtracker.ui.gunpla

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cc.ctkplayground.steamtracker.R
import cc.ctkplayground.steamtracker.data.GunplaKitDetail
import cc.ctkplayground.steamtracker.data.GunplaSavedColor
import cc.ctkplayground.steamtracker.data.GunplaPart
import cc.ctkplayground.steamtracker.data.GunplaSection
import cc.ctkplayground.steamtracker.data.TrackerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KitTab { Overview, Runners, Sections, Summary }

enum class SectionStep { List, PickRunner, Link }

data class SummaryPartCheck(
    val id: Int,
    /** Part number, with the plate in brackets on a multi-plate runner: "5 (2)". */
    val partNumber: String,
    val isCut: Boolean,
)

/** Orders parts by number (numeric first), then by plate: A-5 (1), A-5 (2), A-6 (1). */
val gunplaPartOrder: Comparator<GunplaPart> = compareBy(
    { it.partNumber.toIntOrNull() ?: Int.MAX_VALUE },
    { it.partNumber },
    { it.plateIndex },
)

/** Part number as shown beside a runner code; a ×2 runner adds the plate: "5 (2)". */
fun GunplaPart.numberWithPlate(plateCount: Int): String =
    if (plateCount > 1) "$partNumber ($plateIndex)" else partNumber

data class SummaryRunnerRow(
    val runnerId: Int,
    val code: String,
    val colors: String,
    val plateCount: Int,
    val parts: List<SummaryPartCheck>,
    val allCut: Boolean,
    val someCut: Boolean,
)

data class SummarySectionBlock(
    val section: GunplaSection,
    val runners: List<SummaryRunnerRow>,
)

data class GunplaKitUiState(
    val loading: Boolean = true,
    val busy: Boolean = false,
    val error: String? = null,
    val kit: GunplaKitDetail? = null,
    val tab: KitTab = KitTab.Overview,
    val expandedRunnerId: Int? = null,
    val sectionStep: SectionStep = SectionStep.List,
    val activeSectionId: Int? = null,
    val linkRunnerId: Int? = null,
    val runnerCode: String = "",
    val runnerColors: String = "",
    val runnerPlateCount: String = "1",
    val runnerPieceCount: String = "0",
    val sectionName: String = "",
    val duplicateSection: GunplaSection? = null,
    val duplicateName: String = "",
    val deleteSection: GunplaSection? = null,
    val renameSection: GunplaSection? = null,
    val renameName: String = "",
    /** True while the section list is in reorder mode (drag or ▲▼, then save). */
    val reorderingSections: Boolean = false,
    /** Colors this account saved for runners, shown in the color picker. */
    val savedColors: List<GunplaSavedColor> = emptyList(),
    /** Runners using each preset color id, for ordering the picker's dropdown. */
    val presetUsage: Map<String, Int> = emptyMap(),
)

class GunplaKitViewModel(
    application: Application,
    private val kitId: Int,
    private val repository: TrackerRepository,
) : AndroidViewModel(application) {
    private val _state = MutableStateFlow(GunplaKitUiState())
    val state: StateFlow<GunplaKitUiState> = _state.asStateFlow()

    init {
        refresh()
        loadSavedColors()
    }

    private fun loadSavedColors() {
        viewModelScope.launch {
            try {
                val usage = repository.listGunplaColorUsage()
                _state.update {
                    it.copy(
                        savedColors = usage.colors,
                        presetUsage = usage.presetUsage.associate { item -> item.id to item.count },
                    )
                }
            } catch (_: Exception) {
                // Saved colors are optional; the picker still works with the presets.
            }
        }
    }

    /** Saves a color to the account. A name clash (409) is ignored: that color is already saved. */
    fun saveColor(name: String, hex: String) {
        viewModelScope.launch {
            try {
                val saved = repository.createGunplaSavedColor(name, hex)
                _state.update { it.copy(savedColors = it.savedColors + saved) }
            } catch (_: Exception) {
                // Not fatal: the color is still applied to the runner.
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.kit == null, error = null) }
            try {
                val kit = repository.getGunplaKit(kitId)
                _state.update { it.copy(loading = false, kit = kit) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: getApplication<Application>().getString(R.string.gunpla_load_failed),
                    )
                }
            }
        }
    }

    /** Changes the build status right away and puts the old one back if the save fails. */
    fun setStatus(status: String) {
        val current = _state.value.kit ?: return
        if (current.status == status) return
        val previous = current.status
        _state.update { it.copy(kit = current.copy(status = status), error = null) }
        viewModelScope.launch {
            try {
                val kit = repository.updateGunplaKitStatus(kitId, status)
                _state.update { it.copy(kit = kit) }
            } catch (e: Exception) {
                _state.update { s ->
                    s.copy(
                        kit = s.kit?.copy(status = previous),
                        error = e.message ?: getApplication<Application>().getString(R.string.gunpla_save_failed),
                    )
                }
            }
        }
    }

    fun setTab(tab: KitTab) {
        _state.update {
            it.copy(
                tab = tab,
                sectionStep = if (tab != KitTab.Sections) SectionStep.List else it.sectionStep,
                reorderingSections = if (tab != KitTab.Sections) false else it.reorderingSections,
            )
        }
    }

    fun toggleRunnerExpanded(runnerId: Int) {
        _state.update {
            it.copy(expandedRunnerId = if (it.expandedRunnerId == runnerId) null else runnerId)
        }
    }

    fun onRunnerCode(value: String) = _state.update { it.copy(runnerCode = value) }
    fun onRunnerColors(value: String) = _state.update { it.copy(runnerColors = value) }
    fun onRunnerPlateCount(value: String) = _state.update { it.copy(runnerPlateCount = value) }
    fun onRunnerPieceCount(value: String) = _state.update { it.copy(runnerPieceCount = value) }
    fun onSectionName(value: String) = _state.update { it.copy(sectionName = value) }
    fun onDuplicateName(value: String) = _state.update { it.copy(duplicateName = value) }

    fun addRunner() {
        val code = _state.value.runnerCode.trim()
        if (code.isEmpty()) {
            _state.update {
                it.copy(error = getApplication<Application>().getString(R.string.gunpla_enter_runner_code))
            }
            return
        }
        val plate = _state.value.runnerPlateCount.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val pieces = _state.value.runnerPieceCount.toIntOrNull()?.coerceAtLeast(0) ?: 0
        mutate(refreshColors = true) {
            repository.addGunplaRunner(
                kitId = kitId,
                code = code,
                colors = _state.value.runnerColors.trim(),
                plateCount = plate,
                pieceCountEstimate = pieces,
            )
        }
        _state.update {
            it.copy(runnerCode = "", runnerColors = "", runnerPlateCount = "1", runnerPieceCount = "0")
        }
    }

    fun updateRunnerPieceCount(runnerId: Int, value: String) {
        val n = value.toIntOrNull()?.coerceAtLeast(0) ?: return
        mutate { repository.updateGunplaRunner(runnerId, pieceCountEstimate = n) }
    }

    fun updateRunnerColors(runnerId: Int, colors: String) {
        mutate(refreshColors = true) { repository.updateGunplaRunner(runnerId, colors = colors.trim()) }
    }

    fun deleteRunner(runnerId: Int) {
        mutate {
            repository.deleteGunplaRunner(runnerId)
            repository.getGunplaKit(kitId)
        }
    }

    fun addSection() {
        val name = _state.value.sectionName.trim()
        if (name.isEmpty()) {
            _state.update {
                it.copy(error = getApplication<Application>().getString(R.string.gunpla_enter_section_name))
            }
            return
        }
        mutate {
            val kit = repository.addGunplaSection(kitId, name)
            val section = kit.sections.maxByOrNull { it.sortOrder }
            _state.update {
                it.copy(
                    sectionName = "",
                    activeSectionId = section?.id,
                    sectionStep = SectionStep.PickRunner,
                    linkRunnerId = null,
                )
            }
            kit
        }
    }

    fun openSection(sectionId: Int) {
        _state.update {
            it.copy(
                activeSectionId = sectionId,
                sectionStep = SectionStep.PickRunner,
                linkRunnerId = null,
                tab = KitTab.Sections,
            )
        }
    }

    fun backToSectionList() {
        _state.update {
            it.copy(
                sectionStep = SectionStep.List,
                activeSectionId = null,
                linkRunnerId = null,
            )
        }
    }

    fun pickRunnerForLink(runnerId: Int) {
        _state.update {
            it.copy(linkRunnerId = runnerId, sectionStep = SectionStep.Link)
        }
    }

    fun backToPickRunner() {
        _state.update {
            it.copy(sectionStep = SectionStep.PickRunner, linkRunnerId = null)
        }
    }

    fun setPartLinked(partId: Int, linked: Boolean) {
        val sectionId = _state.value.activeSectionId ?: return
        val kit = _state.value.kit ?: return
        val part = kit.parts.find { it.id == partId } ?: return
        if ((sectionId in part.sectionIds) == linked) return
        val sectionName = kit.sections.find { it.id == sectionId }?.name
        optimistic(
            apply = { current ->
                current.withParts { row ->
                    if (row.id != partId) row
                    else if (linked) row.withSection(sectionId, sectionName, true)
                    else row.withSection(sectionId, sectionName, false)
                }
            },
            request = {
                repository.updateGunplaPart(
                    partId,
                    linkSectionId = if (linked) sectionId else null,
                    unlinkSectionId = if (!linked) sectionId else null,
                )
            },
        )
    }

    fun linkAllEmpty() {
        val sectionId = _state.value.activeSectionId ?: return
        val runnerId = _state.value.linkRunnerId ?: return
        mutate { repository.linkGunplaEmptyParts(sectionId, runnerId) }
    }

    fun setPartCut(partId: Int, isCut: Boolean) {
        val part = _state.value.kit?.parts?.find { it.id == partId } ?: return
        if (part.isCut == isCut) return
        optimistic(
            apply = { kit ->
                kit.withParts { row ->
                    if (row.id == partId) row.copy(isCut = isCut) else row
                }
            },
            request = { repository.setGunplaPartCut(partId, isCut) },
        )
    }

    fun setSectionRunnerCut(sectionId: Int, runnerId: Int, isCut: Boolean) {
        val kit = _state.value.kit ?: return
        val partIds = kit.parts
            .filter { it.runnerId == runnerId && sectionId in it.sectionIds }
            .map { it.id }
            .toSet()
        if (partIds.isEmpty()) return
        if (kit.parts.filter { it.id in partIds }.all { it.isCut == isCut }) return
        optimistic(
            apply = { current ->
                current.withParts { row ->
                    if (row.id in partIds) row.copy(isCut = isCut) else row
                }
            },
            request = { repository.setGunplaSectionRunnerCut(sectionId, runnerId, isCut) },
        )
    }

    fun openDuplicate(section: GunplaSection) {
        _state.update { it.copy(duplicateSection = section, duplicateName = section.name) }
    }

    fun closeDuplicate() {
        _state.update { it.copy(duplicateSection = null, duplicateName = "") }
    }

    fun confirmDuplicate() {
        val source = _state.value.duplicateSection ?: return
        val name = _state.value.duplicateName.trim()
        if (name.isEmpty()) {
            _state.update {
                it.copy(error = getApplication<Application>().getString(R.string.gunpla_enter_section_name))
            }
            return
        }
        mutate {
            val kit = repository.duplicateGunplaSection(source.id, name)
            val created = kit.sections.maxByOrNull { it.id }
            _state.update {
                it.copy(
                    duplicateSection = null,
                    duplicateName = "",
                    activeSectionId = created?.id,
                    sectionStep = SectionStep.PickRunner,
                    linkRunnerId = null,
                    tab = KitTab.Sections,
                )
            }
            kit
        }
    }

    fun openRename(section: GunplaSection) {
        _state.update { it.copy(renameSection = section, renameName = section.name) }
    }

    fun closeRename() {
        _state.update { it.copy(renameSection = null, renameName = "") }
    }

    fun onRenameName(value: String) = _state.update { it.copy(renameName = value) }

    fun confirmRename() {
        val section = _state.value.renameSection ?: return
        val name = _state.value.renameName.trim()
        if (name.isEmpty()) {
            _state.update {
                it.copy(error = getApplication<Application>().getString(R.string.gunpla_enter_section_name))
            }
            return
        }
        if (name == section.name) {
            closeRename()
            return
        }
        mutate {
            val kit = repository.renameGunplaSection(section.id, name)
            _state.update { it.copy(renameSection = null, renameName = "") }
            kit
        }
    }

    fun startReorderSections() {
        _state.update { it.copy(reorderingSections = true, error = null) }
    }

    fun cancelReorderSections() {
        _state.update { it.copy(reorderingSections = false, error = null) }
    }

    /** Save the new order. An unchanged order just leaves reorder mode. */
    fun saveSectionOrder(sectionIds: List<Int>) {
        val kit = _state.value.kit ?: return
        if (sectionIds == kit.sections.map { it.id }) {
            cancelReorderSections()
            return
        }
        mutate {
            val updated = repository.reorderGunplaSections(kitId, sectionIds)
            _state.update { it.copy(reorderingSections = false) }
            updated
        }
    }

    fun requestDeleteSection(section: GunplaSection) {
        _state.update { it.copy(deleteSection = section) }
    }

    fun cancelDeleteSection() {
        _state.update { it.copy(deleteSection = null) }
    }

    fun confirmDeleteSection() {
        val section = _state.value.deleteSection ?: return
        mutate {
            repository.deleteGunplaSection(section.id)
            _state.update {
                it.copy(
                    deleteSection = null,
                    activeSectionId = if (it.activeSectionId == section.id) null else it.activeSectionId,
                    sectionStep = if (it.activeSectionId == section.id) SectionStep.List else it.sectionStep,
                )
            }
            repository.getGunplaKit(kitId)
        }
    }

    fun summaryBlocks(kit: GunplaKitDetail): List<SummarySectionBlock> =
        kit.sections.map { section ->
            val byRunner = linkedMapOf<Int, MutableList<GunplaPart>>()
            for (part in section.parts) {
                byRunner.getOrPut(part.runnerId) { mutableListOf() }.add(part)
            }
            val runners = byRunner.entries
                .map { (runnerId, parts) ->
                    val first = parts.first()
                    val runner = kit.runners.find { it.id == runnerId }
                    val cutCount = parts.count { it.isCut }
                    val plateCount = runner?.plateCount ?: 1
                    SummaryRunnerRow(
                        runnerId = runnerId,
                        code = first.runnerCode,
                        colors = first.runnerColors,
                        plateCount = plateCount,
                        parts = parts
                            .sortedWith(gunplaPartOrder)
                            .map { SummaryPartCheck(it.id, it.numberWithPlate(plateCount), it.isCut) },
                        allCut = parts.isNotEmpty() && cutCount == parts.size,
                        someCut = cutCount > 0 && cutCount < parts.size,
                    )
                }
                .sortedBy { it.code.lowercase() }
            SummarySectionBlock(section = section, runners = runners)
        }

    /** Paint the checkbox first, then persist. A newer tick is not overwritten by an older response. */
    private fun optimistic(
        apply: (GunplaKitDetail) -> GunplaKitDetail,
        request: suspend () -> GunplaKitDetail,
    ) {
        val previous = _state.value.kit ?: return
        val applied = apply(previous)
        if (applied == previous) return
        _state.update { it.copy(kit = applied, error = null) }
        viewModelScope.launch {
            try {
                val kit = request()
                _state.update { state ->
                    if (state.kit == applied) state.copy(kit = kit) else state
                }
            } catch (e: Exception) {
                _state.update { state ->
                    state.copy(
                        kit = if (state.kit == applied) previous else state.kit,
                        error = e.message
                            ?: getApplication<Application>().getString(R.string.gunpla_save_failed),
                    )
                }
            }
        }
    }

    private fun mutate(refreshColors: Boolean = false, block: suspend () -> GunplaKitDetail?) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            try {
                val kit = block() ?: repository.getGunplaKit(kitId)
                _state.update { it.copy(busy = false, kit = kit) }
                // Color usage changed, so the picker's most-used-first order needs fresh counts.
                if (refreshColors) loadSavedColors()
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        busy = false,
                        error = e.message ?: getApplication<Application>().getString(R.string.gunpla_save_failed),
                    )
                }
            }
        }
    }

    companion object {
        fun factory(app: Application, kitId: Int, repository: TrackerRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    GunplaKitViewModel(app, kitId, repository) as T
            }
    }
}

private fun GunplaKitDetail.withParts(transform: (GunplaPart) -> GunplaPart): GunplaKitDetail {
    val nextParts = parts.map(transform)
    val sections = sections.map { section ->
        val sectionParts = nextParts.filter { section.id in it.sectionIds }
        val cutCount = sectionParts.count { it.isCut }
        section.copy(
            parts = sectionParts,
            partCount = sectionParts.size,
            cutCount = cutCount,
            isComplete = sectionParts.isNotEmpty() && cutCount == sectionParts.size,
            runnerCodes = sectionParts.map { it.runnerCode }.filter { it.isNotBlank() }.distinct(),
        )
    }
    val runners = runners.map { runner ->
        val runnerParts = nextParts.filter { it.runnerId == runner.id }
        runner.copy(
            partCount = runnerParts.size,
            linkedCount = runnerParts.count { it.sectionIds.isNotEmpty() },
        )
    }
    return copy(
        parts = nextParts,
        sections = sections,
        runners = runners,
        partCount = nextParts.size,
        cutCount = nextParts.count { it.isCut },
        completeSectionCount = sections.count { it.isComplete },
    )
}

private fun GunplaPart.withSection(sectionId: Int, sectionName: String?, linked: Boolean): GunplaPart {
    val index = sectionIds.indexOf(sectionId)
    if (linked) {
        if (index >= 0) return this
        return copy(
            sectionIds = sectionIds + sectionId,
            sectionNames = if (sectionName != null) sectionNames + sectionName else sectionNames,
        )
    }
    if (index < 0) return this
    return copy(
        sectionIds = sectionIds.filter { it != sectionId },
        sectionNames = if (sectionIds.size == sectionNames.size) {
            sectionNames.filterIndexed { i, _ -> i != index }
        } else {
            sectionNames
        },
    )
}
