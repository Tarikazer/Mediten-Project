package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.CsvExporter
import com.example.data.backup.InterventionTemplate
import com.example.data.backup.TemplateStore
import com.example.data.local.MeditenDatabase
import com.example.data.repository.MeditenRepository
import com.example.domain.DomainLogic
import com.example.domain.model.Bon
import com.example.domain.model.CounterState
import com.example.domain.model.ImportPreview
import com.example.domain.model.Planning
import com.example.domain.model.PlanningDevice
import com.example.domain.model.VisitComputedStatus
import com.example.domain.model.formatBonId
import com.example.domain.model.normalizeSerial
import com.example.pdf.MeditenPdfGenerator
import com.example.pdf.PdfStorageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class PdfPreviewState(
    val file: File,
    val fileName: String,
    val title: String,
    val pages: List<Bitmap>,
    val isLoading: Boolean = false
)

data class PreviousInterventionGroup(
    val key: String,
    val label: String,
    val sampleBon: Bon,
    val devices: List<PlanningDevice>
)

class MeditenViewModel(application: Application) : AndroidViewModel(application) {
    private val database = MeditenDatabase.getInstance(application)
    private val repository = MeditenRepository(database)
    private val templateStore = TemplateStore(application)

    val bons: StateFlow<List<Bon>> = repository.bons.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val plannings: StateFlow<List<Planning>> = repository.plannings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val counter: StateFlow<CounterState> = repository.counter.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = CounterState()
    )

    val lastUsedTech: StateFlow<String> = combine(bons, counter) { bonList, counterState ->
        bonList.firstOrNull { it.tech.isNotBlank() }?.tech ?: counterState.lastTech
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ""
    )

    val nextBonNumber: StateFlow<Int> = combine(bons, counter) { bonList, counterState ->
        val maxExisting = bonList.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0
        maxOf(counterState.last, maxExisting) + 1
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 1
    )

    val highestExistingBonNumber: StateFlow<Int> = bons.combine(counter) { bonList, _ ->
        bonList.mapNotNull { it.id.toIntOrNull() }.maxOrNull() ?: 0
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val serialIndex: StateFlow<Map<String, PlanningDevice>> =
        combine(bons, plannings) { bonList, planningList ->
            DomainLogic.buildSerialIndex(bonList, planningList)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val visitStatusesByPlanning: StateFlow<Map<String, List<VisitComputedStatus>>> =
        combine(plannings, bons) { planningList, bonList ->
            planningList.associate { planning ->
                planning.id to DomainLogic.computeVisitStatuses(planning, bonList)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    val previousInterventionGroups: StateFlow<List<PreviousInterventionGroup>> =
        bons.combine(counter) { bonList, _ ->
            bonList
                .filter { it.organisme.isNotBlank() }
                .groupBy {
                    "${it.organisme.trim().uppercase()}|${it.marche.trim().uppercase()}"
                }
                .map { (key, groupBons) ->
                    val newest = groupBons.first()
                    val seenKeys = mutableSetOf<String>()
                    val uniqueDevices = mutableListOf<PlanningDevice>()
                    for (b in groupBons) {
                        val devKey = normalizeSerial(b.serie).ifEmpty {
                            "${b.designation.trim().lowercase()}|${b.modele.trim().lowercase()}|${b.inv.trim().lowercase()}"
                        }
                        if (devKey.isNotEmpty() && seenKeys.add(devKey)) {
                            uniqueDevices.add(
                                PlanningDevice(
                                    designation = b.designation,
                                    marque = b.marque,
                                    modele = b.modele,
                                    serie = b.serie,
                                    inv = b.inv,
                                    service = b.service
                                )
                            )
                        }
                    }
                    if (uniqueDevices.isEmpty()) {
                        uniqueDevices.add(
                            PlanningDevice(
                                designation = newest.designation,
                                marque = newest.marque,
                                modele = newest.modele,
                                serie = newest.serie,
                                inv = newest.inv,
                                service = newest.service
                            )
                        )
                    }
                    val marchePart = newest.marche.trim().takeIf { it.isNotEmpty() }
                    val countPart = if (uniqueDevices.size <= 1) "1 appareil" else "${uniqueDevices.size} appareils"
                    val label = listOfNotNull(newest.organisme.trim(), marchePart, countPart).joinToString(" · ")
                    PreviousInterventionGroup(
                        key = key,
                        label = label,
                        sampleBon = newest,
                        devices = uniqueDevices
                    )
                }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _templates = MutableStateFlow<List<InterventionTemplate>>(emptyList())
    val templates: StateFlow<List<InterventionTemplate>> = _templates.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pdfPreview = MutableStateFlow<PdfPreviewState?>(null)
    val pdfPreview: StateFlow<PdfPreviewState?> = _pdfPreview.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportPreview?>(null)
    val importPreview: StateFlow<ImportPreview?> = _importPreview.asStateFlow()

    init {
        _templates.value = templateStore.loadTemplates()
        viewModelScope.launch {
            repository.ensureSeededFromAssets(getApplication())
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun toggleVisitFait(planningId: String, visitIndex: Int) {
        viewModelScope.launch {
            repository.toggleVisitFait(planningId, visitIndex)
        }
    }

    fun saveTemplate(template: InterventionTemplate) {
        val current = _templates.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == template.id }
        if (existingIdx >= 0) current[existingIdx] = template else current.add(0, template)
        _templates.value = current
        templateStore.saveTemplates(current)
        _snackbarMessage.value = "Template « ${template.name} » enregistré"
    }

    fun deleteTemplate(templateId: String) {
        val updated = _templates.value.filterNot { it.id == templateId }
        _templates.value = updated
        templateStore.saveTemplates(updated)
        _snackbarMessage.value = "Template supprimé"
    }

    fun saveNewBons(drafts: List<Bon>, onSaved: (List<Bon>) -> Unit) {
        viewModelScope.launch {
            val saved = repository.saveNewBons(drafts)
            onSaved(saved)
        }
    }

    fun updateBon(bon: Bon, onSaved: (Bon) -> Unit) {
        viewModelScope.launch {
            repository.updateBon(bon)
            onSaved(bon)
        }
    }

    fun deleteBon(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteBon(id)
            _snackbarMessage.value = "Bon N° $id supprimé"
            onDone()
        }
    }

    fun previewBonsPdf(context: Context, targetBons: List<Bon>) {
        if (targetBons.isEmpty()) return
        val sorted = targetBons.sortedBy { it.id.toIntOrNull() ?: Int.MAX_VALUE }
        val fileName = if (sorted.size == 1) {
            "${sorted.first().id}.pdf"
        } else {
            "${sorted.first().id}-${sorted.last().id}.pdf"
        }
        val title = if (sorted.size == 1) {
            "Rapport N° ${sorted.first().id}"
        } else {
            "${sorted.size} rapports (${sorted.first().id}-${sorted.last().id})"
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = MeditenPdfGenerator.generateBonsPdf(context, sorted, fileName)
                    val pages = MeditenPdfGenerator.renderPdfThumbnails(file)
                    PdfPreviewState(
                        file = file,
                        fileName = fileName,
                        title = title,
                        pages = pages
                    )
                }
            }
            result.onSuccess { _pdfPreview.value = it }
                .onFailure { _snackbarMessage.value = "Erreur PDF : ${it.message}" }
        }
    }

    fun dismissPdfPreview() {
        _pdfPreview.value?.pages?.forEach { bmp ->
            if (!bmp.isRecycled) bmp.recycle()
        }
        _pdfPreview.value = null
    }

    fun savePreviewPdfToDownloads(context: Context, onNeedSaf: (PdfPreviewState) -> Unit) {
        val state = _pdfPreview.value ?: return
        viewModelScope.launch {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val res = withContext(Dispatchers.IO) {
                    PdfStorageHelper.saveToDownloadsQPlus(context, state.file, state.fileName)
                }
                res.onSuccess { msg -> _snackbarMessage.value = msg }
                    .onFailure { err -> _snackbarMessage.value = "Erreur : ${err.message}" }
            } else {
                onNeedSaf(state)
            }
        }
    }

    fun updateNextNumber(desiredNext: Int, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.setNextNumber(desiredNext)
            res.onSuccess {
                _snackbarMessage.value = "Prochain numéro défini sur ${formatBonId(desiredNext)}"
            }
            onResult(res)
        }
    }

    fun parseImportJson(jsonText: String) {
        viewModelScope.launch {
            val res = repository.previewImport(jsonText)
            res.onSuccess { preview ->
                _importPreview.value = preview
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Fichier JSON invalide"
            }
        }
    }

    fun dismissImportPreview() {
        _importPreview.value = null
    }

    fun confirmImport() {
        val preview = _importPreview.value ?: return
        viewModelScope.launch {
            val res = repository.applyImport(preview.payload)
            _importPreview.value = null
            _snackbarMessage.value =
                "Import terminé : ${res.importedBons} bon(s) et ${res.importedPlannings} planning(s) ajouté(s)"
        }
    }

    suspend fun buildBackupJson(): String = repository.buildExportJson()

    fun buildRegisterCsv(): ByteArray = CsvExporter.buildRegisterCsvBytes(bons.value)
}
