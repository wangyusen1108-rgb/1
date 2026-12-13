package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ApiEnvironmentDao {
    @Query("SELECT * FROM api_environments ORDER BY isActive DESC, id ASC")
    fun observeAll(): Flow<List<ApiEnvironmentEntity>>

    @Query("SELECT * FROM api_environments WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ApiEnvironmentEntity?>

    @Query("SELECT * FROM api_environments WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveOnce(): ApiEnvironmentEntity?

    @Query("SELECT COUNT(*) FROM api_environments")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ApiEnvironmentEntity): Long

    @Update
    suspend fun update(entity: ApiEnvironmentEntity)

    @Query("UPDATE api_environments SET isActive = CASE WHEN id = :id THEN 1 ELSE 0 END")
    suspend fun setActive(id: Long)

    @Query("UPDATE api_environments SET lastLatencyMs = :latencyMs, lastStatusCode = :statusCode, lastCheckedAt = :checkedAt WHERE id = :id")
    suspend fun updateHealth(id: Long, latencyMs: Long, statusCode: Int?, checkedAt: Long)

    @Query("DELETE FROM api_environments WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ApiEndpointDao {
    @Query("SELECT * FROM api_endpoints ORDER BY isPinnedToDashboard DESC, id DESC")
    fun observeAll(): Flow<List<ApiEndpointEntity>>

    @Query("SELECT * FROM api_endpoints WHERE isPinnedToDashboard = 1 ORDER BY id ASC")
    fun observePinned(): Flow<List<ApiEndpointEntity>>

    @Query("SELECT COUNT(*) FROM api_endpoints")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ApiEndpointEntity): Long

    @Update
    suspend fun update(entity: ApiEndpointEntity)

    @Query("UPDATE api_endpoints SET isPinnedToDashboard = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE api_endpoints SET lastStatusCode = :statusCode, lastLatencyMs = :latencyMs, lastResponseSnippet = :snippet, lastRunAt = :runAt WHERE id = :id")
    suspend fun updateLastRun(id: Long, statusCode: Int?, latencyMs: Long, snippet: String?, runAt: Long)

    @Query("DELETE FROM api_endpoints WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RequestHistoryDao {
    @Query("SELECT * FROM request_history ORDER BY executedAt DESC LIMIT 100")
    fun observeRecent(): Flow<List<RequestHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: RequestHistoryEntity): Long

    @Query("DELETE FROM request_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM request_history")
    suspend fun clearAll()
}
