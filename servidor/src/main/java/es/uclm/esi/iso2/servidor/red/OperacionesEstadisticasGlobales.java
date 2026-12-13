package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticasGlobales;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasException;
import es.uclm.esi.iso2.servidor.estadisticasglobales.IEstadisticasGlobalesService;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

/**
 * Registra las operaciones de CU21 «Generar estadísticas globales» (DEC-135). Todas son de solo lectura
 * y llevan tres argumentos: {@code desde;hasta;idTipoPrueba}. Lee las fechas y el tipo de prueba con los
 * mismos métodos que CU11.
 */
public final class OperacionesEstadisticasGlobales {

    private OperacionesEstadisticasGlobales() {
    }

    public static void registrar(ManejadorPeticiones manejador, IEstadisticasGlobalesService servicio) {
        manejador.registrar(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_SOLICITUDES, a -> responder(a,
                () -> ProtocoloEstadisticas.respuestaSolicitudes(
                        servicio.solicitudes(desde(a), hasta(a), tipoPrueba(a)))));
        manejador.registrar(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_ESPERAS, a -> responder(a,
                () -> ProtocoloEstadisticas.respuestaEsperas(servicio.esperas(desde(a), hasta(a), tipoPrueba(a)))));
        manejador.registrar(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_RECURSOS, a -> responder(a,
                () -> ProtocoloEstadisticas.respuestaRecursos(
                        servicio.recursos(desde(a), hasta(a), tipoPrueba(a)))));
        manejador.registrar(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_MEDICOS, a -> responder(a,
                () -> ProtocoloEstadisticasGlobales.respuestaMedicos(
                        servicio.medicos(desde(a), hasta(a), tipoPrueba(a)))));
    }

    private static String responder(List<String> a, Supplier<String> operacion) {
        if (a.size() != ProtocoloEstadisticasGlobales.ARGUMENTOS) {
            throw new IllegalArgumentException(
                    "Se esperaban " + ProtocoloEstadisticasGlobales.ARGUMENTOS + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (EstadisticasException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    private static LocalDate desde(List<String> a) {
        return OperacionesEstadisticas.fecha(a.get(0), ProtocoloEstadisticas.CAMPO_DESDE);
    }

    private static LocalDate hasta(List<String> a) {
        return OperacionesEstadisticas.fecha(a.get(1), ProtocoloEstadisticas.CAMPO_HASTA);
    }

    private static Integer tipoPrueba(List<String> a) {
        return OperacionesEstadisticas.tipoPrueba(a.get(2));
    }
}
