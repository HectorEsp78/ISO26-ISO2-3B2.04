package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.time.LocalDate;
import java.util.List;

/**
 * Contrato de acceso a los datos de listas de espera en el cliente (CU15): tiene una implementación
 * por sockets ({@link ServicioListasEsperaSocket}) y otra en memoria ({@link ServicioListasEsperaEnMemoria}).
 */
public interface IServicioListasEspera {

    /** Catálogo de tipos de prueba (reutiliza CU13). */
    List<TipoPrueba> listarTiposPrueba();

    /** Catálogo de salas y equipos (reutiliza CU13). */
    List<Recurso> listarRecursos();

    /** Busca entradas filtradas y ordenadas por prioridad y antigüedad (RN-04). */
    List<EntradaListaEspera> buscarEntradas(FiltroListaEsperaDTO filtro);

    /** Registra una solicitud {@code PENDIENTE_DE_CITAR} en la lista de espera (flujo 6.2). */
    EntradaListaEspera registrarEntrada(AltaListaEsperaRequestDTO req);

    /** Cambia la prioridad de una entrada {@code EN_ESPERA} conservando su antigüedad (flujo 6.3). */
    EntradaListaEspera cambiarPrioridad(CambiarPrioridadRequestDTO req);

    /** Consulta los huecos libres de un recurso en un rango de fechas para una entrada (flujo 6.4). */
    List<HuecoDisponibleDTO> consultarHuecos(long idEntrada, int idRecurso, LocalDate desde, LocalDate hasta);

    /** Asigna atómicamente un hueco disponible creando cita, enlazando solicitud y cerrando entrada (RN-07). */
    AsignacionHuecoResponseDTO asignarHueco(AsignarHuecoRequestDTO req);

    /** Retira de forma lógica una entrada {@code EN_ESPERA} con motivo obligatorio (flujo 6.5). */
    EntradaListaEspera retirarEntrada(RetirarEntradaRequestDTO req);
}
