package com.example.oursour.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.oursour.model.Ingrediente

@Dao
interface IngredienteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTodos(ingredientes: List<Ingrediente>)

    @Query("SELECT * FROM ingrediente ORDER BY nombre")
    suspend fun obtenerTodos(): List<Ingrediente>

    @Query("DELETE FROM ingrediente")
    suspend fun borrarTodos()
}
