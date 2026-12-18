package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Planning
import com.example.domain.model.VisitComputedStatus
import com.example.domain.model.VisitStatus
import com.example.ui.theme.WebBlueDark
import com.example.ui.theme.WebBlueLight
import com.example.ui.theme.WebBlueSoftDark
import com.example.ui.theme.WebBlueSoftLight
import com.example.ui.theme.WebGreen
import com.example.ui.theme.WebGreenBgDark
import com.example.ui.theme.WebGreenBgLight
import com.example.ui.theme.WebGreenDark
import com.example.ui.theme.WebRed
import com.example.ui.theme.WebRedBgDark
import com.example.ui.theme.WebRedBgLight
import com.example.ui.theme.WebRedDark
import com.example.util.DateUtils

@Composable
fun PlanningScreen(
    plannings: List<Planning>,
    visitStatusesByPlanning: Map<String, List<VisitComputedStatus>>,
    onToggleVisitFait: (planningId: String, visitIndex: Int) -> Unit,
    onCreateBonsFromPlanning: (Planning) -> Unit,
    modifier: Modifier = Modifier
) {
    val sortedPlannings = remember(plannings) {
        plannings.sortedBy { it.organisme.trim().lowercase() }
    }
    val expandedDevicesMap = remember { mutableStateMapOf<String, Boolean>() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        if (sortedPlannings.isEmpty()) {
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
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Aucun planning enregistré",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 920.dp)
            ) {
                items(sortedPlannings, key = { it.id }) { planning ->
                    val isExpanded = expandedDevicesMap[planning.id] == true
                    val statuses = visitStatusesByPlanning[planning.id].orEmpty()
                    PlanningWebCard(
                        planning = planning,
                        visitStatuses = statuses,
                        devicesExpanded = isExpanded,
                        onToggleDevices = { expandedDevicesMap[planning.id] = !isExpanded },
                        onToggleVisit = { idx -> onToggleVisitFait(planning.id, idx) },
                        onCreateBons = { onCreateBonsFromPlanning(planning) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanningWebCard(
    planning: Planning,
    visitStatuses: List<VisitComputedStatus>,
    devicesExpanded: Boolean,
    onToggleDevices: () -> Unit,
    onToggleVisit: (Int) -> Unit,
    onCreateBons: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("planning_card_${planning.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // 1. Organisme bold (15sp) + Marché N° ... muted (13sp)
            Text(
                text = planning.organisme.ifBlank { "Organisme" },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Marché N° ${planning.marche.ifBlank { "—" }}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 2. Visit boxes: 4 side by side on wide screen, 2x2 on phone
            if (visitStatuses.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = if (maxWidth >= 560.dp) 4 else 2
                    val rows = visitStatuses.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowItems.forEach { vs ->
                                    VisitBox(
                                        status = vs,
                                        onClick = { onToggleVisit(vs.index) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 3. Collapsible line "N appareils"
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onToggleDevices)
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val n = planning.devices.size
                Text(
                    text = if (n <= 1) "$n appareil" else "$n appareils",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = if (devicesExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (devicesExpanded) "Masquer" else "Afficher",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = devicesExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    planning.devices.forEach { d ->
                        val line = listOfNotNull(
                            d.designation.takeIf { it.isNotBlank() },
                            d.marque.takeIf { it.isNotBlank() },
                            d.modele.takeIf { it.isNotBlank() },
                            d.serie.takeIf { it.isNotBlank() }?.let { "SN $it" },
                            d.inv.takeIf { it.isNotBlank() }?.let { "INV $it" }
                        ).joinToString(" · ")
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // 4. Bottom right filled blue button "Faire les N bons" ("Faire le bon" if 1)
            val deviceCount = planning.devices.size
            val buttonLabel = if (deviceCount == 1) "Faire le bon" else "Faire les $deviceCount bons"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onCreateBons,
                    enabled = deviceCount > 0,
                    shape = RoundedCornerShape(6.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("create_bons_planning_${planning.id}")
                ) {
                    Text(
                        text = if (deviceCount == 0) "Aucun appareil" else buttonLabel,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun VisitBox(
    status: VisitComputedStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val (borderCol, textCol, bgCol) = when (status.status) {
        VisitStatus.FAITE -> if (isDark) {
            Triple(WebGreenDark, WebGreenDark, WebGreenBgDark)
        } else {
            Triple(WebGreen, WebGreen, WebGreenBgLight)
        }
        VisitStatus.EN_COURS -> if (isDark) {
            Triple(WebBlueDark, WebBlueDark, WebBlueSoftDark)
        } else {
            Triple(WebBlueLight, WebBlueLight, WebBlueSoftLight)
        }
        VisitStatus.A_CONFIRMER -> if (isDark) {
            Triple(WebRedDark, WebRedDark, WebRedBgDark)
        } else {
            Triple(WebRed, WebRed, WebRedBgLight)
        }
        VisitStatus.A_VENIR -> Triple(
            MaterialTheme.colorScheme.outline,
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant
        )
    }

    val statusBase = when (status.status) {
        VisitStatus.FAITE -> "✓ Faite"
        VisitStatus.EN_COURS -> "En cours"
        VisitStatus.A_VENIR -> "À venir"
        VisitStatus.A_CONFIRMER -> "À confirmer"
    }
    val statusLine = if (status.matchedBonsCount > 0) {
        "$statusBase · ${status.matchedBonsCount}/${status.totalDevicesCount} bons"
    } else {
        statusBase
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgCol)
            .border(1.dp, borderCol, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "Préventive ${status.displayNumber}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = DateUtils.formatRange(status.visit.du, status.visit.au).ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = statusLine,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = textCol,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
