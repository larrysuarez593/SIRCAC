package com.larrysuarez.sirca.data.local.backup;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;

public class RespaldoDatosManagerTest {
    @Rule
    public TemporaryFolder carpetaTemporal = new TemporaryFolder();

    @Test
    public void eliminaArchivoYDiariosConservandoArchivoVecino() throws IOException {
        File base = carpetaTemporal.newFile("sirca-prueba.db");
        File shm = new File(base.getPath() + "-shm");
        File wal = new File(base.getPath() + "-wal");
        File journal = new File(base.getPath() + "-journal");
        File vecino = carpetaTemporal.newFile("otro-archivo.db");

        assertTrue(shm.createNewFile());
        assertTrue(wal.createNewFile());
        assertTrue(journal.createNewFile());

        RespaldoDatosManager.eliminarArchivoYDiarios(base);

        assertFalse(base.exists());
        assertFalse(shm.exists());
        assertFalse(wal.exists());
        assertFalse(journal.exists());
        assertTrue(vecino.exists());
    }

    @Test
    public void noFallaSiArchivoNoExisteOEsNulo() {
        File inexistente = new File(carpetaTemporal.getRoot(), "no-existe.db");

        RespaldoDatosManager.eliminarArchivoYDiarios(inexistente);
        RespaldoDatosManager.eliminarArchivoYDiarios(null);

        assertFalse(inexistente.exists());
    }

    @Test
    public void eliminarRestauracionAnteriorNoBorraDiariosDeBaseActiva() throws IOException {
        File activa = carpetaTemporal.newFile("sirca.db");
        File activaWal = new File(activa.getPath() + "-wal");
        File activaShm = new File(activa.getPath() + "-shm");
        File activaJournal = new File(activa.getPath() + "-journal");
        File anterior = new File(activa.getPath() + ".restauracion-anterior");

        assertTrue(activaWal.createNewFile());
        assertTrue(activaShm.createNewFile());
        assertTrue(activaJournal.createNewFile());
        assertTrue(anterior.createNewFile());

        RespaldoDatosManager.eliminarArchivoYDiarios(anterior);

        assertFalse(anterior.exists());
        assertTrue(activa.exists());
        assertTrue(activaWal.exists());
        assertTrue(activaShm.exists());
        assertTrue(activaJournal.exists());
    }
}
