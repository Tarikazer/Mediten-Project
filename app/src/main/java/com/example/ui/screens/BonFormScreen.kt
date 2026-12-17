package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.Bon
import com.example.domain.model.BonFlag
import com.example.domain.model.BonKind
import com.example.domain.model.PieceItem
import com.example.domain.model.PlanningDevice
import com.example.domain.model.formatBonId
import com.example.domain.model.normalizeSerial
import com.example.ui.components.DatePickerField
import com.example.ui.components.TimePickerField
import com.example.ui.theme.JetBrainsMono
import com.example.util.DateUtils

data class BonFormSeed(
    val existingBon: Bon? = null,
    val kind: BonKind = BonKind.PREVENTIF,
    val flags: List<String> = listOf("SC", "TT"),
    val organisme: String = "",
    val service: String = "",
    val responsable: String = "",
    val adresse: String = "",
    val dateAppel: String = "",
    val marche: String = "",
    val bc: String = "",
    val devices: List<PlanningDevice> = listOf(PlanningDevice()),
    val debut: String = DateUtils.todayIso(),
    val fin: String = DateUtils.todayIso(),
    val hDebut: String = "",
    val hFin: String = "",
    val panne: String = "",
    val resolution: String = "",
    val pieces: List<PieceItem> = emptyList(),
    val tech: String = ""
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BonFormScreen(
    seed: BonFormSeed,
    nextBonNumber: Int,
    serialIndex: Map<String, PlanningDevice>,
    onSaveNew: (List<Bon>) -> Unit,
    onUpdateExisting: (Bon) -> Unit,
    onDeleteExisting: (Bon) -> Unit,
    onPreviewPdf: (Bon) -> Unit,
    onSharePdf: (Bon) -> Unit,
    onDuplicate: (Bon) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val isNew = seed.existingBon == null
    var showDeleteDialog by remember { mutableStateOf(false) }

    var kind by remember(seed) { mutableStateOf(seed.kind) }
    val selectedFlags = remember(seed) {
        mutableStateListOf<String>().apply { addAll(seed.flags) }
    }

    var organisme by remember(seed) { mutableStateOf(seed.organisme) }
    var service by remember(seed) { mutableStateOf(seed.service) }
    var responsable by remember(seed) { mutableStateOf(seed.responsable) }
    var adresse by remember(seed) { mutableStateOf(seed.adresse) }
    var dateAppel by remember(seed) { mutableStateOf(seed.dateAppel) }
    var marche by remember(seed) { mutableStateOf(seed.marche) }
    var bc by remember(seed) { mutableStateOf(seed.bc) }

    val devices = remember(seed) {
        mutableStateListOf<PlanningDevice>().apply {
            if (seed.devices.isNotEmpty()) addAll(seed.devices) else add(PlanningDevice())
        }
    }

    var debut by remember(seed) { mutableStateOf(seed.debut) }
    var fin by remember(seed) { mutableStateOf(seed.fin) }
    var hDebut by remember(seed) { mutableStateOf(seed.hDebut) }
    var hFin by remember(seed) { mutableStateOf(seed.hFin) }

    var panne by remember(seed) { mutableStateOf(seed.panne) }
    var resolution by remember(seed) { mutableStateOf(seed.resolution) }

    val pieces = remember(seed) {
        mutableStateListOf<PieceItem>().apply { addAll(seed.pieces.take(12)) }
    }

    var tech by remember(seed) { mutableStateOf(seed.tech) }

    fun buildCurrentBon(id: String, dev: PlanningDevice): Bon {
        val resolvedService = dev.service.ifBlank { service.trim() }
        return Bon(
            id = id,
            kind = kind,
            flags = selectedFlags.toList(),
            organisme = organisme.trim(),
            service = resolvedService,
            responsable = responsable.trim(),
            adresse = adresse.trim(),
            dateAppel = dateAppel.trim(),
            marche = marche.trim(),
            bc = bc.trim(),
            designation = dev.designation.trim(),
            marque = dev.marque.trim(),
            modele = dev.modele.trim(),
            serie = dev.serie.trim(),
            inv = dev.inv.trim(),
            debut = debut.trim(),
            fin = fin.trim(),
            hDebut = hDebut.trim(),
            hFin = hFin.trim(),
            panne = panne.trim(),
            resolution = resolution.trim(),
            pieces = pieces.filter {
                it.q.isNotBlank() || it.d.isNotBlank() || it.r.isNotBlank()
            }.take(12),
            tech = tech.trim()
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isNew) "Nouvelle intervention" else "Bon N° ${seed.existingBon!!.id}",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("bon_form_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour"
                        )
                    }
                },
                actions = {
                    if (!isNew && seed.existingBon != null) {
                        IconButton(
                            onClick = { onDuplicate(buildCurrentBon(seed.existingBon.id, devices.first())) },
                            modifier = Modifier.testTag("edit_bon_duplicate")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Dupliquer")
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("edit_bon_delete")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = "Supprimer",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isNew && seed.existingBon != null) {
                        OutlinedButton(
                            onClick = { onPreviewPdf(buildCurrentBon(seed.existingBon.id, devices.first())) },
                            modifier = Modifier.heightIn(min = 54.dp)
                        ) {
                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("PDF")
                        }
                        OutlinedButton(
                            onClick = { onSharePdf(buildCurrentBon(seed.existingBon.id, devices.first())) },
                            modifier = Modifier.heightIn(min = 54.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Partager")
                        }
                    }
                    Button(
                        onClick = {
                            if (isNew) {
                                val listToSave = devices.map { dev ->
                                    buildCurrentBon("", dev)
                                }
                                onSaveNew(listToSave)
                            } else {
                                onUpdateExisting(buildCurrentBon(seed.existingBon!!.id, devices.first()))
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("save_bon_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        val saveText = if (isNew && devices.size > 1) {
                            "Enregistrer (${devices.size} bons)"
                        } else {
                            "Enregistrer"
                        }
                        Text(saveText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 760.dp)
        ) {
            // Assigned number(s) banner on New report
            if (isNew) {
                item {
                    val count = devices.size.coerceAtLeast(1)
                    val firstId = formatBonId(nextBonNumber)
                    val lastId = formatBonId(nextBonNumber + count - 1)
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assigned_numbers_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (count == 1) "Numéro qui sera attribué" else "Numéros attribués ($count bons)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = if (count == 1) "N° $firstId" else "N° $firstId → N° $lastId",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = JetBrainsMono,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Type segmented buttons
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Type d'intervention",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            BonKind.entries.forEachIndexed { index, entry ->
                                SegmentedButton(
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = BonKind.entries.size
                                    ),
                                    selected = kind == entry,
                                    onClick = {
                                        kind = entry
                                        if (isNew && entry == BonKind.DECHARGE) {
                                            selectedFlags.clear()
                                            selectedFlags.addAll(listOf("SC", "TE"))
                                            if (panne.isBlank() || panne.trim() == "Maintenance Preventive") {
                                                panne = "Automate En Panne"
                                            }
                                            if (resolution.isBlank() || resolution.trim() == "Voir Check-list :") {
                                                resolution = "Decharge de l'Automate"
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("bon_kind_${entry.apiValue}")
                                ) {
                                    Text(entry.labelFr)
                                }
                            }
                        }
                    }
                }
            }

            // Client section
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "CLIENT",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = organisme,
                            onValueChange = { organisme = it },
                            label = { Text("Organisme") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bon_organisme_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = service,
                                onValueChange = { service = it },
                                label = { Text("Service") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = responsable,
                                onValueChange = { responsable = it },
                                label = { Text("Responsable") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = adresse,
                            onValueChange = { adresse = it },
                            label = { Text("Adresse / Ville") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DatePickerField(
                                label = "Date d'appel / entrée",
                                isoDate = dateAppel,
                                onIsoDateChange = { dateAppel = it },
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = marche,
                                onValueChange = { marche = it },
                                label = { Text("Marché N°") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = bc,
                            onValueChange = { bc = it },
                            label = { Text("Bon de commande N°") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Devices section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isNew) "Équipement(s) (${devices.size})" else "Équipement",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (isNew) {
                        OutlinedButton(
                            onClick = { devices.add(PlanningDevice()) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_device_row_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ajouter appareil")
                        }
                    }
                }
            }

            itemsIndexed(devices) { idx, dev ->
                DeviceEditorCard(
                    index = idx,
                    device = dev,
                    canRemove = isNew && devices.size > 1,
                    serialIndex = serialIndex,
                    onUpdate = { updated -> devices[idx] = updated },
                    onRemove = { devices.removeAt(idx) }
                )
            }

            // Flags section
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Statut / Options",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BonFlag.entries.forEach { flag ->
                                val selected = flag.code in selectedFlags
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected) selectedFlags.remove(flag.code)
                                        else selectedFlags.add(flag.code)
                                    },
                                    label = { Text("${flag.code} • ${flag.descriptionFr}") },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("flag_chip_${flag.code}")
                                )
                            }
                        }
                    }
                }
            }

            // Dates & Heures
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Dates & Horaires",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DatePickerField(
                                label = "Date Début",
                                isoDate = debut,
                                onIsoDateChange = { debut = it },
                                modifier = Modifier.weight(1f),
                                testTag = "bon_debut_input"
                            )
                            DatePickerField(
                                label = "Date Fin",
                                isoDate = fin,
                                onIsoDateChange = { fin = it },
                                modifier = Modifier.weight(1f),
                                testTag = "bon_fin_input"
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TimePickerField(
                                label = "Heure Début",
                                timeValue = hDebut,
                                onTimeChange = { hDebut = it },
                                modifier = Modifier.weight(1f)
                            )
                            TimePickerField(
                                label = "Heure Fin",
                                timeValue = hFin,
                                onTimeChange = { hFin = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Panne & Resolution
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Rapport technique",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = panne,
                            onValueChange = { panne = it },
                            label = { Text("Description de la panne") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bon_panne_input")
                        )
                        OutlinedTextField(
                            value = resolution,
                            onValueChange = { resolution = it },
                            label = { Text("Résolution de la panne") },
                            minLines = 4,
                            maxLines = 10,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bon_resolution_input")
                        )
                    }
                }
            }

            // Pièces de rechange (max 12)
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pièces de rechange (${pieces.size}/12)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            OutlinedButton(
                                onClick = {
                                    if (pieces.size < 12) pieces.add(PieceItem(q = "1"))
                                },
                                enabled = pieces.size < 12,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("add_piece_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Pièce")
                            }
                        }

                        if (pieces.isEmpty()) {
                            Text(
                                text = "Aucune pièce fournie.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            pieces.forEachIndexed { pIdx, piece ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = piece.q,
                                        onValueChange = { pieces[pIdx] = piece.copy(q = it) },
                                        label = { Text("Qté") },
                                        singleLine = true,
                                        modifier = Modifier.width(68.dp)
                                    )
                                    OutlinedTextField(
                                        value = piece.d,
                                        onValueChange = { pieces[pIdx] = piece.copy(d = it) },
                                        label = { Text("Désignation") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    OutlinedTextField(
                                        value = piece.r,
                                        onValueChange = { pieces[pIdx] = piece.copy(r = it) },
                                        label = { Text("Réf.") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { pieces.removeAt(pIdx) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Retirer la pièce",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Technicien
            item {
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Technicien S.A.V",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = tech,
                            onValueChange = { tech = it },
                            label = { Text("Nom du technicien") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bon_tech_input")
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showDeleteDialog && seed.existingBon != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Supprimer le bon N° ${seed.existingBon.id} ?") },
            text = { Text("Cette action est définitive. Le numéro ${seed.existingBon.id} ne sera pas réutilisé.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteExisting(seed.existingBon)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun DeviceEditorCard(
    index: Int,
    device: PlanningDevice,
    canRemove: Boolean,
    serialIndex: Map<String, PlanningDevice>,
    onUpdate: (PlanningDevice) -> Unit,
    onRemove: () -> Unit
) {
    var lastAutoFilledKey by remember { mutableStateOf("") }

    val queryKey = normalizeSerial(device.serie)
    val suggestions = remember(queryKey, serialIndex) {
        if (queryKey.length < 2 || serialIndex.containsKey(queryKey)) {
            emptyList()
        } else {
            serialIndex.entries
                .filter { (k, v) ->
                    k.contains(queryKey) || v.modele.lowercase().contains(queryKey)
                }
                .take(4)
                .map { it.value }
        }
    }

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INSTALLATION #${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Retirer cet appareil",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = device.serie,
                onValueChange = { newSerie ->
                    val norm = normalizeSerial(newSerie)
                    val matched = if (norm.length >= 2) serialIndex[norm] else null
                    if (matched != null && norm != lastAutoFilledKey) {
                        lastAutoFilledKey = norm
                        onUpdate(
                            device.copy(
                                serie = newSerie,
                                designation = matched.designation.ifBlank { device.designation },
                                marque = matched.marque.ifBlank { device.marque },
                                modele = matched.modele.ifBlank { device.modele },
                                inv = matched.inv.ifBlank { device.inv },
                                service = matched.service.ifBlank { device.service }
                            )
                        )
                    } else {
                        onUpdate(device.copy(serie = newSerie))
                    }
                },
                label = { Text("N° de Série (auto-complétion)") },
                trailingIcon = if (lastAutoFilledKey == queryKey && queryKey.isNotEmpty()) {
                    {
                        Icon(
                            imageVector = Icons.Outlined.AutoFixHigh,
                            contentDescription = "Auto-rempli",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                } else null,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("device_serie_input_$index")
            )

            if (suggestions.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(suggestions) { sugg ->
                        SuggestionChip(
                            onClick = {
                                lastAutoFilledKey = normalizeSerial(sugg.serie)
                                onUpdate(
                                    device.copy(
                                        serie = sugg.serie,
                                        designation = sugg.designation.ifBlank { device.designation },
                                        marque = sugg.marque.ifBlank { device.marque },
                                        modele = sugg.modele.ifBlank { device.modele },
                                        inv = sugg.inv.ifBlank { device.inv },
                                        service = sugg.service.ifBlank { device.service }
                                    )
                                )
                            },
                            label = {
                                Text("${sugg.serie} (${sugg.modele.ifBlank { sugg.marque }})")
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = device.designation,
                onValueChange = { onUpdate(device.copy(designation = it)) },
                label = { Text("Désignation") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("device_designation_input_$index")
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = device.marque,
                    onValueChange = { onUpdate(device.copy(marque = it)) },
                    label = { Text("Marque") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = device.modele,
                    onValueChange = { onUpdate(device.copy(modele = it)) },
                    label = { Text("Modèle") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = device.inv,
                    onValueChange = { onUpdate(device.copy(inv = it)) },
                    label = { Text("Inv N°") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = device.service,
                    onValueChange = { onUpdate(device.copy(service = it)) },
                    label = { Text("Service (appareil)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
