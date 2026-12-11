package com.example.oursour.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.oursour.model.Frecuente

@Dao
interface FrecuenteDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun agregar(frecuente: Frecuente)

    @Delete
    suspend fun quitar(frecuente: Frecuente)

    @Query("SELECT * FROM frecuente WHERE usuarioEmail = :email")
    suspend fun obtenerDe(email: String): List<Frecuente>
}
