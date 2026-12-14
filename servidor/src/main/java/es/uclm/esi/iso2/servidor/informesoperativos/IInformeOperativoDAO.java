package es.uclm.esi.iso2.servidor.informesoperativos;

import java.time.LocalDate;
import java.util.List;

/**
 * Consultas de solo lectura de CU16 (DEC-126). {@code desde} y {@code hasta} incluyen el día
 * completo y el filtro {@code null} no restringe.
 */
public interface IInformeOperativoDAO {

    /** Franjas, en cualquier estado, de las agendas abiertas y cerradas del periodo (RN-03). */
    List<DatoFranja> franjas(LocalDate desde, LocalDate hasta, Integer idRecurso);

    /** Citas {@code PROGRAMADA} o {@code REALIZADA} que empiezan en el periodo (RN-04). */
    List<DatoCita> citasNoCanceladas(LocalDate desde, LocalDate hasta, Integer idRecurso);

    /**
     * Entradas de la lista de espera con fecha de entrada en el periodo: las {@code ASIGNADA} y las
     * {@code EN_ESPERA} cuya solicitud sigue {@code PENDIENTE_DE_CITAR} (RN-06 y RN-07).
     */
    List<DatoEspera> entradasEspera(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Citas en cualquier estado que empiezan en el periodo, con su motivo de cancelación (RN-09). */
    List<DatoCancelacion> motivosCitas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}
