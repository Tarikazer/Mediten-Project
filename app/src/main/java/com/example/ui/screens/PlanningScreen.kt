package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Planning
import com.example.domain.model.VisitComputedStatus
import com.example.domain.model.VisitStatus
import com.example.ui.components.MeditenAppHeader
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberContainer
import com.example.ui.theme.StatusAmberContainerDark
import com.example.ui.theme.StatusAmberDark
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueContainer
import com.example.ui.theme.StatusBlueContainerDark
import com.example.ui.theme.StatusBlueDark
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGreenContainer
import com.example.ui.theme.StatusGreenContainerDark
import com.example.ui.theme.StatusGreenDark
import com.example.util.DateUtils

@Composable
fun PlanningScreen(
    plannings: List<Planning>,
    visitStatusesByPlanning: Map<String, List<VisitComputedStatus>>,
    onToggleVisitFait: (planningId: String, visitIndex: Int) -> Unit,
    onCreateBonsFromPlanning: (Planning) -> Unit,
    onAddPlanning: () -> Unit,
    onEditPlanning: (Planning) -> Unit,
    onDeletePlanning: (Planning) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var planningToDelete by remember { mutableStateOf<Planning?>(null) }
    val expandedDevicesMap = remember { mutableStateMapOf<String, Boolean>() }

    val filteredPlannings = remember(plannings, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) plannings
        else plannings.filter { p ->
            p.organisme.lowercase().contains(q) ||
                p.marche.lowercase().contains(q) ||
                p.adresse.lowercase().contains(q) ||
                p.devices.any {
                    it.designation.lowercase().contains(q) ||
                        it.marque.lowercase().contains(q) ||
                        it.modele.lowercase().contains(q) ||
                        it.serie.lowercase().contains(q)
                }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        MeditenAppHeader(
            subtitle = "${plannings.size} marché(s) de maintenance",
            trailingContent = {
                Button(
                    onClick = onAddPlanning,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("add_planning_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Planning")
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Rechercher hôpital, marché, ville, appareil...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Effacer la recherche")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("planning_search_input")
            )

            if (filteredPlannings.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EventNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (searchQuery.isBlank()) "Aucun planning enregistré" else "Aucun résultat",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Ajoutez un planning de maintenance préventive pour suivre vos marchés et générer les bons en un geste.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredPlannings, key = { it.id }) { planning ->
                        val isExpanded = expandedDevicesMap[planning.id] == true
                        val statuses = visitStatusesByPlanning[planning.id].orEmpty()
                        PlanningCard(
                            planning = planning,
                            visitStatuses = statuses,
                            devicesExpanded = isExpanded,
                            onToggleDevices = { expandedDevicesMap[planning.id] = !isExpanded },
                            onToggleVisit = { idx -> onToggleVisitFait(planning.id, idx) },
                            onCreateBons = { onCreateBonsFromPlanning(planning) },
                            onEdit = { onEditPlanning(planning) },
                            onDelete = { planningToDelete = planning }
                        )
                    }
                }
            }
        }
    }

    planningToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { planningToDelete = null },
            title = { Text("Supprimer le planning ?") },
            text = {
                Text("Voulez-vous supprimer le planning « ${target.organisme} » (Marché N° ${target.marche}) ? Les bons déjà créés ne seront pas supprimés.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePlanning(target)
                        planningToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Supprimer")
                }
            },
            dismissButton = {
                TextButton(onClick = { planningToDelete = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanningCard(
    planning: Planning,
    visitStatuses: List<VisitComputedStatus>,
    devicesExpanded: Boolean,
    onToggleDevices: () -> Unit,
    onToggleVisit: (Int) -> Unit,
    onCreateBons: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("planning_card_${planning.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = planning.organisme.ifBlank { "Organisme sans nom" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "Marché N° ${planning.marche.ifBlank { "—" }}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMono,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (planning.adresse.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = planning.adresse,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_planning_${planning.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Modifier le planning",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_planning_${planning.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Supprimer le planning",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (visitStatuses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Visites préventives (toucher pour marquer faite)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    visitStatuses.forEach { vs ->
                        VisitStatusChip(
                            status = vs,
                            onClick = { onToggleVisit(vs.index) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Collapsible device list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleDevices)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.PrecisionManufacturing,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Équipements (${planning.devices.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Icon(
                    imageVector = if (devicesExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (devicesExpanded) "Masquer les équipements" else "Afficher les équipements"
                )
            }

            AnimatedVisibility(visible = devicesExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    if (planning.devices.isEmpty()) {
                        Text(
                            text = "Aucun équipement dans ce planning.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        planning.devices.forEachIndexed { idx, dev ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "${idx + 1}. ${dev.designation.ifBlank { "Équipement" }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val meta = listOfNotNull(
                                        dev.marque.takeIf { it.isNotBlank() },
                                        dev.modele.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(top = 2.dp)
                                    ) {
                                        if (dev.serie.isNotBlank()) {
                                            Text(
                                                text = "S/N : ${dev.serie}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMono,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        if (dev.inv.isNotBlank()) {
                                            Text(
                                                text = "Inv : ${dev.inv}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = JetBrainsMono,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (dev.service.isNotBlank()) {
                                        Text(
                                            text = "Service : ${dev.service}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            val deviceCount = planning.devices.size
            val buttonLabel = if (deviceCount <= 1) {
                "Faire le 1 bon"
            } else {
                "Faire les $deviceCount bons"
            }
            Button(
                onClick = onCreateBons,
                enabled = deviceCount > 0,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("create_bons_planning_${planning.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PostAdd,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (deviceCount == 0) "Aucun équipement à générer" else buttonLabel,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VisitStatusChip(
    status: VisitComputedStatus,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val (bg, fg, border) = when (status.status) {
        VisitStatus.FAITE -> if (isDark) {
            Triple(StatusGreenContainerDark, StatusGreenDark, StatusGreenDark.copy(alpha = 0.4f))
        } else {
            Triple(StatusGreenContainer, StatusGreen, StatusGreen.copy(alpha = 0.35f))
        }
        VisitStatus.A_CONFIRMER -> if (isDark) {
            Triple(StatusAmberContainerDark, StatusAmberDark, StatusAmberDark.copy(alpha = 0.4f))
        } else {
            Triple(StatusAmberContainer, StatusAmber, StatusAmber.copy(alpha = 0.4f))
        }
        VisitStatus.EN_COURS -> if (isDark) {
            Triple(StatusBlueContainerDark, StatusBlueDark, StatusBlueDark.copy(alpha = 0.4f))
        } else {
            Triple(StatusBlueContainer, StatusBlue, StatusBlue.copy(alpha = 0.35f))
        }
        VisitStatus.A_VENIR -> Triple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.outline
        )
    }

    val icon = when (status.status) {
        VisitStatus.FAITE -> Icons.Rounded.CheckCircle
        VisitStatus.A_CONFIRMER -> Icons.Rounded.WarningAmber
        VisitStatus.EN_COURS, VisitStatus.A_VENIR -> Icons.Rounded.Schedule
    }

    Surface(
        onClick = onClick,
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, border),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Préventive ${status.displayNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
                Text(
                    text = "• ${status.status.labelFr}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = fg
                )
            }
            val dateRange = DateUtils.formatRange(status.visit.du, status.visit.au)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (dateRange.isNotBlank()) {
                    Text(
                        text = dateRange,
                        style = MaterialTheme.typography.labelSmall,
                        color = fg.copy(alpha = 0.85f)
                    )
                }
                if (status.matchedBonsCount > 0) {
                    Text(
                        text = "${status.matchedBonsCount}/${status.totalDevicesCount} bons",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        color = fg
                    )
                }
            }
        }
    }
}
