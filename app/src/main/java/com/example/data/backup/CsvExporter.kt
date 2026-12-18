package com.example.data.backup

import com.example.domain.model.Bon
import com.example.util.DateUtils

object CsvExporter {

    fun buildRegisterCsvBytes(bons: List<Bon>): ByteArray {
        val sb = StringBuilder()
        sb.append(
            listOf(
                "N° Bon",
                "Type",
                "Options",
                "Organisme",
                "Service",
                "Responsable",
                "Adresse",
                "Date d'appel",
                "Marché N°",
                "Bon de commande N°",
                "Désignation",
                "Marque",
                "Modèle",
                "N° Série",
                "INV N°",
                "Date Début",
                "Date Fin",
                "Heure Début",
                "Heure Fin",
                "Description de la panne",
                "Résolution de la panne",
                "Pièces de rechange",
                "Technicien"
            ).joinToString(";") { escapeCell(it) }
        ).append("\r\n")

        bons.sortedByDescending { it.id.toIntOrNull() ?: 0 }.forEach { bon ->
            val piecesSummary = bon.pieces.joinToString(" | ") { p ->
                listOf(p.q, p.d, p.r).filter { it.isNotBlank() }.joinToString(" ")
            }
            val row = listOf(
                bon.id,
                bon.kind.labelFr,
                bon.flags.joinToString(" "),
                bon.organisme,
                bon.service,
                bon.responsable,
                bon.adresse,
                DateUtils.formatDisplay(bon.dateAppel).ifBlank { bon.dateAppel },
                bon.marche,
                bon.bc,
                bon.designation,
                bon.marque,
                bon.modele,
                bon.serie,
                bon.inv,
                DateUtils.formatDisplay(bon.debut),
                DateUtils.formatDisplay(bon.fin),
                bon.hDebut,
                bon.hFin,
                bon.panne,
                bon.resolution,
                piecesSummary,
                bon.tech
            )
            sb.append(row.joinToString(";") { escapeCell(it) }).append("\r\n")
        }

        val bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val contentBytes = sb.toString().toByteArray(Charsets.UTF_8)
        return bom + contentBytes
    }

    private fun escapeCell(value: String): String {
        val clean = value.replace("\r\n", "\n").replace("\r", "\n")
        return if (clean.contains(';') || clean.contains('"') || clean.contains('\n')) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}
