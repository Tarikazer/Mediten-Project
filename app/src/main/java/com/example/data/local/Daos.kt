package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BonDao {
    @Query("SELECT * FROM bons ORDER BY CAST(id AS INTEGER) DESC, id DESC")
    fun observeAllBons(): Flow<List<BonEntity>>

    @Query("SELECT * FROM bons ORDER BY CAST(id AS INTEGER) DESC, id DESC")
    suspend fun getAllBonsOnce(): List<BonEntity>

    @Query("SELECT id FROM bons")
    suspend fun getAllIds(): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM bons WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(bons: List<BonEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAbort(bon: BonEntity)

    @Update
    suspend fun update(bon: BonEntity)

    @Query("DELETE FROM bons WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface PlanningDao {
    @Query("SELECT * FROM plannings ORDER BY organisme ASC, marche ASC")
    fun observeAllPlannings(): Flow<List<PlanningEntity>>

    @Query("SELECT * FROM plannings ORDER BY organisme ASC, marche ASC")
    suspend fun getAllPlanningsOnce(): List<PlanningEntity>

    @Query("SELECT id FROM plannings")
    suspend fun getAllIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(plannings: List<PlanningEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(planning: PlanningEntity)

    @Query("DELETE FROM plannings WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface CounterDao {
    @Query("SELECT * FROM counter WHERE id = 1")
    fun observeCounter(): Flow<CounterEntity?>

    @Query("SELECT * FROM counter WHERE id = 1")
    suspend fun getCounterOnce(): CounterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(counter: CounterEntity)
}
