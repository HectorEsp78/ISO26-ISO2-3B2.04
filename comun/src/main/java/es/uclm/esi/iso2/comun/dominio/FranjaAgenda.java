package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalTime;

/**
 * Franja horaria de una agenda (CU14, DEC-118).
 *
 * @param id            identificador; {@code 0} mientras no se ha guardado
 * @param inicio        hora de inicio
 * @param fin           hora de fin, posterior a {@code inicio}
 * @param estado        disponible o bloqueada
 * @param motivoBloqueo motivo si está bloqueada; cadena vacía en otro caso
 */
public record FranjaAgenda(long id, LocalTime inicio, LocalTime fin, EstadoFranja estado, String motivoBloqueo) {

    public FranjaAgenda {
        motivoBloqueo = motivoBloqueo == null ? "" : motivoBloqueo;
    }

    /** Indica si la franja se puede usar para citas. */
    public boolean disponible() {
        return estado == EstadoFranja.DISPONIBLE;
    }

    /**
     * Indica si las dos franjas se solapan: el inicio de cada una es anterior al fin de la otra.
     * Si una termina justo cuando empieza la otra, no se solapan.
     */
    public boolean solapaCon(FranjaAgenda otra) {
        return inicio.isBefore(otra.fin()) && otra.inicio().isBefore(fin());
    }

    /** Copia de la franja con otro estado y motivo. */
    public FranjaAgenda conEstado(EstadoFranja nuevoEstado, String motivo) {
        return new FranjaAgenda(id, inicio, fin, nuevoEstado, motivo);
    }
}
