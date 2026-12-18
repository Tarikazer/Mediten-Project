package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.domain.model.ImportPreview
import com.example.domain.model.formatBonId
import com.example.ui.theme.IbmPlexMono
import com.example.ui.theme.WebRed
import com.example.ui.theme.WebRedDark
import com.example.util.DateUtils

@Composable
fun BonsScreen(
    bons: List<Bon>,
    nextBonNumber: Int,
    highestExistingBonNumber: Int,
    importPreview: ImportPreview?,
    onOpenBon: (Bon) -> Unit,
    onExportCsv: () -> Unit,
    onSetNextNumber: (Int, onResult: (Result<Unit>) -> Unit) -> Unit,
    onPickImportJson: () -> Unit,
    onPickExportJson: () -> Unit,
    onConfirmImport: () -> Unit,
    onDismissImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var nextNumberExpanded by remember { mutableStateOf(false) }
    var nextNumberInput by remember { mutableStateOf(nextBonNumber.toString()) }
    var nextNumberError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(nextBonNumber) {
        nextNumberInput = nextBonNumber.toString()
    }

    val filteredBons = remember(bons, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) bons
        else bons.filter { bon ->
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Rechercher : N°, hôpital, service, N° série, INV, marché…",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Effacer")
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bons_search_input")
                )
            }

            if (filteredBons.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (bons.isEmpty()) "Aucun bon enregistré" else "Aucun bon trouvé",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                // One bordered list, one row per bon, separated by thin line, no card per row
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            filteredBons.forEachIndexed { idx, bon ->
                                BonRegisterRow(
                                    bon = bon,
                                    onClick = { onOpenBon(bon) }
                                )
                                if (idx < filteredBons.lastIndex) {
                                    HorizontalDivider(
                                        thickness = 1.dp,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Under the list: Export CSV + Collapsible Changer le prochain numéro + JSON backup
            item {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onExportCsv,
                        enabled = bons.isNotEmpty(),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("export_csv_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileUpload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Exporter le registre (.csv)")
                    }

                    // Collapsible "Changer le prochain numéro"
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { nextNumberExpanded = !nextNumberExpanded }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Changer le prochain numéro (actuel : ${formatBonId(nextBonNumber)})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (nextNumberExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = nextNumberExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        OutlinedTextField(
                                            value = nextNumberInput,
                                            onValueChange = { raw ->
                                                nextNumberInput = raw.filter { it.isDigit() }
                                                nextNumberError = null
                                            },
                                            label = { Text("Prochain numéro") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(6.dp),
                                            isError = nextNumberError != null,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("next_number_input")
                                        )
                                        Button(
                                            onClick = {
                                                val parsed = nextNumberInput.toIntOrNull()
                                                if (parsed == null || parsed <= 0) {
                                                    nextNumberError = "Numéro invalide."
                                                    return@Button
                                                }
                                                onSetNextNumber(parsed) { res ->
                                                    res.onFailure { err ->
                                                        nextNumberError = err.message
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                                            modifier = Modifier
                                                .heightIn(min = 52.dp)
                                                .testTag("apply_next_number_button")
                                        ) {
                                            Text("Appliquer")
                                        }
                                    }
                                    if (nextNumberError != null) {
                                        Text(
                                            text = nextNumberError!!,
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    } else {
                                        Text(
                                            text = "Dernier bon existant : ${if (highestExistingBonNumber > 0) formatBonId(highestExistingBonNumber) else "Aucun"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // JSON Import / Export kept accessible
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onPickImportJson,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("import_json_button")
                        ) {
                            Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Importer (.json)", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onPickExportJson,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_json_button")
                        ) {
                            Icon(Icons.Outlined.FileUpload, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sauvegarde (.json)", maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    importPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissImport,
            shape = RoundedCornerShape(8.dp),
            title = { Text("Confirmer l'importation ?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Les identifiants existants seront conservés inchangés et ignorés.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "• ${preview.newBonsCount} nouveau(x) bon(s) (${preview.skippedBonsCount} ignoré(s))",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• ${preview.newPlanningsCount} nouveau(x) planning(s) (${preview.skippedPlanningsCount} ignoré(s))",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "• Compteur du fichier : ${preview.payload.counterLast}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = IbmPlexMono
                    )
                }
            },
            confirmButton = {
                Button(onClick = onConfirmImport, shape = RoundedCornerShape(6.dp)) {
                    Text("Importer")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissImport) {
                    Text("Annuler")
                }
            }
        )
    }
}

@Composable
private fun BonRegisterRow(
    bon: Bon,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val dechargeColor = if (isDark) WebRedDark else WebRed
    val dateStr = DateUtils.formatDisplay(bon.debut.ifBlank { bon.fin }).ifBlank { "—" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("bon_row_${bon.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Number in blue IBM Plex Mono semi-bold
        Text(
            text = bon.id,
            fontFamily = IbmPlexMono,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.primary
        )

        // 2. Date (dd/MM/yyyy) in grey with small type label under it (Décharge in red)
        Column(modifier = Modifier.width(78.dp)) {
            Text(
                text = dateStr,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = bon.kind.labelFr,
                fontSize = 11.sp,
                fontWeight = if (bon.kind == BonKind.DECHARGE) FontWeight.Bold else FontWeight.Medium,
                color = if (bon.kind == BonKind.DECHARGE) dechargeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        // 3. Organisme with service in grey under it
        Column(modifier = Modifier.weight(1.2f)) {
            Text(
                text = bon.organisme.ifBlank { "—" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bon.service.isNotBlank()) {
                Text(
                    text = bon.service,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 4. Right: "modele · serie" with "INV xxx" in grey under it
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.End
        ) {
            val modelSerie = listOfNotNull(
                bon.modele.takeIf { it.isNotBlank() },
                bon.serie.takeIf { it.isNotBlank() }
            ).joinToString(" · ").ifBlank { bon.designation.ifBlank { "—" } }

            Text(
                text = modelSerie,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = IbmPlexMono,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (bon.inv.isNotBlank()) {
                Text(
                    text = "INV ${bon.inv}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
