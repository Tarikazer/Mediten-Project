package com.example

import com.example.data.backup.BackupJsonCodec
import com.example.domain.DomainLogic
import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.domain.model.Planning
import com.example.domain.model.PlanningDevice
import com.example.domain.model.PlanningVisit
import com.example.domain.model.VisitStatus
import com.example.domain.model.formatBonId
import com.example.domain.model.normalizeSerial
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MeditenLogicTest {

    @Test
    fun formatBonId_padsToSevenDigits() {
        assertEquals("0000294", formatBonId(294))
        assertEquals("0000001", formatBonId(1))
    }

    @Test
    fun visitStatus_autoDetectsFaiteWhenAllDevicesHavePreventifBonInWindow() {
        val planning = Planning(
            id = "03-2026",
            organisme = "CHP DRIOUCH",
            marche = "03/2026",
            devices = listOf(
                PlanningDevice(designation = "A15", serie = "8310 54657"),
                PlanningDevice(designation = "URIT", serie = "61005674")
            ),
            visits = listOf(
                PlanningVisit(du = "2026-12-07", au = "2026-12-11", fait = false, n = 4),
                PlanningVisit(du = "2026-12-20", au = "2026-12-25", fait = false, n = null)
            )
        )
        val bons = listOf(
            Bon(
                id = "0000277",
                kind = BonKind.PREVENTIF,
                serie = "831054657", // spaces removed
                debut = "2026-12-09"
            ),
            Bon(
                id = "0000279",
                kind = BonKind.PREVENTIF,
                serie = "61005674",
                debut = "2026-12-25" // within au + 14 days
            )
        )

        val statuses = DomainLogic.computeVisitStatuses(planning, bons, todayIso = "2026-12-17")
        assertEquals(2, statuses.size)
        assertEquals(4, statuses[0].displayNumber)
        assertEquals(VisitStatus.FAITE, statuses[0].status)
        assertEquals(2, statuses[0].matchedBonsCount)

        // Second visit has only 1/2 bons (831054657 is 2026-12-09 which is du - 11 days -> outside du - 7d)
        assertEquals(2, statuses[1].displayNumber)
        assertEquals(VisitStatus.A_VENIR, statuses[1].status)
        assertEquals(1, statuses[1].matchedBonsCount)
    }

    @Test
    fun visitStatus_aConfirmerWhenPastAuAndNotComplete() {
        val planning = Planning(
            id = "p1",
            devices = listOf(PlanningDevice(serie = "ABC")),
            visits = listOf(PlanningVisit(du = "2026-11-01", au = "2026-11-05", fait = false))
        )
        val statuses = DomainLogic.computeVisitStatuses(planning, emptyList(), todayIso = "2026-12-17")
        assertEquals(VisitStatus.A_CONFIRMER, statuses.first().status)
    }

    @Test
    fun serialIndex_mergesFromPlanningsAndBonsNewestFirst() {
        val plannings = listOf(
            Planning(
                id = "p1",
                devices = listOf(
                    PlanningDevice(
                        designation = "Automate",
                        marque = "ERBA",
                        modele = "ELITE 3",
                        serie = "961923",
                        inv = "357",
                        service = ""
                    )
                )
            )
        )
        val bons = listOf(
            Bon(
                id = "0000241",
                designation = "Automate d'hematologie",
                marque = "ERBA",
                modele = "ELITE 3",
                serie = " 961923 ",
                inv = "357",
                service = "Laboratoire"
            )
        )
        val index = DomainLogic.buildSerialIndex(bons, plannings)
        val entry = index["961923"]
        assertEquals("Automate d'hematologie", entry?.designation)
        assertEquals("Laboratoire", entry?.service)
    }

    @Test
    fun dateUtils_formatsAndAddsDays() {
        assertEquals("17/12/2026", DateUtils.formatDisplay("2026-12-17"))
        assertEquals("2026-12-10", DateUtils.addDaysIso("2026-12-17", -7))
        assertEquals("abc123", normalizeSerial(" AbC 123 "))
    }

    @Test
    fun csvExporter_usesBomAndSemicolons() {
        val bytes = com.example.data.backup.CsvExporter.buildRegisterCsvBytes(
            listOf(
                Bon(
                    id = "0000294",
                    kind = BonKind.PREVENTIF,
                    organisme = "CHP;TEST",
                    debut = "2026-12-18",
                    tech = "KADIM Zakaria"
                )
            )
        )
        assertEquals(0xEF.toByte(), bytes[0])
        assertEquals(0xBB.toByte(), bytes[1])
        assertEquals(0xBF.toByte(), bytes[2])
        val text = String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        assertTrue(text.contains("N° Bon;Type;"))
        assertTrue(text.contains("0000294;Préventif;"))
        assertTrue(text.contains("\"CHP;TEST\""))
    }
}
