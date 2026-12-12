package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;

/**
 * Lo que se muestra de una operación en curso en una lista (CU22, DEC-114).
 *
 * @param id          identificador de la operación
 * @param tipo        tipo de operación
 * @param estado      estado
 * @param descripcion texto corto que la identifica (DNI, número de citas…); puede estar vacío
 * @param actualizada cuándo se guardó por última vez
 * @param caduca      cuándo caduca
 */
public record ResumenOperacion(long id, TipoOperacion tipo, EstadoOperacion estado, String descripcion,
        LocalDateTime actualizada, LocalDateTime caduca) {

    public ResumenOperacion {
        descripcion = descripcion == null ? "" : descripcion;
    }
}
