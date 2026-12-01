package io.appfactory.plumbarc.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SurfaceLogDao {
    @Query("SELECT * FROM surface_logs ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<SurfaceLogEntity>>

    @Query("SELECT * FROM surface_logs WHERE projectTag = :tag ORDER BY createdAtEpochMs DESC")
    fun observeByTag(tag: String): Flow<List<SurfaceLogEntity>>

    @Query("SELECT * FROM surface_logs ORDER BY createdAtEpochMs DESC LIMIT 1")
    suspend fun getLatest(): SurfaceLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SurfaceLogEntity): Long

    @Query("DELETE FROM surface_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM surface_logs")
    suspend fun deleteAll()
}
