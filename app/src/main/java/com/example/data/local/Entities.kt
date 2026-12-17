package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.backup.BackupJsonCodec
import com.example.domain.model.Bon
import com.example.domain.model.BonKind
import com.example.domain.model.CounterState
import com.example.domain.model.Planning

@Entity(tableName = "bons")
data class BonEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val flagsJson: String,
    val organisme: String,
    val service: String,
    val responsable: String,
    val adresse: String,
    val dateAppel: String,
    val marche: String,
    val bc: String,
    val designation: String,
    val marque: String,
    val modele: String,
    val serie: String,
    val inv: String,
    val debut: String,
    val fin: String,
    val hDebut: String,
    val hFin: String,
    val panne: String,
    val resolution: String,
    val piecesJson: String,
    val tech: String
)

@Entity(tableName = "plannings")
data class PlanningEntity(
    @PrimaryKey val id: String,
    val organisme: String,
    val adresse: String,
    val marche: String,
    val devicesJson: String,
    val visitsJson: String
)

@Entity(tableName = "counter")
data class CounterEntity(
    @PrimaryKey val id: Int = 1,
    val last: Int,
    val lastTech: String = ""
)

fun BonEntity.toDomain(): Bon = Bon(
    id = id,
    kind = BonKind.fromApi(kind),
    flags = BackupJsonCodec.parseStringList(flagsJson),
    organisme = organisme,
    service = service,
    responsable = responsable,
    adresse = adresse,
    dateAppel = dateAppel,
    marche = marche,
    bc = bc,
    designation = designation,
    marque = marque,
    modele = modele,
    serie = serie,
    inv = inv,
    debut = debut,
    fin = fin,
    hDebut = hDebut,
    hFin = hFin,
    panne = panne,
    resolution = resolution,
    pieces = BackupJsonCodec.parsePieces(piecesJson),
    tech = tech
)

fun Bon.toEntity(): BonEntity = BonEntity(
    id = id,
    kind = kind.apiValue,
    flagsJson = BackupJsonCodec.encodeStringList(flags),
    organisme = organisme,
    service = service,
    responsable = responsable,
    adresse = adresse,
    dateAppel = dateAppel,
    marche = marche,
    bc = bc,
    designation = designation,
    marque = marque,
    modele = modele,
    serie = serie,
    inv = inv,
    debut = debut,
    fin = fin,
    hDebut = hDebut,
    hFin = hFin,
    panne = panne,
    resolution = resolution,
    piecesJson = BackupJsonCodec.encodePieces(pieces),
    tech = tech
)

fun PlanningEntity.toDomain(): Planning = Planning(
    id = id,
    organisme = organisme,
    adresse = adresse,
    marche = marche,
    devices = BackupJsonCodec.parseDevices(devicesJson),
    visits = BackupJsonCodec.parseVisits(visitsJson)
)

fun Planning.toEntity(): PlanningEntity = PlanningEntity(
    id = id,
    organisme = organisme,
    adresse = adresse,
    marche = marche,
    devicesJson = BackupJsonCodec.encodeDevices(devices),
    visitsJson = BackupJsonCodec.encodeVisits(visits)
)

fun CounterEntity.toDomain(): CounterState = CounterState(last = last, lastTech = lastTech)
