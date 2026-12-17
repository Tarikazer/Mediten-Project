package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.Planning
import com.example.domain.model.PlanningDevice
import com.example.domain.model.PlanningVisit
import com.example.ui.components.DatePickerField
import com.example.util.DateUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanningFormScreen(
    existingPlanning: Planning?,
    onSave: (Planning) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var organisme by remember { mutableStateOf(existingPlanning?.organisme ?: "") }
    var marche by remember { mutableStateOf(existingPlanning?.marche ?: "") }
    var adresse by remember { mutableStateOf(existingPlanning?.adresse ?: "") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val devices = remember {
        mutableStateListOf<PlanningDevice>().apply {
            if (existingPlanning != null && existingPlanning.devices.isNotEmpty()) {
                addAll(existingPlanning.devices)
            } else if (existingPlanning == null) {
                add(PlanningDevice())
            }
        }
    }

    val visits = remember {
        mutableStateListOf<PlanningVisit>().apply {
            if (existingPlanning != null) {
                addAll(existingPlanning.visits)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingPlanning == null) "Nouveau planning" else "Modifier le planning",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("planning_form_back")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Retour"
                        )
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
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                    ) {
                        Text("Annuler")
                    }
                    Button(
                        onClick = {
                            if (organisme.isBlank()) {
                                validationError = "Veuillez saisir le nom de l'organisme."
                                return@Button
                            }
                            val cleanedDevices = devices.filter {
                                it.designation.isNotBlank() || it.serie.isNotBlank() || it.modele.isNotBlank()
                            }
                            val finalId = existingPlanning?.id ?: run {
                                val slug = marche.trim().replace(Regex("[^A-Za-z0-9]+"), "-")
                                    .trim('-')
                                if (slug.isNotEmpty()) "$slug-${UUID.randomUUID().toString().take(4)}"
                                else UUID.randomUUID().toString().take(8)
                            }
                            onSave(
                                Planning(
                                    id = finalId,
                                    organisme = organisme.trim(),
                                    adresse = adresse.trim(),
                                    marche = marche.trim(),
                                    devices = cleanedDevices,
                                    visits = visits.toList()
                                )
                            )
                        },
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 54.dp)
                            .testTag("save_planning_button")
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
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
                .widthIn(max = 720.dp)
        ) {
            if (validationError != null) {
                item {
                    Text(
                        text = validationError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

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
                            text = "Informations du marché",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OutlinedTextField(
                            value = organisme,
                            onValueChange = {
                                organisme = it
                                validationError = null
                            },
                            label = { Text("Organisme *") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("planning_organisme_input")
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = marche,
                                onValueChange = { marche = it },
                                label = { Text("Marché N°") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("planning_marche_input")
                            )
                            OutlinedTextField(
                                value = adresse,
                                onValueChange = { adresse = it },
                                label = { Text("Ville / Adresse") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("planning_adresse_input")
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Équipements (${devices.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = { devices.add(PlanningDevice()) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ajouter appareil")
                    }
                }
            }

            itemsIndexed(devices) { idx, dev ->
                ElevatedCard(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Appareil #${idx + 1}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { devices.removeAt(idx) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Retirer l'appareil",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = dev.designation,
                            onValueChange = { devices[idx] = dev.copy(designation = it) },
                            label = { Text("Désignation") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = dev.marque,
                                onValueChange = { devices[idx] = dev.copy(marque = it) },
                                label = { Text("Marque") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dev.modele,
                                onValueChange = { devices[idx] = dev.copy(modele = it) },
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
                                value = dev.serie,
                                onValueChange = { devices[idx] = dev.copy(serie = it) },
                                label = { Text("N° Série") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dev.inv,
                                onValueChange = { devices[idx] = dev.copy(inv = it) },
                                label = { Text("Inv N°") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = dev.service,
                            onValueChange = { devices[idx] = dev.copy(service = it) },
                            label = { Text("Service") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Visites préventives (${visits.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = {
                            val today = DateUtils.todayIso()
                            val end = DateUtils.addDaysIso(today, 4) ?: today
                            visits.add(
                                PlanningVisit(
                                    du = today,
                                    au = end,
                                    fait = false,
                                    n = visits.size + 1
                                )
                            )
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ajouter visite")
                    }
                }
            }

            itemsIndexed(visits) { idx, visit ->
                ElevatedCard(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Préventive ${visit.n ?: (idx + 1)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Faite", style = MaterialTheme.typography.bodySmall)
                                Spacer(modifier = Modifier.width(6.dp))
                                Switch(
                                    checked = visit.fait,
                                    onCheckedChange = { visits[idx] = visit.copy(fait = it) }
                                )
                                IconButton(onClick = { visits.removeAt(idx) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Delete,
                                        contentDescription = "Supprimer la visite",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            DatePickerField(
                                label = "Du",
                                isoDate = visit.du,
                                onIsoDateChange = { visits[idx] = visit.copy(du = it) },
                                allowClear = false,
                                modifier = Modifier.weight(1f)
                            )
                            DatePickerField(
                                label = "Au",
                                isoDate = visit.au,
                                onIsoDateChange = { visits[idx] = visit.copy(au = it) },
                                allowClear = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = visit.n?.toString() ?: "",
                            onValueChange = { raw ->
                                val parsed = raw.filter { it.isDigit() }.toIntOrNull()
                                visits[idx] = visit.copy(n = parsed)
                            },
                            label = { Text("Numéro de visite (optionnel)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
