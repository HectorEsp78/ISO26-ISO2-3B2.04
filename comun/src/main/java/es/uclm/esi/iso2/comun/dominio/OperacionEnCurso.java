package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Una operación compleja guardada antes de confirmarla (CU22, DEC-110).
 *
 * @param id          identificador; {@code 0} mientras no se ha guardado
 * @param idUsuario   quien la guardó (identificación provisional hasta CU23, DEC-111)
 * @param tipo        tipo de operación
 * @param datos       datos guardados, por nombre de campo; solo los que no están vacíos
 * @param estado      estado de la operación
 * @param resultado   qué se hizo al confirmarla (por ejemplo «Cita 15 programada»); vacío si no está confirmada
 * @param creada      cuándo se guardó por primera vez
 * @param actualizada cuándo se guardó por última vez
 * @param caduca      cuándo dejará de poder recuperarse si nadie la toca (DEC-110)
 */
public record OperacionEnCurso(long id, String idUsuario, TipoOperacion tipo, Map<String, String> datos,
        EstadoOperacion estado, String resultado, LocalDateTime creada, LocalDateTime actualizada,
        LocalDateTime caduca) {

    public OperacionEnCurso {
        datos = datos == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(datos));
        resultado = resultado == null ? "" : resultado;
        if (estado == null) {
            estado = EstadoOperacion.EN_CURSO;
        }
    }

    /** Valor del dato indicado; cadena vacía si no se ha guardado. */
    public String valor(String campo) {
        return datos.getOrDefault(campo, "");
    }

    public boolean enCurso() {
        return estado == EstadoOperacion.EN_CURSO;
    }

    /** Indica si ya ha pasado su fecha de caducidad en el instante indicado. */
    public boolean caducada(LocalDateTime ahora) {
        return !caduca.isAfter(ahora);
    }

    /** Copia con los datos nuevos y las fechas de actualización y caducidad renovadas. */
    public OperacionEnCurso conDatos(Map<String, String> nuevosDatos, LocalDateTime ahora, LocalDateTime nuevaCaducidad) {
        return new OperacionEnCurso(id, idUsuario, tipo, nuevosDatos, estado, resultado, creada, ahora, nuevaCaducidad);
    }

    /** Copia con otro estado y el resultado de la operación. */
    public OperacionEnCurso conEstado(EstadoOperacion nuevoEstado, String nuevoResultado, LocalDateTime ahora) {
        return new OperacionEnCurso(id, idUsuario, tipo, datos, nuevoEstado, nuevoResultado, creada, ahora, caduca);
    }

    /** Copia con otro identificador (al guardarla por primera vez). */
    public OperacionEnCurso conId(long nuevoId) {
        return new OperacionEnCurso(nuevoId, idUsuario, tipo, datos, estado, resultado, creada, actualizada, caduca);
    }

    /** Resumen para las listas. */
    public ResumenOperacion resumen() {
        return new ResumenOperacion(id, tipo, estado, tipo.resumir(datos), actualizada, caduca);
    }
}
