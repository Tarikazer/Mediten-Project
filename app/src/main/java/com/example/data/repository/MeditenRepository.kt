package com.example.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.example.data.backup.BackupJsonCodec
import com.example.data.local.CounterEntity
import com.example.data.local.MeditenDatabase
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.model.BackupPayload
import com.example.domain.model.Bon
import com.example.domain.model.CounterState
import com.example.domain.model.ImportPreview
import com.example.domain.model.ImportResult
import com.example.domain.model.Planning
import com.example.domain.model.formatBonId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class MeditenRepository(private val database: MeditenDatabase) {
    private val bonDao = database.bonDao()
    private val planningDao = database.planningDao()
    private val counterDao = database.counterDao()

    val bons: Flow<List<Bon>> = bonDao.observeAllBons().map { list -> list.map { it.toDomain() } }

    val plannings: Flow<List<Planning>> =
        planningDao.observeAllPlannings().map { list -> list.map { it.toDomain() } }

    val counter: Flow<CounterState> = counterDao.observeCounter().map { entity ->
        entity?.toDomain() ?: CounterState(last = 0, lastTech = "")
    }

    /**
     * Seeds initial company data from assets/mediten_seed.json strictly once on first launch
     * (when the counter row has not yet been created).
     */
    suspend fun ensureSeededFromAssets(context: Context) = withContext(Dispatchers.IO) {
        if (counterDao.getCounterOnce() != null) return@withContext
        val seedText = runCatching {
            context.assets.open("mediten_seed.json").bufferedReader().use { it.readText() }
        }.getOrNull()

        if (seedText != null) {
            val parsed = BackupJsonCodec.parse(seedText).getOrNull()
            if (parsed != null) {
                database.withTransaction {
                    if (counterDao.getCounterOnce() == null) {
                        bonDao.insertAllIgnore(parsed.bons.map { it.toEntity() })
                        planningDao.insertAllIgnore(parsed.plannings.map { it.toEntity() })
                        val defaultTech = parsed.bons.lastOrNull { it.tech.isNotBlank() }?.tech ?: ""
                        counterDao.upsert(
                            CounterEntity(
                                id = 1,
                                last = parsed.counterLast,
                                lastTech = defaultTech
                            )
                        )
                    }
                }
                return@withContext
            }
        }

        database.withTransaction {
            if (counterDao.getCounterOnce() == null) {
                counterDao.upsert(CounterEntity(id = 1, last = 0, lastTech = ""))
            }
        }
    }

    suspend fun getHighestExistingBonNumber(): Int {
        return bonDao.getAllIds().mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 0
    }

    suspend fun getNextBonNumber(): Int {
        val currentCounter = counterDao.getCounterOnce()?.last ?: 0
        val highestBon = getHighestExistingBonNumber()
        return maxOf(currentCounter, highestBon) + 1
    }

    /**
     * Saves one or multiple new bons consecutively inside a single database transaction,
     * never reusing or overwriting any existing bon ID.
     */
    suspend fun saveNewBons(drafts: List<Bon>): List<Bon> {
        if (drafts.isEmpty()) return emptyList()
        return database.withTransaction {
            val existingIds = bonDao.getAllIds()
            val maxExisting = existingIds.mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 0
            val currentCounter = counterDao.getCounterOnce() ?: CounterEntity(id = 1, last = 0)
            var nextNum = maxOf(currentCounter.last, maxExisting) + 1

            val savedBons = mutableListOf<Bon>()
            var lastAssigned = currentCounter.last

            for (draft in drafts) {
                while (bonDao.exists(formatBonId(nextNum))) {
                    nextNum++
                }
                val assignedId = formatBonId(nextNum)
                val finalBon = draft.copy(id = assignedId)
                bonDao.insertAbort(finalBon.toEntity())
                savedBons.add(finalBon)
                lastAssigned = nextNum
                nextNum++
            }

            val latestTech = drafts.lastOrNull()?.tech?.trim()?.takeIf { it.isNotEmpty() }
                ?: currentCounter.lastTech

            counterDao.upsert(
                CounterEntity(
                    id = 1,
                    last = maxOf(currentCounter.last, lastAssigned),
                    lastTech = latestTech
                )
            )
            savedBons
        }
    }

    suspend fun updateBon(bon: Bon) {
        database.withTransaction {
            bonDao.update(bon.toEntity())
            val trimmedTech = bon.tech.trim()
            if (trimmedTech.isNotEmpty()) {
                val currentCounter = counterDao.getCounterOnce() ?: CounterEntity(id = 1, last = 0)
                counterDao.upsert(currentCounter.copy(lastTech = trimmedTech))
            }
        }
    }

    suspend fun deleteBon(id: String) {
        bonDao.deleteById(id)
    }

    suspend fun upsertPlanning(planning: Planning) {
        planningDao.upsert(planning.toEntity())
    }

    suspend fun deletePlanning(id: String) {
        planningDao.deleteById(id)
    }

    suspend fun toggleVisitFait(planningId: String, visitIndex: Int) {
        database.withTransaction {
            val all = planningDao.getAllPlanningsOnce()
            val entity = all.firstOrNull { it.id == planningId } ?: return@withTransaction
            val domain = entity.toDomain()
            if (visitIndex !in domain.visits.indices) return@withTransaction
            val updatedVisits = domain.visits.mapIndexed { idx, visit ->
                if (idx == visitIndex) visit.copy(fait = !visit.fait) else visit
            }
            planningDao.upsert(domain.copy(visits = updatedVisits).toEntity())
        }
    }

    suspend fun setNextNumber(desiredNext: Int): Result<Unit> {
        return database.withTransaction {
            val highestExisting = getHighestExistingBonNumber()
            if (desiredNext <= highestExisting) {
                Result.failure(
                    IllegalArgumentException(
                        "Le prochain numéro doit être supérieur au dernier bon existant (${formatBonId(highestExisting)})."
                    )
                )
            } else {
                val current = counterDao.getCounterOnce() ?: CounterEntity(id = 1, last = 0)
                counterDao.upsert(current.copy(last = desiredNext - 1))
                Result.success(Unit)
            }
        }
    }

    suspend fun setDefaultTech(tech: String) {
        database.withTransaction {
            val current = counterDao.getCounterOnce() ?: CounterEntity(id = 1, last = 0)
            counterDao.upsert(current.copy(lastTech = tech.trim()))
        }
    }

    suspend fun previewImport(jsonText: String): Result<ImportPreview> {
        val parsed = BackupJsonCodec.parse(jsonText).getOrElse {
            return Result.failure(it)
        }
        val existingBonIds = bonDao.getAllIds().toSet()
        val existingPlanningIds = planningDao.getAllIds().toSet()

        val newBons = parsed.bons.count { it.id !in existingBonIds }
        val skippedBons = parsed.bons.size - newBons
        val newPlannings = parsed.plannings.count { it.id !in existingPlanningIds }
        val skippedPlannings = parsed.plannings.size - newPlannings

        return Result.success(
            ImportPreview(
                payload = parsed,
                newBonsCount = newBons,
                skippedBonsCount = skippedBons,
                newPlanningsCount = newPlannings,
                skippedPlanningsCount = skippedPlannings
            )
        )
    }

    suspend fun applyImport(payload: BackupPayload): ImportResult {
        return database.withTransaction {
            val existingBonIds = bonDao.getAllIds().toSet()
            val existingPlanningIds = planningDao.getAllIds().toSet()

            val newBons = payload.bons.filter { it.id !in existingBonIds }
            val newPlannings = payload.plannings.filter { it.id !in existingPlanningIds }

            if (newBons.isNotEmpty()) {
                bonDao.insertAllIgnore(newBons.map { it.toEntity() })
            }
            if (newPlannings.isNotEmpty()) {
                planningDao.insertAllIgnore(newPlannings.map { it.toEntity() })
            }

            val currentCounter = counterDao.getCounterOnce() ?: CounterEntity(id = 1, last = 0)
            val newLast = maxOf(currentCounter.last, payload.counterLast)
            val techFallback = currentCounter.lastTech.ifBlank {
                payload.bons.lastOrNull { it.tech.isNotBlank() }?.tech ?: ""
            }
            counterDao.upsert(CounterEntity(id = 1, last = newLast, lastTech = techFallback))

            ImportResult(
                importedBons = newBons.size,
                skippedBons = payload.bons.size - newBons.size,
                importedPlannings = newPlannings.size,
                skippedPlannings = payload.plannings.size - newPlannings.size,
                newCounterLast = newLast
            )
        }
    }

    suspend fun buildExportJson(): String = withContext(Dispatchers.IO) {
        val currentCounter = counterDao.getCounterOnce()?.last ?: 0
        val allBons = bonDao.getAllBonsOnce().map { it.toDomain() }
        val allPlannings = planningDao.getAllPlanningsOnce().map { it.toDomain() }
        BackupJsonCodec.encode(currentCounter, allBons, allPlannings)
    }
}
