package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.BonKind
import com.example.domain.model.PlanningDevice
import com.example.pdf.PdfStorageHelper
import com.example.ui.MeditenViewModel
import com.example.ui.PdfPreviewState
import com.example.ui.components.MeditenWebHeader
import com.example.ui.components.PdfPreviewDialog
import com.example.ui.components.WebTab
import com.example.ui.screens.BonFormScreen
import com.example.ui.screens.BonFormSeed
import com.example.ui.screens.BonsScreen
import com.example.ui.screens.PlanningScreen
import com.example.ui.theme.MeditenSavTheme
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MeditenSavTheme {
                MeditenSavApp()
            }
        }
    }
}

@Composable
fun MeditenSavApp(viewModel: MeditenViewModel = viewModel()) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val bons by viewModel.bons.collectAsStateWithLifecycle()
    val plannings by viewModel.plannings.collectAsStateWithLifecycle()
    val lastUsedTech by viewModel.lastUsedTech.collectAsStateWithLifecycle()
    val nextBonNumber by viewModel.nextBonNumber.collectAsStateWithLifecycle()
    val highestBonNumber by viewModel.highestExistingBonNumber.collectAsStateWithLifecycle()
    val serialIndex by viewModel.serialIndex.collectAsStateWithLifecycle()
    val visitStatuses by viewModel.visitStatusesByPlanning.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val previousGroups by viewModel.previousInterventionGroups.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pdfPreview by viewModel.pdfPreview.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(WebTab.PLANNING) }
    var activeFormSeed by remember { mutableStateOf<BonFormSeed?>(null) }
    var pendingSafPdf by remember { mutableStateOf<PdfPreviewState?>(null) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()
                }
                if (text != null) {
                    viewModel.parseImportJson(text)
                } else {
                    viewModel.showMessage("Impossible de lire le fichier sélectionné.")
                }
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.buildBackupJson()
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                            it.write(json)
                        }
                    }.isSuccess
                }
                viewModel.showMessage(
                    if (ok) "Sauvegarde JSON exportée" else "Erreur lors de l'exportation"
                )
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val csvBytes = withContext(Dispatchers.Default) {
                    viewModel.buildRegisterCsv()
                }
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csvBytes)
                        }
                    }.isSuccess
                }
                viewModel.showMessage(
                    if (ok) "Registre CSV exporté" else "Erreur lors de l'export CSV"
                )
            }
        }
    }

    val savePdfSafLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val pdfState = pendingSafPdf
        pendingSafPdf = null
        if (uri != null && pdfState != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    PdfStorageHelper.copyPdfToUri(context, pdfState.file, uri)
                }
                res.onSuccess { viewModel.showMessage("PDF enregistré : ${pdfState.fileName}") }
                    .onFailure { viewModel.showMessage("Erreur : ${it.message}") }
            }
        }
    }

    fun openBlankIntervention() {
        val today = DateUtils.todayIso()
        activeFormSeed = BonFormSeed(
            existingBon = null,
            kind = BonKind.PREVENTIF,
            flags = listOf("SC", "TT"),
            debut = today,
            fin = today,
            tech = lastUsedTech
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            MeditenWebHeader(
                selectedTab = currentTab,
                onSelectTab = { tab ->
                    currentTab = tab
                    activeFormSeed = null
                },
                onNewIntervention = { openBlankIntervention() }
            )

            val formSeed = activeFormSeed
            if (formSeed != null) {
                BonFormScreen(
                    seed = formSeed,
                    nextBonNumber = nextBonNumber,
                    serialIndex = serialIndex,
                    templates = templates,
                    previousGroups = previousGroups,
                    onSaveNew = { drafts, onSaved ->
                        viewModel.saveNewBons(drafts, onSaved)
                    },
                    onUpdateExisting = { updated, onSaved ->
                        viewModel.updateBon(updated, onSaved)
                    },
                    onDeleteExisting = { target ->
                        viewModel.deleteBon(target.id) {
                            activeFormSeed = null
                            currentTab = WebTab.BONS
                        }
                    },
                    onPreviewPdf = { savedList ->
                        viewModel.previewBonsPdf(context, savedList)
                    },
                    onSaveTemplate = { tpl ->
                        viewModel.saveTemplate(tpl)
                    },
                    onDeleteTemplate = { id ->
                        viewModel.deleteTemplate(id)
                    },
                    onBack = {
                        activeFormSeed = null
                    },
                    modifier = Modifier.weight(1f)
                )
            } else {
                when (currentTab) {
                    WebTab.PLANNING -> {
                        PlanningScreen(
                            plannings = plannings,
                            visitStatusesByPlanning = visitStatuses,
                            onToggleVisitFait = { planningId, visitIdx ->
                                viewModel.toggleVisitFait(planningId, visitIdx)
                            },
                            onCreateBonsFromPlanning = { planning ->
                                val today = DateUtils.todayIso()
                                activeFormSeed = BonFormSeed(
                                    existingBon = null,
                                    kind = BonKind.PREVENTIF,
                                    flags = listOf("SC", "TT"),
                                    organisme = planning.organisme,
                                    adresse = planning.adresse,
                                    marche = planning.marche,
                                    devices = planning.devices.ifEmpty { listOf(PlanningDevice()) },
                                    debut = today,
                                    fin = today,
                                    panne = "Maintenance Preventive",
                                    resolution = "Voir Check-list :",
                                    tech = lastUsedTech
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    WebTab.BONS -> {
                        BonsScreen(
                            bons = bons,
                            nextBonNumber = nextBonNumber,
                            highestExistingBonNumber = highestBonNumber,
                            importPreview = importPreview,
                            onOpenBon = { bon ->
                                activeFormSeed = BonFormSeed(
                                    existingBon = bon,
                                    kind = bon.kind,
                                    flags = bon.flags,
                                    organisme = bon.organisme,
                                    service = bon.service,
                                    responsable = bon.responsable,
                                    adresse = bon.adresse,
                                    dateAppel = bon.dateAppel,
                                    marche = bon.marche,
                                    bc = bon.bc,
                                    devices = listOf(
                                        PlanningDevice(
                                            designation = bon.designation,
                                            marque = bon.marque,
                                            modele = bon.modele,
                                            serie = bon.serie,
                                            inv = bon.inv,
                                            service = bon.service
                                        )
                                    ),
                                    debut = bon.debut,
                                    fin = bon.fin,
                                    hDebut = bon.hDebut,
                                    hFin = bon.hFin,
                                    panne = bon.panne,
                                    resolution = bon.resolution,
                                    pieces = bon.pieces,
                                    tech = bon.tech
                                )
                            },
                            onExportCsv = {
                                exportCsvLauncher.launch("mediten-registre-${DateUtils.todayIso()}.csv")
                            },
                            onSetNextNumber = { desired, cb ->
                                viewModel.updateNextNumber(desired, cb)
                            },
                            onPickImportJson = {
                                importJsonLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            },
                            onPickExportJson = {
                                exportJsonLauncher.launch("mediten-bons-${DateUtils.todayIso()}.json")
                            },
                            onConfirmImport = { viewModel.confirmImport() },
                            onDismissImport = { viewModel.dismissImportPreview() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    pdfPreview?.let { state ->
        PdfPreviewDialog(
            state = state,
            onDismiss = { viewModel.dismissPdfPreview() },
            onSaveToDownloads = {
                viewModel.savePreviewPdfToDownloads(context) { safState ->
                    pendingSafPdf = safState
                    savePdfSafLauncher.launch(safState.fileName)
                }
            },
            onShare = {
                PdfStorageHelper.sharePdf(context, state.file, state.title)
            }
        )
    }
}
