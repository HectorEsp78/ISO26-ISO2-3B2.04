package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDateTime;
import java.util.Comparator;

/**
 * Entrada de la lista de espera para una prueba diagnóstica (CU15, apartado 8).
 *
 * @param id                    identificador asignado por el servidor
 * @param idSolicitud           identificador de la solicitud asociada (CU06)
 * @param dniPaciente           DNI/NIE normalizado del paciente (CU12)
 * @param idTipoPrueba          tipo de prueba de la solicitud (CU13/CU06)
 * @param prioridad             prioridad clínica ({@link Prioridad})
 * @param fechaEntrada          fecha y hora de entrada asignadas por el servidor (no cambia al priorizar, RN-05)
 * @param estado                estado de la entrada ({@link EstadoListaEspera})
 * @param motivoCambioPrioridad motivo del último cambio de prioridad (vacío si no ha cambiado)
 * @param motivoRetirada        motivo de retirada lógica (vacío si no está retirada)
 * @param idCitaAsignada        identificador de la cita creada en CU13; {@code null} si no está asignada
 * @param fechaResolucion       fecha de paso a {@code ASIGNADA} o {@code RETIRADA}; {@code null} mientras espera
 * @param observaciones         observaciones opcionales (máximo 500 caracteres)
 */
public record EntradaListaEspera(long id, long idSolicitud, String dniPaciente, int idTipoPrueba,
        Prioridad prioridad, LocalDateTime fechaEntrada, EstadoListaEspera estado,
        String motivoCambioPrioridad, String motivoRetirada, Long idCitaAsignada,
        LocalDateTime fechaResolucion, String observaciones) {

    /** Ordenación por prioridad clínica (URGENTE &gt; PREFERENTE &gt; ORDINARIO) y antigüedad FIFO (RN-04). */
    public static final Comparator<EntradaListaEspera> ORDEN_LISTA = Comparator
            .comparingInt((EntradaListaEspera e) -> rangoPrioridad(e.prioridad()))
            .thenComparing(EntradaListaEspera::fechaEntrada, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparingLong(EntradaListaEspera::id);

    public EntradaListaEspera {
        dniPaciente = dniPaciente == null ? "" : Paciente.normalizarDni(dniPaciente);
        motivoCambioPrioridad = motivoCambioPrioridad == null ? "" : motivoCambioPrioridad;
        motivoRetirada = motivoRetirada == null ? "" : motivoRetirada;
        observaciones = observaciones == null ? "" : observaciones;
    }

    /** Indica si la entrada sigue en estado {@link EstadoListaEspera#EN_ESPERA}. */
    public boolean enEspera() {
        return estado == EstadoListaEspera.EN_ESPERA;
    }

    /** Copia con el identificador asignado por la base de datos. */
    public EntradaListaEspera conId(long nuevoId) {
        return new EntradaListaEspera(nuevoId, idSolicitud, dniPaciente, idTipoPrueba, prioridad, fechaEntrada,
                estado, motivoCambioPrioridad, motivoRetirada, idCitaAsignada, fechaResolucion, observaciones);
    }

    /** Copia con la nueva prioridad y su motivo, conservando {@code fechaEntrada} (RN-05). */
    public EntradaListaEspera conPrioridad(Prioridad nuevaPrioridad, String motivo) {
        return new EntradaListaEspera(id, idSolicitud, dniPaciente, idTipoPrueba, nuevaPrioridad, fechaEntrada,
                estado, motivo, motivoRetirada, idCitaAsignada, fechaResolucion, observaciones);
    }

    /** Copia marcada como {@link EstadoListaEspera#ASIGNADA} con su cita y fecha de resolución. */
    public EntradaListaEspera asignada(long idCita, LocalDateTime fechaResolucion) {
        return new EntradaListaEspera(id, idSolicitud, dniPaciente, idTipoPrueba, prioridad, fechaEntrada,
                EstadoListaEspera.ASIGNADA, motivoCambioPrioridad, motivoRetirada, idCita, fechaResolucion,
                observaciones);
    }

    /** Copia marcada como {@link EstadoListaEspera#RETIRADA} con su motivo y fecha de resolución. */
    public EntradaListaEspera retirada(String motivo, LocalDateTime fechaResolucion) {
        return new EntradaListaEspera(id, idSolicitud, dniPaciente, idTipoPrueba, prioridad, fechaEntrada,
                EstadoListaEspera.RETIRADA, motivoCambioPrioridad, motivo, idCitaAsignada, fechaResolucion,
                observaciones);
    }

    private static int rangoPrioridad(Prioridad prioridad) {
        if (prioridad == null) {
            return Integer.MAX_VALUE;
        }
        return switch (prioridad) {
            case URGENTE -> 0;
            case PREFERENTE -> 1;
            case ORDINARIO -> 2;
        };
    }
}
