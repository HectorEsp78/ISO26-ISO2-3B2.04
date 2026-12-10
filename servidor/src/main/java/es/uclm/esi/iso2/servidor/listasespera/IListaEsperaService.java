package es.uclm.esi.iso2.servidor.listasespera;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de negocio de CU15 (Administrar listas de espera).
 *
 * <p>Reutiliza las interfaces existentes de CU12, CU06, CU13 y CU14 sin modificar su código
 * interno. Si una operación se rechaza, lanza {@link ListaEsperaException} y no modifica datos.</p>
 */
public interface IListaEsperaService {

    /** Flujo 6.1: consulta y filtra entradas ordenadas por prioridad y antigüedad (RN-04). */
    List<EntradaListaEspera> buscarEntradas(FiltroListaEsperaDTO filtro);

    /** Flujo 6.2: registra una solicitud {@code PENDIENTE_DE_CITAR} en la lista de espera (RN-02, RN-03). */
    EntradaListaEspera registrarEntrada(AltaListaEsperaRequestDTO req);

    /** Flujo 6.3: cambia la prioridad de una entrada {@code EN_ESPERA} conservando su antigüedad (RN-05). */
    EntradaListaEspera cambiarPrioridad(CambiarPrioridadRequestDTO req);

    /** Flujo 6.4 (pasos 1-4): calcula los huecos libres de un recurso en un rango de fechas (RN-06). */
    List<HuecoDisponibleDTO> consultarHuecos(long idEntrada, int idRecurso, LocalDate desde, LocalDate hasta);

    /** Flujo 6.4 (pasos 5-7): asigna un hueco atómicamente creando cita, enlazando solicitud y cerrando entrada (RN-07). */
    AsignacionHuecoResponseDTO asignarHueco(AsignarHuecoRequestDTO req);

    /** Flujo 6.5: baja lógica de una entrada {@code EN_ESPERA} con motivo obligatorio (RN-08). */
    EntradaListaEspera retirarEntrada(RetirarEntradaRequestDTO req);
}
