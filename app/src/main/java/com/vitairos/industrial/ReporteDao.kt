package com.vitairos.industrial




import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReporteDao {

    @Insert
    suspend fun guardarReporte(reporte: Reporte)

    @Query("SELECT * FROM reportes ORDER BY id DESC")
    fun obtenerReportes(): Flow<List<Reporte>>

    @Query("SELECT * FROM reportes WHERE id = :id LIMIT 1")
    suspend fun buscarReporte(id: Int): Reporte?

    @Update
    suspend fun actualizarReporte(reporte: Reporte)

    @Query("SELECT * FROM reportes WHERE estado IN ('PENDIENTE','EN_COLA','BORRADOR')")
    suspend fun obtenerPendientes(): List<Reporte>

    @Query("SELECT COUNT(*) FROM reportes WHERE identificadorDocumento = :idDoc AND estado IN ('SINCRONIZADO','APROBADO') AND id != :idPropio")
    suspend fun contarDuplicadoSincronizado(idDoc: String, idPropio: Int): Int

    @Query("UPDATE reportes SET estado = 'APROBADO', observacionSupervisor = :observacion WHERE id = :id AND estado IN ('PENDIENTE','EN_COLA','SINCRONIZADO')")
    suspend fun aprobarReporte(id: Int, observacion: String): Int

    @Query("UPDATE reportes SET estado = 'REQUIERE_CORRECCIÓN', observacionSupervisor = :motivo WHERE id = :id AND estado IN ('PENDIENTE','EN_COLA','SINCRONIZADO')")
    suspend fun rechazarReporte(id: Int, motivo: String): Int

    @Delete
    suspend fun eliminarReporte(reporte: Reporte)
}
