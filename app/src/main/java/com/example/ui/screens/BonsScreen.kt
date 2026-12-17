package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.ui.components.BonKindBadge
import com.example.ui.components.MeditenAppHeader
import com.example.ui.theme.JetBrainsMono
import com.example.util.DateUtils

@Composable
fun BonsScreen(
    bons: List<Bon>,
    onOpenBon: (Bon) -> Unit,
    onPdfBon: (Bon) -> Unit,
    onShareBon: (Bon) -> Unit,
    onDuplicateBon: (Bon) -> Unit,
    onExportMultiPdf: (List<Bon>) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedKindFilter by remember { mutableStateOf<BonKind?>(null) }
    var selectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }

    BackHandler(enabled = selectionMode) {
        selectionMode = false
        selectedIds.clear()
    }

    val filteredBons = remember(bons, searchQuery, selectedKindFilter) {
        val q = searchQuery.trim().lowercase()
        bons.filter { bon ->
            val kindOk = selectedKindFilter == null || bon.kind == selectedKindFilter
            if (!kindOk) return@filter false
            if (q.isEmpty()) return@filter true
            bon.id.lowercase().contains(q) ||
                bon.organisme.lowercase().contains(q) ||
                bon.service.lowercase().contains(q) ||
                bon.serie.lowercase().contains(q) ||
                bon.inv.lowercase().contains(q) ||
                bon.marche.lowercase().contains(q) ||
                bon.designation.lowercase().contains(q) ||
                bon.modele.lowercase().contains(q) ||
                bon.marque.lowercase().contains(q)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (selectionMode) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                selectionMode = false
                                selectedIds.clear()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Annuler la sélection",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "${selectedIds.size} sélectionné(s)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val visibleIds = filteredBons.map { it.id }
                                if (visibleIds.all { it in selectedIds }) {
                                    selectedIds.removeAll(visibleIds)
                                } else {
                                    visibleIds.forEach { if (it !in selectedIds) selectedIds.add(it) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SelectAll,
                                contentDescription = "Tout sélectionner",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Button(
                            onClick = {
                                val chosen = bons.filter { it.id in selectedIds }
                                if (chosen.isNotEmpty()) {
                                    onExportMultiPdf(chosen)
                                }
                            },
                            enabled = selectedIds.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("export_multi_pdf_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exporter PDF")
                        }
                    }
                }
            }
        } else {
            MeditenAppHeader(
                subtitle = "${bons.size} rapport(s) d'intervention",
                trailingContent = {
                    OutlinedButton(
                        onClick = { selectionMode = true },
                        enabled = bons.isNotEmpty(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("toggle_multi_select_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckBox,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Multi-PDF")
                    }
                }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("N°, organisme, série, inv, marché, modèle...") },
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
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    .testTag("bons_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedKindFilter == null,
                        onClick = { selectedKindFilter = null },
                        label = { Text("Tous (${bons.size})") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                items(BonKind.entries) { kind ->
                    val count = bons.count { it.kind == kind }
                    FilterChip(
                        selected = selectedKindFilter == kind,
                        onClick = {
                            selectedKindFilter = if (selectedKindFilter == kind) null else kind
                        },
                        label = { Text("${kind.labelFr} ($count)") },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            if (filteredBons.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (bons.isEmpty()) "Aucun rapport enregistré" else "Aucun rapport trouvé",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Utilisez le bouton « Nouvelle intervention » pour créer votre premier rapport S.A.V.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredBons, key = { it.id }) { bon ->
                        val isSelected = bon.id in selectedIds
                        BonCard(
                            bon = bon,
                            selectionMode = selectionMode,
                            isSelected = isSelected,
                            onTap = {
                                if (selectionMode) {
                                    if (isSelected) selectedIds.remove(bon.id) else selectedIds.add(bon.id)
                                } else {
                                    onOpenBon(bon)
                                }
                            },
                            onLongPress = {
                                if (!selectionMode) {
                                    selectionMode = true
                                }
                                if (bon.id !in selectedIds) {
                                    selectedIds.add(bon.id)
                                }
                            },
                            onPdf = { onPdfBon(bon) },
                            onShare = { onShareBon(bon) },
                            onDuplicate = { onDuplicateBon(bon) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BonCard(
    bon: Bon,
    selectionMode: Boolean,
    isSelected: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onPdf: () -> Unit,
    onShare: () -> Unit,
    onDuplicate: () -> Unit
) {
    val border = if (isSelected) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else null

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (border != null) Modifier else Modifier
            )
            .combinedClickable(
                onClick = onTap,
                onLongClick = onLongPress
            )
            .testTag("bon_card_${bon.id}")
    ) {
        Surface(
            color = androidx.compose.ui.graphics.Color.Transparent,
            shape = RoundedCornerShape(16.dp),
            border = border
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (selectionMode) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = { onTap() }
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "N° ${bon.id}",
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                        BonKindBadge(kind = bon.kind)
                    }

                    val displayDate = DateUtils.formatDisplay(bon.debut.ifBlank { bon.fin })
                    if (displayDate.isNotBlank()) {
                        Text(
                            text = displayDate,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = bon.organisme.ifBlank { "Client non renseigné" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val modelLine = listOfNotNull(
                    bon.marque.takeIf { it.isNotBlank() },
                    bon.modele.takeIf { it.isNotBlank() },
                    bon.designation.takeIf { it.isNotBlank() }?.takeIf { bon.modele.isBlank() }
                ).joinToString(" • ")

                if (modelLine.isNotBlank() || bon.serie.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = modelLine.ifBlank { "Équipement" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (bon.serie.isNotBlank()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "S/N: ${bon.serie}",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMono,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!selectionMode) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = onPdf,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bon_pdf_${bon.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("PDF")
                        }
                        TextButton(
                            onClick = onShare,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bon_share_${bon.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Partager")
                        }
                        TextButton(
                            onClick = onDuplicate,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bon_duplicate_${bon.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Dupliquer")
                        }
                    }
                }
            }
        }
    }
}
