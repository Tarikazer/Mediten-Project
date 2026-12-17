package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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

class MeditenViewModel(application: Application) : AndroidViewModel(application) {
    private val database = MeditenDatabase.getInstance(application)
    private val repository = MeditenRepository(database)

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

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _pdfPreview = MutableStateFlow<PdfPreviewState?>(null)
    val pdfPreview: StateFlow<PdfPreviewState?> = _pdfPreview.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportPreview?>(null)
    val importPreview: StateFlow<ImportPreview?> = _importPreview.asStateFlow()

    init {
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

    fun upsertPlanning(planning: Planning, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.upsertPlanning(planning)
            _snackbarMessage.value = "Planning enregistré"
            onDone()
        }
    }

    fun deletePlanning(planningId: String) {
        viewModelScope.launch {
            repository.deletePlanning(planningId)
            _snackbarMessage.value = "Planning supprimé"
        }
    }

    fun saveNewBons(drafts: List<Bon>, onSaved: (List<Bon>) -> Unit) {
        viewModelScope.launch {
            val saved = repository.saveNewBons(drafts)
            val msg = if (saved.size == 1) {
                "Bon N° ${saved.first().id} enregistré"
            } else {
                "${saved.size} bons enregistrés (${saved.first().id} → ${saved.last().id})"
            }
            _snackbarMessage.value = msg
            onSaved(saved)
        }
    }

    fun updateBon(bon: Bon, onSaved: () -> Unit) {
        viewModelScope.launch {
            repository.updateBon(bon)
            _snackbarMessage.value = "Bon N° ${bon.id} mis à jour"
            onSaved()
        }
    }

    fun deleteBon(id: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteBon(id)
            _snackbarMessage.value = "Bon N° $id supprimé"
            onDone()
        }
    }

    fun previewSingleBonPdf(context: Context, bon: Bon) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val file = MeditenPdfGenerator.generateSingleBonPdf(context, bon)
                    val pages = MeditenPdfGenerator.renderPdfThumbnails(file)
                    PdfPreviewState(
                        file = file,
                        fileName = "${bon.id}.pdf",
                        title = "Rapport N° ${bon.id}",
                        pages = pages
                    )
                }
            }
            result.onSuccess { _pdfPreview.value = it }
                .onFailure { _snackbarMessage.value = "Erreur PDF : ${it.message}" }
        }
    }

    fun previewMultiBonsPdf(context: Context, selectedBons: List<Bon>) {
        if (selectedBons.isEmpty()) return
        val sorted = selectedBons.sortedBy { it.id.toIntOrNull() ?: Int.MAX_VALUE }
        val fileName = if (sorted.size == 1) {
            "${sorted.first().id}.pdf"
        } else {
            "Mediten_Bons_${sorted.first().id}_${sorted.last().id}.pdf"
        }
        val title = if (sorted.size == 1) {
            "Rapport N° ${sorted.first().id}"
        } else {
            "${sorted.size} rapports (${sorted.first().id} – ${sorted.last().id})"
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

    fun shareBonDirectly(context: Context, bon: Bon) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    MeditenPdfGenerator.generateSingleBonPdf(context, bon)
                }
            }
            result.onSuccess { file ->
                PdfStorageHelper.sharePdf(context, file, "Rapport S.A.V N° ${bon.id}")
            }.onFailure {
                _snackbarMessage.value = "Erreur lors du partage : ${it.message}"
            }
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

    fun updateDefaultTech(tech: String) {
        viewModelScope.launch {
            repository.setDefaultTech(tech)
            _snackbarMessage.value = "Technicien par défaut enregistré"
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
}
