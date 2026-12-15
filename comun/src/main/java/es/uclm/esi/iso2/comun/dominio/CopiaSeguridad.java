package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Copia de seguridad de la base de datos de CU24 (DEC-166). No es una tabla: se obtiene del fichero de
 * la carpeta de copias del servidor. Al cliente solo le llega el nombre del fichero, nunca su ruta (RN-08).
 *
 * @param nombre    nombre del fichero, por ejemplo {@code copia_radiodiagnostico_20261214_235800.sql}
 * @param fechaHora fecha y hora de creación, la del nombre, con precisión de segundos
 * @param tamano    tamaño del fichero en bytes
 */
public record CopiaSeguridad(String nombre, LocalDateTime fechaHora, long tamano) {

    /**
     * @throws NullPointerException     si falta el nombre o la fecha
     * @throws IllegalArgumentException si el nombre está vacío o el tamaño es negativo
     */
    public CopiaSeguridad {
        Objects.requireNonNull(nombre, "nombre");
        Objects.requireNonNull(fechaHora, "fechaHora");
        if (nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la copia está vacío");
        }
        if (tamano < 0) {
            throw new IllegalArgumentException("Tamaño negativo: " + tamano);
        }
    }
}
