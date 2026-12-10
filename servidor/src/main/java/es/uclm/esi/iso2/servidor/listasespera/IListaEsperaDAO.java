package es.uclm.esi.iso2.servidor.listasespera;

import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Persistencia de la tabla {@code lista_espera} (CU15).
 */
public interface IListaEsperaDAO {

    /** Busca entradas que cumplen los filtros, ordenadas por prioridad y antigüedad (RN-04). */
    List<EntradaListaEspera> buscar(FiltroListaEsperaDTO filtro);

    /** Busca una entrada por su identificador. */
    Optional<EntradaListaEspera> buscarPorId(long id);

    /** Indica si ya existe una entrada en estado {@code EN_ESPERA} para esa solicitud (RN-03). */
    boolean existeActivaPorSolicitud(long idSolicitud);

    /** Inserta una nueva entrada en estado {@code EN_ESPERA} y la devuelve con su id generado. */
    EntradaListaEspera crear(EntradaListaEspera entrada);

    /** Actualiza la prioridad y el motivo si la entrada sigue {@code EN_ESPERA} (RN-05). */
    boolean actualizarPrioridad(long id, Prioridad prioridad, String motivo);

    /** Marca la entrada como {@code ASIGNADA} con su cita y fecha de resolución si sigue {@code EN_ESPERA}. */
    boolean marcarAsignada(long id, long idCita, LocalDateTime fechaResolucion);

    /** Marca la entrada como {@code RETIRADA} (baja lógica) si sigue {@code EN_ESPERA} (RN-08). */
    boolean marcarRetirada(long id, String motivo, LocalDateTime fechaResolucion);
}
