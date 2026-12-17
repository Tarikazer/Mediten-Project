package com.example.data.backup

import com.example.domain.model.BackupPayload
import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.domain.model.PieceItem
import com.example.domain.model.Planning
import com.example.domain.model.PlanningDevice
import com.example.domain.model.PlanningVisit
import com.example.util.DateUtils
import org.json.JSONArray
import org.json.JSONObject

object BackupJsonCodec {

    private const val EXPECTED_FORMAT = "mediten-bons"

    fun parse(jsonText: String): Result<BackupPayload> {
        return try {
            val root = JSONObject(jsonText)
            val format = root.optString("format", "")
            if (format != EXPECTED_FORMAT) {
                return Result.failure(
                    IllegalArgumentException("Format de fichier invalide (attendu : \"$EXPECTED_FORMAT\").")
                )
            }
            val version = root.optInt("version", 1)
            val exportDate = root.optString("exportDate", "")
            val counterObj = root.optJSONObject("counter")
            val counterLast = counterObj?.optInt("last", 0) ?: 0

            val bonsArray = root.optJSONArray("bons") ?: JSONArray()
            val bons = buildList {
                for (i in 0 until bonsArray.length()) {
                    val obj = bonsArray.optJSONObject(i) ?: continue
                    val rawId = obj.optString("id", "").trim()
                    if (rawId.isBlank()) continue
                    val normalizedId = rawId.toIntOrNull()?.let {
                        it.toString().padStart(7, '0')
                    } ?: rawId
                    add(parseBon(obj, normalizedId))
                }
            }

            val planningsArray = root.optJSONArray("plannings") ?: JSONArray()
            val plannings = buildList {
                for (i in 0 until planningsArray.length()) {
                    val obj = planningsArray.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    if (id.isBlank()) continue
                    add(parsePlanning(obj, id))
                }
            }

            Result.success(
                BackupPayload(
                    format = format,
                    version = version,
                    exportDate = exportDate,
                    counterLast = counterLast,
                    bons = bons,
                    plannings = plannings
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Impossible de lire le fichier JSON : ${e.message}"))
        }
    }

    fun encode(counterLast: Int, bons: List<Bon>, plannings: List<Planning>): String {
        val root = JSONObject()
        root.put("format", EXPECTED_FORMAT)
        root.put("version", 1)
        root.put("exportDate", DateUtils.todayIso())
        root.put("counter", JSONObject().apply { put("last", counterLast) })

        val bonsArr = JSONArray()
        bons.sortedBy { it.id.toIntOrNull() ?: Int.MAX_VALUE }.forEach { bon ->
            bonsArr.put(encodeBon(bon))
        }
        root.put("bons", bonsArr)

        val planningsArr = JSONArray()
        plannings.sortedBy { it.id }.forEach { planning ->
            planningsArr.put(encodePlanning(planning))
        }
        root.put("plannings", planningsArr)

        return root.toString(1)
    }

    fun parsePieces(json: String): List<PieceItem> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val qVal = when (val raw = o.opt("q")) {
                        null, JSONObject.NULL -> ""
                        is Number -> raw.toString()
                        else -> raw.toString()
                    }
                    add(
                        PieceItem(
                            q = qVal,
                            d = o.optString("d", ""),
                            r = o.optString("r", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodePieces(pieces: List<PieceItem>): String {
        val arr = JSONArray()
        pieces.take(12).forEach { p ->
            arr.put(JSONObject().apply {
                put("q", p.q)
                put("d", p.d)
                put("r", p.r)
            })
        }
        return arr.toString()
    }

    fun parseStringList(json: String): List<String> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i, "").trim()
                    if (s.isNotEmpty()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeStringList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }

    fun parseDevices(json: String): List<PlanningDevice> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PlanningDevice(
                            designation = o.optString("designation", ""),
                            marque = o.optString("marque", ""),
                            modele = o.optString("modele", ""),
                            serie = o.optString("serie", ""),
                            inv = o.optString("inv", ""),
                            service = o.optString("service", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeDevices(devices: List<PlanningDevice>): String {
        val arr = JSONArray()
        devices.forEach { d ->
            arr.put(JSONObject().apply {
                put("designation", d.designation)
                put("inv", d.inv)
                put("marque", d.marque)
                put("modele", d.modele)
                put("serie", d.serie)
                put("service", d.service)
            })
        }
        return arr.toString()
    }

    fun parseVisits(json: String): List<PlanningVisit> {
        if (json.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val nVal = if (o.has("n") && !o.isNull("n")) o.optInt("n") else null
                    add(
                        PlanningVisit(
                            du = o.optString("du", ""),
                            au = o.optString("au", ""),
                            fait = o.optBoolean("fait", false),
                            n = nVal
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeVisits(visits: List<PlanningVisit>): String {
        val arr = JSONArray()
        visits.forEach { v ->
            arr.put(JSONObject().apply {
                put("au", v.au)
                put("du", v.du)
                put("fait", v.fait)
                if (v.n != null) put("n", v.n)
            })
        }
        return arr.toString()
    }

    private fun parseBon(obj: JSONObject, id: String): Bon {
        val flagsArr = obj.optJSONArray("flags") ?: JSONArray()
        val flags = buildList {
            for (i in 0 until flagsArr.length()) {
                val f = flagsArr.optString(i, "").trim()
                if (f.isNotEmpty()) add(f)
            }
        }
        val piecesArr = obj.optJSONArray("pieces") ?: JSONArray()
        val pieces = parsePieces(piecesArr.toString())

        return Bon(
            id = id,
            kind = BonKind.fromApi(obj.optString("kind", "PREVENTIF")),
            flags = flags,
            organisme = obj.optString("organisme", ""),
            service = obj.optString("service", ""),
            responsable = obj.optString("responsable", ""),
            adresse = obj.optString("adresse", ""),
            dateAppel = obj.optString("dateAppel", ""),
            marche = obj.optString("marche", ""),
            bc = obj.optString("bc", ""),
            designation = obj.optString("designation", ""),
            marque = obj.optString("marque", ""),
            modele = obj.optString("modele", ""),
            serie = obj.optString("serie", ""),
            inv = obj.optString("inv", ""),
            debut = obj.optString("debut", ""),
            fin = obj.optString("fin", ""),
            hDebut = obj.optString("hDebut", ""),
            hFin = obj.optString("hFin", ""),
            panne = obj.optString("panne", ""),
            resolution = obj.optString("resolution", ""),
            pieces = pieces,
            tech = obj.optString("tech", "")
        )
    }

    private fun encodeBon(bon: Bon): JSONObject {
        return JSONObject().apply {
            put("id", bon.id)
            put("adresse", bon.adresse)
            put("bc", bon.bc)
            put("dateAppel", bon.dateAppel)
            put("debut", bon.debut)
            put("designation", bon.designation)
            put("fin", bon.fin)
            put("flags", JSONArray(bon.flags))
            put("hDebut", bon.hDebut)
            put("hFin", bon.hFin)
            put("inv", bon.inv)
            put("kind", bon.kind.apiValue)
            put("marche", bon.marche)
            put("marque", bon.marque)
            put("modele", bon.modele)
            put("organisme", bon.organisme)
            put("panne", bon.panne)
            put("pieces", JSONArray(encodePieces(bon.pieces)))
            put("resolution", bon.resolution)
            put("responsable", bon.responsable)
            put("serie", bon.serie)
            put("service", bon.service)
            put("tech", bon.tech)
        }
    }

    private fun parsePlanning(obj: JSONObject, id: String): Planning {
        val devicesArr = obj.optJSONArray("devices") ?: JSONArray()
        val visitsArr = obj.optJSONArray("visits") ?: JSONArray()
        return Planning(
            id = id,
            organisme = obj.optString("organisme", ""),
            adresse = obj.optString("adresse", ""),
            marche = obj.optString("marche", ""),
            devices = parseDevices(devicesArr.toString()),
            visits = parseVisits(visitsArr.toString())
        )
    }

    private fun encodePlanning(planning: Planning): JSONObject {
        return JSONObject().apply {
            put("id", planning.id)
            put("adresse", planning.adresse)
            put("devices", JSONArray(encodeDevices(planning.devices)))
            put("marche", planning.marche)
            put("organisme", planning.organisme)
            put("visits", JSONArray(encodeVisits(planning.visits)))
        }
    }
}
