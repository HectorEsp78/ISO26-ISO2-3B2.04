package es.uclm.esi.iso2.servidor.copiasseguridad;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Contenido de un volcado correcto para las pruebas de CU24, sin MySQL ni mysqldump. */
final class VolcadoFalso {

    /** Un volcado pequeño que termina como los de mysqldump. */
    static final String CORRECTO = "-- MySQL dump\nCREATE TABLE paciente (id INT);\n"
            + "INSERT INTO paciente VALUES (1);\n-- Dump completed on 2026-12-14 23:58:00\n";

    private VolcadoFalso() {
    }

    /** Escribe {@code contenido} en {@code fichero}. */
    static void escribir(Path fichero, String contenido) {
        try {
            Files.writeString(fichero, contenido);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
