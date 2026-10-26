package com.example.oursour.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.oursour.model.Sesion

@Dao
interface SesionDao {

    // REPLACE: al volver a loguearse se pisa la sesion anterior
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(sesion: Sesion)

    @Query("SELECT * FROM sesion WHERE id = 1")
    suspend fun obtener(): Sesion?

    @Query("DELETE FROM sesion")
    suspend fun borrar()
}
