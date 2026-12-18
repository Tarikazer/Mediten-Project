package com.example.data.backup

import android.content.Context
import com.example.domain.model.BonKind
import com.example.domain.model.PieceItem
import com.example.domain.model.PlanningDevice
import org.json.JSONArray
import org.json.JSONObject

data class InterventionTemplate(
    val id: String,
    val name: String,
    val kind: BonKind,
    val flags: List<String>,
    val organisme: String,
    val service: String,
    val responsable: String,
    val adresse: String,
    val dateAppel: String,
    val marche: String,
    val bc: String,
    val devices: List<PlanningDevice>,
    val panne: String,
    val resolution: String,
    val pieces: List<PieceItem>,
    val tech: String
)

class TemplateStore(context: Context) {
    private val prefs = context.getSharedPreferences("mediten_templates_prefs", Context.MODE_PRIVATE)

    fun loadTemplates(): List<InterventionTemplate> {
        val raw = prefs.getString(KEY_TEMPLATES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        InterventionTemplate(
                            id = o.optString("id", ""),
                            name = o.optString("name", ""),
                            kind = BonKind.fromApi(o.optString("kind", "PREVENTIF")),
                            flags = BackupJsonCodec.parseStringList(o.optString("flags", "[]")),
                            organisme = o.optString("organisme", ""),
                            service = o.optString("service", ""),
                            responsable = o.optString("responsable", ""),
                            adresse = o.optString("adresse", ""),
                            dateAppel = o.optString("dateAppel", ""),
                            marche = o.optString("marche", ""),
                            bc = o.optString("bc", ""),
                            devices = BackupJsonCodec.parseDevices(o.optString("devices", "[]")),
                            panne = o.optString("panne", ""),
                            resolution = o.optString("resolution", ""),
                            pieces = BackupJsonCodec.parsePieces(o.optString("pieces", "[]")),
                            tech = o.optString("tech", "")
                        )
                    )
                }
            }.filter { it.id.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    fun saveTemplates(list: List<InterventionTemplate>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("kind", t.kind.apiValue)
                    put("flags", BackupJsonCodec.encodeStringList(t.flags))
                    put("organisme", t.organisme)
                    put("service", t.service)
                    put("responsable", t.responsable)
                    put("adresse", t.adresse)
                    put("dateAppel", t.dateAppel)
                    put("marche", t.marche)
                    put("bc", t.bc)
                    put("devices", BackupJsonCodec.encodeDevices(t.devices))
                    put("panne", t.panne)
                    put("resolution", t.resolution)
                    put("pieces", BackupJsonCodec.encodePieces(t.pieces))
                    put("tech", t.tech)
                }
            )
        }
        prefs.edit().putString(KEY_TEMPLATES, arr.toString()).apply()
    }

    companion object {
        private const val KEY_TEMPLATES = "templates_json"
    }
}
