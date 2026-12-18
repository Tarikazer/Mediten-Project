package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.backup.InterventionTemplate
import com.example.domain.model.Bon
import com.example.domain.model.BonFlag
import com.example.domain.model.BonKind
import com.example.domain.model.PieceItem
import com.example.domain.model.PlanningDevice
import com.example.domain.model.formatBonId
import com.example.domain.model.normalizeSerial
import com.example.ui.PreviousInterventionGroup
import com.example.ui.components.DatePickerField
import com.example.ui.components.TimePickerField
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.WebGreen
import com.example.ui.theme.WebGreenBgDark
import com.example.ui.theme.WebGreenBgLight
import com.example.ui.theme.WebGreenDark
import com.example.ui.theme.WebRed
import com.example.ui.theme.WebRedDark
import com.example.util.DateUtils
import kotlinx.coroutines.delay
import java.util.UUID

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
    templates: List<InterventionTemplate>,
    previousGroups: List<PreviousInterventionGroup>,
    onSaveNew: (List<Bon>, onSaved: (List<Bon>) -> Unit) -> Unit,
    onUpdateExisting: (Bon, onSaved: (Bon) -> Unit) -> Unit,
    onDeleteExisting: (Bon) -> Unit,
    onPreviewPdf: (List<Bon>) -> Unit,
    onSaveTemplate: (InterventionTemplate) -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val isDark = isSystemInDarkTheme()
    val isOriginalEdit = seed.existingBon != null

    var savedBons by remember(seed) {
        mutableStateOf(seed.existingBon?.let { listOf(it) })
    }
    var savedBannerMessage by remember(seed) { mutableStateOf<String?>(null) }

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

    // Template / previous intervention dropdown state (only when creating new)
    var dropdownExpanded by remember { mutableStateOf(false) }
    var selectedSourceLabel by remember { mutableStateOf("") }
    var selectedTemplateId by remember { mutableStateOf<String?>(null) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var templateNameDraft by remember { mutableStateOf("") }

    // 4-second two-tap delete confirmation
    var confirmDeleteArmed by remember { mutableStateOf(false) }
    LaunchedEffect(confirmDeleteArmed) {
        if (confirmDeleteArmed) {
            delay(4000L)
            confirmDeleteArmed = false
        }
    }

    val isMultiNewSaved = !isOriginalEdit && savedBons != null

    fun buildBonFromDevice(id: String, dev: PlanningDevice): Bon {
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        // White sheet with 4dp blue top border and 1dp outer border
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 4dp blue top border
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(MaterialTheme.colorScheme.primary)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Top Big Blue Mono Number
                    val headerNumberText = when {
                        savedBons != null -> {
                            val list = savedBons!!
                            if (list.size == 1) "N° ${list.first().id}"
                            else "N° ${list.first().id} → ${list.last().id}"
                        }
                        devices.size <= 1 -> "N° ${formatBonId(nextBonNumber)}"
                        else -> "N° ${formatBonId(nextBonNumber)} → ${formatBonId(nextBonNumber + devices.size - 1)}"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = headerNumberText,
                            fontFamily = IbmPlexMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("form_header_number")
                        )
                        TextButton(
                            onClick = onBack,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("Retour au registre")
                        }
                    }

                    // Green message banner after saving
                    savedBannerMessage?.let { msg ->
                        val greenText = if (isDark) WebGreenDark else WebGreen
                        val greenBg = if (isDark) WebGreenBgDark else WebGreenBgLight
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = greenBg,
                            border = BorderStroke(1.dp, greenText),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("saved_success_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = greenText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = greenText
                                )
                            }
                        }
                    }

                    // Grey box: "Partir d'une intervention ou d'un template" (New mode only)
                    if (!isOriginalEdit && savedBons == null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Partir d'une intervention ou d'un template",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                ExposedDropdownMenuBox(
                                    expanded = dropdownExpanded,
                                    onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = selectedSourceLabel,
                                        onValueChange = {},
                                        readOnly = true,
                                        placeholder = { Text("Choisir un template ou une intervention…") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                            .fillMaxWidth()
                                            .testTag("template_dropdown")
                                    )
                                    ExposedDropdownMenu(
                                        expanded = dropdownExpanded,
                                        onDismissRequest = { dropdownExpanded = false }
                                    ) {
                                        if (templates.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "MES TEMPLATES",
                                                        fontSize = 11.sp,
                                                        letterSpacing = 1.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                },
                                                onClick = {},
                                                enabled = false
                                            )
                                            templates.forEach { tpl ->
                                                DropdownMenuItem(
                                                    text = {
                                                        val cnt = tpl.devices.size
                                                        Text("${tpl.name} · ${if (cnt <= 1) "1 appareil" else "$cnt appareils"}")
                                                    },
                                                    onClick = {
                                                        dropdownExpanded = false
                                                        selectedSourceLabel = tpl.name
                                                        selectedTemplateId = tpl.id
                                                        kind = tpl.kind
                                                        selectedFlags.clear()
                                                        selectedFlags.addAll(tpl.flags)
                                                        organisme = tpl.organisme
                                                        service = tpl.service
                                                        responsable = tpl.responsable
                                                        adresse = tpl.adresse
                                                        dateAppel = tpl.dateAppel
                                                        marche = tpl.marche
                                                        bc = tpl.bc
                                                        devices.clear()
                                                        devices.addAll(
                                                            tpl.devices.ifEmpty { listOf(PlanningDevice()) }
                                                        )
                                                        panne = tpl.panne
                                                        resolution = tpl.resolution
                                                        pieces.clear()
                                                        pieces.addAll(tpl.pieces.take(12))
                                                        if (tpl.tech.isNotBlank()) tech = tpl.tech
                                                    }
                                                )
                                            }
                                        }

                                        if (previousGroups.isNotEmpty()) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        "MES INTERVENTIONS PRÉCÉDENTES",
                                                        fontSize = 11.sp,
                                                        letterSpacing = 1.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                },
                                                onClick = {},
                                                enabled = false
                                            )
                                            previousGroups.forEach { grp ->
                                                DropdownMenuItem(
                                                    text = { Text(grp.label) },
                                                    onClick = {
                                                        dropdownExpanded = false
                                                        selectedSourceLabel = grp.label
                                                        selectedTemplateId = null
                                                        val s = grp.sampleBon
                                                        organisme = s.organisme
                                                        service = s.service
                                                        responsable = s.responsable
                                                        adresse = s.adresse
                                                        dateAppel = s.dateAppel
                                                        marche = s.marche
                                                        bc = s.bc
                                                        devices.clear()
                                                        devices.addAll(grp.devices)
                                                    }
                                                )
                                            }
                                        }

                                        if (templates.isEmpty() && previousGroups.isEmpty()) {
                                            DropdownMenuItem(
                                                text = { Text("Aucun template ou historique disponible") },
                                                onClick = { dropdownExpanded = false },
                                                enabled = false
                                            )
                                        }
                                    }
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val defaultName = listOfNotNull(
                                                organisme.trim().takeIf { it.isNotEmpty() },
                                                marche.trim().takeIf { it.isNotEmpty() }
                                            ).joinToString(" · ").ifBlank { "Mon template" }
                                            templateNameDraft = defaultName
                                            showSaveTemplateDialog = true
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("save_as_template_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Enregistrer comme template")
                                    }
                                    if (selectedTemplateId != null) {
                                        TextButton(
                                            onClick = {
                                                val idToDelete = selectedTemplateId!!
                                                onDeleteTemplate(idToDelete)
                                                selectedTemplateId = null
                                                selectedSourceLabel = ""
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = if (isDark) WebRedDark else WebRed
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("delete_template_button")
                                        ) {
                                            Text("Supprimer ce template")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 1. TYPE (3 radio chips: Curatif, Préventif, Décharge)
                    SectionBlock(title = "TYPE") {
                        val orderedKinds = listOf(BonKind.CURATIF, BonKind.PREVENTIF, BonKind.DECHARGE)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            orderedKinds.forEach { entry ->
                                val selected = kind == entry
                                Surface(
                                    onClick = {
                                        kind = entry
                                        if (!isOriginalEdit && entry == BonKind.DECHARGE) {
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
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("bon_kind_${entry.apiValue}")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    ) {
                                        RadioButton(
                                            selected = selected,
                                            onClick = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = entry.labelFr,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. CLIENT (Organisme full width; Responsable + Adresse; Date d'appel / entrée + Marché N°; Bon de commande N°)
                    SectionBlock(title = "CLIENT") {
                        OutlinedTextField(
                            value = organisme,
                            onValueChange = { organisme = it },
                            label = { Text("Organisme") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bon_organisme_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = responsable,
                                onValueChange = { responsable = it },
                                label = { Text("Responsable") },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = adresse,
                                onValueChange = { adresse = it },
                                label = { Text("Adresse") },
                                singleLine = true,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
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
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = bc,
                            onValueChange = { bc = it },
                            label = { Text("Bon de commande N°") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // 3. INSTALLATION (6 checkable chips SC, SG, TT, TE, INST, FOR)
                    SectionBlock(title = "INSTALLATION") {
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
                                    label = {
                                        Text(
                                            text = flag.code,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.primary
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = MaterialTheme.colorScheme.outline,
                                        selectedBorderColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("flag_chip_${flag.code}")
                                )
                            }
                        }
                    }

                    // 4. APPAREILS
                    SectionBlock(title = "APPAREILS") {
                        devices.forEachIndexed { idx, dev ->
                            val assignedNum = when {
                                savedBons != null -> savedBons!!.getOrNull(idx)?.id ?: formatBonId(nextBonNumber + idx)
                                else -> formatBonId(nextBonNumber + idx)
                            }
                            DeviceFormBlock(
                                bonNumberLabel = assignedNum,
                                device = dev,
                                fallbackService = if (idx == 0 && dev.service.isBlank()) service else dev.service,
                                canRemove = !isOriginalEdit && savedBons == null && devices.size > 1,
                                serialIndex = serialIndex,
                                onUpdate = { updated ->
                                    devices[idx] = updated
                                    if (idx == 0 && isOriginalEdit) {
                                        service = updated.service
                                    }
                                },
                                onRemove = { devices.removeAt(idx) },
                                index = idx
                            )
                        }

                        if (!isOriginalEdit && savedBons == null) {
                            OutlinedButton(
                                onClick = {
                                    val last = devices.lastOrNull() ?: PlanningDevice()
                                    devices.add(
                                        last.copy(
                                            serie = "",
                                            inv = ""
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("add_device_row_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ajouter un appareil")
                            }
                        }
                    }

                    // 5. DATES
                    SectionBlock(title = "DATES") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DatePickerField(
                                label = "Date début",
                                isoDate = debut,
                                onIsoDateChange = { debut = it },
                                modifier = Modifier.weight(1f),
                                testTag = "bon_debut_input"
                            )
                            DatePickerField(
                                label = "Date fin",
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
                                label = "Heure début",
                                timeValue = hDebut,
                                onTimeChange = { hDebut = it },
                                modifier = Modifier.weight(1f)
                            )
                            TimePickerField(
                                label = "Heure fin",
                                timeValue = hFin,
                                onTimeChange = { hFin = it },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // 6. INTERVENTION
                    SectionBlock(title = "INTERVENTION") {
                        OutlinedTextField(
                            value = panne,
                            onValueChange = { panne = it },
                            label = { Text("Description de la panne") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(6.dp),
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
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bon_resolution_input")
                        )
                    }

                    // 7. PIÈCES DE RECHANGE
                    SectionBlock(title = "PIÈCES DE RECHANGE") {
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
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.width(68.dp)
                                )
                                OutlinedTextField(
                                    value = piece.d,
                                    onValueChange = { pieces[pIdx] = piece.copy(d = it) },
                                    label = { Text("Désignation") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = piece.r,
                                    onValueChange = { pieces[pIdx] = piece.copy(r = it) },
                                    label = { Text("Réf.") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { pieces.removeAt(pIdx) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Retirer la pièce",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        if (pieces.size < 12) {
                            OutlinedButton(
                                onClick = { pieces.add(PieceItem(q = "1")) },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("add_piece_button")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Ajouter une pièce (${pieces.size}/12)")
                            }
                        }
                    }

                    // 8. SIGNATURE S.A.V
                    SectionBlock(title = "SIGNATURE S.A.V") {
                        OutlinedTextField(
                            value = tech,
                            onValueChange = { tech = it },
                            label = { Text("Technicien") },
                            singleLine = true,
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bon_tech_input")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    // Bottom Action Buttons
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Show Télécharger en PDF if saved (either edit mode or just saved)
                        if (savedBons != null) {
                            Button(
                                onClick = { onPreviewPdf(savedBons!!) },
                                shape = RoundedCornerShape(6.dp),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) WebGreenDark else WebGreen,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("download_pdf_button")
                            ) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Télécharger en PDF", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = onBack,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("back_to_register_button")
                            ) {
                                Text("Retour au registre")
                            }

                            if (!isMultiNewSaved) {
                                val saveLabel = when {
                                    isOriginalEdit -> "Enregistrer"
                                    devices.size > 1 -> "Enregistrer les ${devices.size} bons"
                                    else -> "Enregistrer"
                                }
                                Button(
                                    onClick = {
                                        if (isOriginalEdit && savedBons != null) {
                                            val updated = buildBonFromDevice(savedBons!!.first().id, devices.first())
                                            onUpdateExisting(updated) { persisted ->
                                                savedBons = listOf(persisted)
                                                savedBannerMessage = "Bon N° ${persisted.id} mis à jour"
                                            }
                                        } else {
                                            val drafts = devices.map { dev -> buildBonFromDevice("", dev) }
                                            onSaveNew(drafts) { created ->
                                                savedBons = created
                                                savedBannerMessage = if (created.size == 1) {
                                                    "Bon N° ${created.first().id} enregistré"
                                                } else {
                                                    "${created.size} bons enregistrés (${created.first().id} → ${created.last().id})"
                                                }
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .heightIn(min = 50.dp)
                                        .testTag("save_bon_button")
                                ) {
                                    Text(saveLabel, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (isOriginalEdit && seed.existingBon != null) {
                            val redCol = if (isDark) WebRedDark else WebRed
                            OutlinedButton(
                                onClick = {
                                    if (!confirmDeleteArmed) {
                                        confirmDeleteArmed = true
                                    } else {
                                        confirmDeleteArmed = false
                                        onDeleteExisting(seed.existingBon)
                                    }
                                },
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, redCol),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = redCol),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("delete_bon_button")
                            ) {
                                Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (confirmDeleteArmed) "Confirmer la suppression ?" else "Supprimer",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveTemplateDialog) {
        AlertDialog(
            onDismissRequest = { showSaveTemplateDialog = false },
            shape = RoundedCornerShape(8.dp),
            title = { Text("Enregistrer comme template") },
            text = {
                OutlinedTextField(
                    value = templateNameDraft,
                    onValueChange = { templateNameDraft = it },
                    label = { Text("Nom du template") },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = templateNameDraft.trim().ifBlank { "Template sans nom" }
                        val tpl = InterventionTemplate(
                            id = UUID.randomUUID().toString(),
                            name = finalName,
                            kind = kind,
                            flags = selectedFlags.toList(),
                            organisme = organisme.trim(),
                            service = service.trim(),
                            responsable = responsable.trim(),
                            adresse = adresse.trim(),
                            dateAppel = dateAppel.trim(),
                            marche = marche.trim(),
                            bc = bc.trim(),
                            devices = devices.toList(),
                            panne = panne.trim(),
                            resolution = resolution.trim(),
                            pieces = pieces.toList(),
                            tech = tech.trim()
                        )
                        onSaveTemplate(tpl)
                        selectedTemplateId = tpl.id
                        selectedSourceLabel = tpl.name
                        showSaveTemplateDialog = false
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveTemplateDialog = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun SectionBlock(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = title,
            fontSize = 11.sp,
            letterSpacing = 1.3.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}

@Composable
private fun DeviceFormBlock(
    index: Int,
    bonNumberLabel: String,
    device: PlanningDevice,
    fallbackService: String,
    canRemove: Boolean,
    serialIndex: Map<String, PlanningDevice>,
    onUpdate: (PlanningDevice) -> Unit,
    onRemove: () -> Unit
) {
    var lastAutoFilledKey by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(6.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = bonNumberLabel,
                fontFamily = IbmPlexMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary
            )
            if (canRemove) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Retirer cet appareil",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        OutlinedTextField(
            value = device.designation,
            onValueChange = { onUpdate(device.copy(designation = it)) },
            label = { Text("Désignation") },
            shape = RoundedCornerShape(6.dp),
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
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = device.modele,
                onValueChange = { onUpdate(device.copy(modele = it)) },
                label = { Text("Modèle") },
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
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
                                designation = device.designation.ifBlank { matched.designation },
                                marque = device.marque.ifBlank { matched.marque },
                                modele = device.modele.ifBlank { matched.modele },
                                inv = device.inv.ifBlank { matched.inv },
                                service = device.service.ifBlank { matched.service }
                            )
                        )
                    } else {
                        onUpdate(device.copy(serie = newSerie))
                    }
                },
                label = { Text("N° série") },
                textStyle = TextStyle(fontFamily = IbmPlexMono, fontWeight = FontWeight.Medium),
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("device_serie_input_$index")
            )
            OutlinedTextField(
                value = device.inv,
                onValueChange = { onUpdate(device.copy(inv = it)) },
                label = { Text("INV N°") },
                singleLine = true,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = device.service.ifBlank { fallbackService },
            onValueChange = { onUpdate(device.copy(service = it)) },
            label = { Text("Service") },
            singleLine = true,
            shape = RoundedCornerShape(6.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
