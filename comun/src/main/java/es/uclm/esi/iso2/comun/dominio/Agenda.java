package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Agenda diaria de un recurso (CU14, DEC-118).
 *
 * @param id            identificador; {@code 0} mientras no se ha guardado
 * @param idRecurso     recurso del catálogo de CU13
 * @param fecha         día de la agenda
 * @param apertura      hora de apertura
 * @param cierre        hora de cierre, posterior a {@code apertura}
 * @param estado        abierta o cerrada
 * @param observaciones texto libre, de hasta 500 caracteres; cadena vacía si no hay
 * @param franjas       franjas de la agenda, copiadas de forma inmutable
 */
public record Agenda(long id, int idRecurso, LocalDate fecha, LocalTime apertura, LocalTime cierre,
        EstadoAgenda estado, String observaciones, List<FranjaAgenda> franjas) {

    public Agenda {
        observaciones = observaciones == null ? "" : observaciones;
        franjas = franjas == null ? List.of() : List.copyOf(franjas);
    }

    /** Indica si la agenda está cerrada y, por tanto, no admite citas. */
    public boolean cerrada() {
        return estado == EstadoAgenda.CERRADA;
    }

    /**
     * Franja {@code DISPONIBLE} que contiene por completo a {@code [inicio, fin]}, si existe. La
     * cita debe caber entera en una única franja (DEC-122).
     */
    public Optional<FranjaAgenda> franjaQueContiene(LocalTime inicio, LocalTime fin) {
        return franjas.stream()
                .filter(FranjaAgenda::disponible)
                .filter(f -> !inicio.isBefore(f.inicio()) && !fin.isAfter(f.fin()))
                .findFirst();
    }

    /** Copia de la agenda con otras franjas. */
    public Agenda conFranjas(List<FranjaAgenda> nuevas) {
        return new Agenda(id, idRecurso, fecha, apertura, cierre, estado, observaciones, nuevas);
    }
}
