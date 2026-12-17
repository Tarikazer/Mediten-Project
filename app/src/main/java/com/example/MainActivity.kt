package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.BonKind
import com.example.domain.model.Planning
import com.example.domain.model.PlanningDevice
import com.example.pdf.PdfStorageHelper
import com.example.ui.MeditenViewModel
import com.example.ui.PdfPreviewState
import com.example.ui.components.PdfPreviewDialog
import com.example.ui.screens.BonFormScreen
import com.example.ui.screens.BonFormSeed
import com.example.ui.screens.BonsScreen
import com.example.ui.screens.PlanningFormScreen
import com.example.ui.screens.PlanningScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MeditenSavTheme
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MainTab(val label: String) {
    PLANNING("Planning"),
    BONS("Bons"),
    REGLAGES("Réglages")
}

private sealed interface SubScreen {
    data class BonEditor(val seed: BonFormSeed) : SubScreen
    data class PlanningEditor(val existing: Planning?) : SubScreen
}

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
    val counter by viewModel.counter.collectAsStateWithLifecycle()
    val nextBonNumber by viewModel.nextBonNumber.collectAsStateWithLifecycle()
    val highestBonNumber by viewModel.highestExistingBonNumber.collectAsStateWithLifecycle()
    val serialIndex by viewModel.serialIndex.collectAsStateWithLifecycle()
    val visitStatuses by viewModel.visitStatusesByPlanning.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val pdfPreview by viewModel.pdfPreview.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.PLANNING) }
    var activeSubScreen by remember { mutableStateOf<SubScreen?>(null) }
    var pendingSafPdf by remember { mutableStateOf<PdfPreviewState?>(null) }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val importLauncher = rememberLauncherForActivityResult(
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

    val exportLauncher = rememberLauncherForActivityResult(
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
                    if (ok) "Sauvegarde exportée avec succès"
                    else "Erreur lors de l'exportation"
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

    val currentSub = activeSubScreen
    if (currentSub != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (currentSub) {
                is SubScreen.BonEditor -> {
                    BonFormScreen(
                        seed = currentSub.seed,
                        nextBonNumber = nextBonNumber,
                        serialIndex = serialIndex,
                        onSaveNew = { drafts ->
                            viewModel.saveNewBons(drafts) { saved ->
                                activeSubScreen = null
                                currentTab = MainTab.BONS
                                if (saved.size == 1) {
                                    viewModel.previewSingleBonPdf(context, saved.first())
                                } else if (saved.size > 1) {
                                    viewModel.previewMultiBonsPdf(context, saved)
                                }
                            }
                        },
                        onUpdateExisting = { updated ->
                            viewModel.updateBon(updated) {
                                activeSubScreen = null
                            }
                        },
                        onDeleteExisting = { target ->
                            viewModel.deleteBon(target.id) {
                                activeSubScreen = null
                            }
                        },
                        onPreviewPdf = { bon ->
                            viewModel.previewSingleBonPdf(context, bon)
                        },
                        onSharePdf = { bon ->
                            viewModel.shareBonDirectly(context, bon)
                        },
                        onDuplicate = { source ->
                            activeSubScreen = SubScreen.BonEditor(
                                BonFormSeed(
                                    existingBon = null,
                                    kind = source.kind,
                                    flags = source.flags,
                                    organisme = source.organisme,
                                    service = source.service,
                                    responsable = source.responsable,
                                    adresse = source.adresse,
                                    dateAppel = source.dateAppel,
                                    marche = source.marche,
                                    bc = source.bc,
                                    devices = listOf(
                                        PlanningDevice(
                                            designation = source.designation,
                                            marque = source.marque,
                                            modele = source.modele,
                                            serie = source.serie,
                                            inv = source.inv,
                                            service = source.service
                                        )
                                    ),
                                    debut = DateUtils.todayIso(),
                                    fin = DateUtils.todayIso(),
                                    hDebut = source.hDebut,
                                    hFin = source.hFin,
                                    panne = source.panne,
                                    resolution = source.resolution,
                                    pieces = source.pieces,
                                    tech = source.tech.ifBlank { counter.lastTech }
                                )
                            )
                        },
                        onBack = { activeSubScreen = null }
                    )
                }

                is SubScreen.PlanningEditor -> {
                    PlanningFormScreen(
                        existingPlanning = currentSub.existing,
                        onSave = { planning ->
                            viewModel.upsertPlanning(planning) {
                                activeSubScreen = null
                            }
                        },
                        onBack = { activeSubScreen = null }
                    )
                }
            }
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            floatingActionButton = {
                if (currentTab != MainTab.REGLAGES) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            val today = DateUtils.todayIso()
                            activeSubScreen = SubScreen.BonEditor(
                                BonFormSeed(
                                    existingBon = null,
                                    kind = BonKind.PREVENTIF,
                                    flags = listOf("SC", "TT"),
                                    debut = today,
                                    fin = today,
                                    tech = counter.lastTech
                                )
                            )
                        },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Nouvelle intervention") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_nouvelle_intervention")
                    )
                }
            },
            bottomBar = {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        val icon = when (tab) {
                            MainTab.PLANNING -> if (selected) Icons.Rounded.EventNote else Icons.Outlined.EventNote
                            MainTab.BONS -> if (selected) Icons.Rounded.Description else Icons.Outlined.Description
                            MainTab.REGLAGES -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    MainTab.PLANNING -> {
                        PlanningScreen(
                            plannings = plannings,
                            visitStatusesByPlanning = visitStatuses,
                            onToggleVisitFait = { planningId, visitIdx ->
                                viewModel.toggleVisitFait(planningId, visitIdx)
                            },
                            onCreateBonsFromPlanning = { planning ->
                                val today = DateUtils.todayIso()
                                activeSubScreen = SubScreen.BonEditor(
                                    BonFormSeed(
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
                                        tech = counter.lastTech
                                    )
                                )
                            },
                            onAddPlanning = {
                                activeSubScreen = SubScreen.PlanningEditor(null)
                            },
                            onEditPlanning = { planning ->
                                activeSubScreen = SubScreen.PlanningEditor(planning)
                            },
                            onDeletePlanning = { planning ->
                                viewModel.deletePlanning(planning.id)
                            }
                        )
                    }

                    MainTab.BONS -> {
                        BonsScreen(
                            bons = bons,
                            onOpenBon = { bon ->
                                activeSubScreen = SubScreen.BonEditor(
                                    BonFormSeed(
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
                                )
                            },
                            onPdfBon = { bon ->
                                viewModel.previewSingleBonPdf(context, bon)
                            },
                            onShareBon = { bon ->
                                viewModel.shareBonDirectly(context, bon)
                            },
                            onDuplicateBon = { bon ->
                                val today = DateUtils.todayIso()
                                activeSubScreen = SubScreen.BonEditor(
                                    BonFormSeed(
                                        existingBon = null,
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
                                        debut = today,
                                        fin = today,
                                        hDebut = bon.hDebut,
                                        hFin = bon.hFin,
                                        panne = bon.panne,
                                        resolution = bon.resolution,
                                        pieces = bon.pieces,
                                        tech = bon.tech.ifBlank { counter.lastTech }
                                    )
                                )
                            },
                            onExportMultiPdf = { selected ->
                                viewModel.previewMultiBonsPdf(context, selected)
                            }
                        )
                    }

                    MainTab.REGLAGES -> {
                        SettingsScreen(
                            nextBonNumber = nextBonNumber,
                            highestExistingBonNumber = highestBonNumber,
                            defaultTech = counter.lastTech,
                            totalBonsCount = bons.size,
                            totalPlanningsCount = plannings.size,
                            importPreview = importPreview,
                            onSetNextNumber = { next, cb -> viewModel.updateNextNumber(next, cb) },
                            onSetDefaultTech = { tech -> viewModel.updateDefaultTech(tech) },
                            onPickImportFile = {
                                importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                            },
                            onPickExportFile = {
                                exportLauncher.launch("mediten-bons-${DateUtils.todayIso()}.json")
                            },
                            onConfirmImport = { viewModel.confirmImport() },
                            onDismissImport = { viewModel.dismissImportPreview() }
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
