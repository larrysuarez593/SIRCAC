package com.larrysuarez.sirca.data.local;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

/** Consultas locales para perfiles de socios y sus cargos activos. */
@Dao
public interface SocioDao {

    /** Busca un perfil que no esté eliminado lógicamente. */
    @Query("SELECT * FROM socios WHERE id = :socioId AND eliminado = 0 LIMIT 1")
    SocioEntity obtenerPorId(String socioId);

    /** Busca un perfil activo por los datos que la persona conoce al iniciar sesión. */
    @Query("SELECT * FROM socios WHERE dni = :dni COLLATE NOCASE "
            + "AND nombreCaja = :nombreCaja COLLATE NOCASE AND activo = 1 "
            + "AND eliminado = 0 LIMIT 1")
    SocioEntity buscarActivoPorDniYCaja(String dni, String nombreCaja);

    /** Cuenta perfiles históricos, incluso eliminados, para bloquear un segundo alta inicial. */
    @Query("SELECT COUNT(*) FROM socios")
    int contarSociosNoEliminados();

    /** Busca cualquier fila con el mismo identificador para permitir actualizarla. */
    @Query("SELECT * FROM socios WHERE id = :socioId LIMIT 1")
    SocioEntity buscarFilaPorId(String socioId);

    /** Devuelve el cargo solo para miembros activos y no eliminados. */
    @Query("SELECT cargo FROM socios WHERE id = :socioId AND activo = 1 AND eliminado = 0 LIMIT 1")
    String obtenerCargoActivo(String socioId);

    @Query("SELECT * FROM socios WHERE nombreCaja = :nombreCaja COLLATE NOCASE "
            + "AND activo = 1 AND eliminado = 0 AND cargo IN ('PRESIDENTE', 'VICEPRESIDENTE', 'TESORERO') "
            + "ORDER BY nombre COLLATE NOCASE")
    List<SocioEntity> listarCustodiosActivos(String nombreCaja);

    @Query("SELECT * FROM socios WHERE nombreCaja = :nombreCaja COLLATE NOCASE "
            + "AND eliminado = 0 ORDER BY activo DESC, cargo, nombre COLLATE NOCASE")
    List<SocioEntity> listarPorCaja(String nombreCaja);

    @Query("SELECT COUNT(*) FROM socios WHERE nombreCaja = :nombreCaja COLLATE NOCASE "
            + "AND cargo = :cargo AND activo = 1 AND eliminado = 0")
    int contarCargoActivo(String nombreCaja, String cargo);

    @Query("SELECT COUNT(*) FROM socios WHERE nombreCaja = :nombreCaja COLLATE NOCASE "
            + "AND dni = :dni COLLATE NOCASE")
    int contarDocumento(String nombreCaja, String dni);

    /** Inserta sin sobrescribir una fila que ya tenga ese ID o DNI en la caja. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    void insertar(SocioEntity socio);

    /** Actualiza una fila existente sin ignorar conflictos con el índice de DNI. */
    @Update(onConflict = OnConflictStrategy.ABORT)
    int actualizar(SocioEntity socio);
}
