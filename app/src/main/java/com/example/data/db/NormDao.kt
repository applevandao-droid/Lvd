package com.example.data.db

import androidx.room.*
import com.example.data.model.NormEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NormDao {
    @Query("SELECT * FROM norms ORDER BY id ASC")
    fun getAllNorms(): Flow<List<NormEntity>>

    @Query("SELECT * FROM norms WHERE category = :category ORDER BY name ASC")
    fun getNormsByCategory(category: String): Flow<List<NormEntity>>

    @Query("SELECT * FROM norms WHERE name LIKE '%' || :query || '%' OR grade LIKE '%' || :query || '%' ORDER BY name ASC")
    fun searchNorms(query: String): Flow<List<NormEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(norms: List<NormEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNorm(norm: NormEntity)

    @Update
    suspend fun updateNorm(norm: NormEntity)

    @Delete
    suspend fun deleteNorm(norm: NormEntity)

    @Query("DELETE FROM norms")
    suspend fun deleteAll()
}
