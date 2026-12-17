package com.example.domain

import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.domain.model.Planning
import com.example.domain.model.PlanningDevice
import com.example.domain.model.VisitComputedStatus
import com.example.domain.model.VisitStatus
import com.example.domain.model.normalizeSerial
import com.example.util.DateUtils

object DomainLogic {

    fun computeVisitStatuses(
        planning: Planning,
        allBons: List<Bon>,
        todayIso: String = DateUtils.todayIso()
    ): List<VisitComputedStatus> {
        val preventiveBons = allBons.filter { it.kind == BonKind.PREVENTIF }
        val deviceSerials = planning.devices.map { normalizeSerial(it.serie) }

        return planning.visits.mapIndexed { index, visit ->
            val displayNumber = visit.n ?: (index + 1)
            val windowStart = DateUtils.addDaysIso(visit.du, -7)
            val windowEnd = DateUtils.addDaysIso(visit.au, 14)

            val matchedCount = if (windowStart != null && windowEnd != null && deviceSerials.isNotEmpty()) {
                deviceSerials.count { devSerial ->
                    devSerial.isNotEmpty() && preventiveBons.any { bon ->
                        normalizeSerial(bon.serie) == devSerial &&
                            DateUtils.isDateBetweenInclusive(bon.debut, windowStart, windowEnd)
                    }
                }
            } else {
                0
            }

            val allDevicesHaveBon = planning.devices.isNotEmpty() && matchedCount == planning.devices.size
            val status = when {
                visit.fait || allDevicesHaveBon -> VisitStatus.FAITE
                visit.du.isNotBlank() && todayIso < visit.du -> VisitStatus.A_VENIR
                visit.au.isNotBlank() && todayIso > visit.au -> VisitStatus.A_CONFIRMER
                else -> VisitStatus.EN_COURS
            }

            VisitComputedStatus(
                visit = visit,
                index = index,
                displayNumber = displayNumber,
                status = status,
                matchedBonsCount = matchedCount,
                totalDevicesCount = planning.devices.size
            )
        }
    }

    /**
     * Builds a lookup map of normalized serial number -> best-known device details
     * from previous bons (newest first) and plannings.
     */
    fun buildSerialIndex(bons: List<Bon>, plannings: List<Planning>): Map<String, PlanningDevice> {
        val result = LinkedHashMap<String, PlanningDevice>()

        // Plannings first as baseline, then newer bons override/enrich
        for (planning in plannings) {
            for (dev in planning.devices) {
                val key = normalizeSerial(dev.serie)
                if (key.isEmpty()) continue
                val existing = result[key]
                if (existing == null) {
                    result[key] = dev
                } else {
                    result[key] = existing.copy(
                        designation = existing.designation.ifBlank { dev.designation },
                        marque = existing.marque.ifBlank { dev.marque },
                        modele = existing.modele.ifBlank { dev.modele },
                        inv = existing.inv.ifBlank { dev.inv },
                        service = existing.service.ifBlank { dev.service }
                    )
                }
            }
        }

        // Process bons from oldest to newest so newest wins for non-blank fields
        val bonsChronological = bons.sortedBy { it.id.toIntOrNull() ?: 0 }
        for (bon in bonsChronological) {
            val key = normalizeSerial(bon.serie)
            if (key.isEmpty()) continue
            val existing = result[key]
            val fromBon = PlanningDevice(
                designation = bon.designation,
                marque = bon.marque,
                modele = bon.modele,
                serie = bon.serie,
                inv = bon.inv,
                service = bon.service
            )
            result[key] = if (existing == null) {
                fromBon
            } else {
                PlanningDevice(
                    designation = fromBon.designation.ifBlank { existing.designation },
                    marque = fromBon.marque.ifBlank { existing.marque },
                    modele = fromBon.modele.ifBlank { existing.modele },
                    serie = fromBon.serie.ifBlank { existing.serie },
                    inv = fromBon.inv.ifBlank { existing.inv },
                    service = fromBon.service.ifBlank { existing.service }
                )
            }
        }

        return result
    }
}
