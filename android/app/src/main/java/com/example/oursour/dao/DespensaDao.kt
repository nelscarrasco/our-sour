package com.example.oursour.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.oursour.model.Despensa

@Dao
interface DespensaDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun agregar(item: Despensa)

    @Delete
    suspend fun quitar(item: Despensa)

    @Query("SELECT * FROM despensa")
    suspend fun obtenerTodos(): List<Despensa>

    @Query("DELETE FROM despensa")
    suspend fun vaciar()
}
