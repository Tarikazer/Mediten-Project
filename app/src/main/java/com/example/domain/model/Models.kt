package com.example.domain.model

enum class BonKind(val apiValue: String, val labelFr: String) {
    PREVENTIF("PREVENTIF", "Préventif"),
    CURATIF("CURATIF", "Curatif"),
    DECHARGE("DECHARGE", "Décharge");

    companion object {
        fun fromApi(value: String): BonKind =
            entries.firstOrNull { it.apiValue.equals(value.trim(), ignoreCase = true) } ?: PREVENTIF
    }
}

enum class BonFlag(val code: String, val descriptionFr: String) {
    SC("SC", "Sous Contrat"),
    SG("SG", "Sous Garantie"),
    TT("TT", "Travaux Terminés"),
    TE("TE", "Travaux En Cours"),
    INST("INST", "Installation"),
    FOR("FOR", "Formation");

    companion object {
        val allCodes = entries.map { it.code }
    }
}

data class PieceItem(
    val q: String = "",
    val d: String = "",
    val r: String = ""
)

data class Bon(
    val id: String,
    val kind: BonKind = BonKind.PREVENTIF,
    val flags: List<String> = listOf("SC", "TT"),
    val organisme: String = "",
    val service: String = "",
    val responsable: String = "",
    val adresse: String = "",
    val dateAppel: String = "",
    val marche: String = "",
    val bc: String = "",
    val designation: String = "",
    val marque: String = "",
    val modele: String = "",
    val serie: String = "",
    val inv: String = "",
    val debut: String = "",
    val fin: String = "",
    val hDebut: String = "",
    val hFin: String = "",
    val panne: String = "",
    val resolution: String = "",
    val pieces: List<PieceItem> = emptyList(),
    val tech: String = ""
)

data class PlanningDevice(
    val designation: String = "",
    val marque: String = "",
    val modele: String = "",
    val serie: String = "",
    val inv: String = "",
    val service: String = ""
)

data class PlanningVisit(
    val du: String = "",
    val au: String = "",
    val fait: Boolean = false,
    val n: Int? = null
)

data class Planning(
    val id: String,
    val organisme: String = "",
    val adresse: String = "",
    val marche: String = "",
    val devices: List<PlanningDevice> = emptyList(),
    val visits: List<PlanningVisit> = emptyList()
)

data class CounterState(
    val last: Int = 0,
    val lastTech: String = ""
)

enum class VisitStatus(val labelFr: String) {
    FAITE("Faite"),
    A_VENIR("À venir"),
    EN_COURS("En cours"),
    A_CONFIRMER("À confirmer")
}

data class VisitComputedStatus(
    val visit: PlanningVisit,
    val index: Int,
    val displayNumber: Int,
    val status: VisitStatus,
    val matchedBonsCount: Int,
    val totalDevicesCount: Int
)

data class BackupPayload(
    val format: String,
    val version: Int,
    val exportDate: String,
    val counterLast: Int,
    val bons: List<Bon>,
    val plannings: List<Planning>
)

data class ImportPreview(
    val payload: BackupPayload,
    val newBonsCount: Int,
    val skippedBonsCount: Int,
    val newPlanningsCount: Int,
    val skippedPlanningsCount: Int
)

data class ImportResult(
    val importedBons: Int,
    val skippedBons: Int,
    val importedPlannings: Int,
    val skippedPlannings: Int,
    val newCounterLast: Int
)

fun formatBonId(number: Int): String = number.coerceAtLeast(0).toString().padStart(7, '0')

fun normalizeSerial(serial: String): String =
    serial.replace(Regex("\\s+"), "").lowercase()
