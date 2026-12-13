package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.cliente.servicio.ServicioEstadisticasGlobales;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorInformeOperativo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Clase de control del cliente para CU21 «Generar estadísticas globales».
 *
 * <p>Igual que {@link GestorEstadisticasCliente} (CU11), pero sin médico: convierte las fechas, valida el
 * periodo antes de enviarlo (con la misma regla que el servidor, {@link ValidadorInformeOperativo}),
 * llama al {@link ServicioEstadisticasGlobales} y traduce el resultado a mensajes. Reutiliza de CU11 el
 * resultado, la conversión de fechas y el tratamiento de errores. La pantalla solo muestra lo que devuelve
 * esta clase (DEC-136).</p>
 */
public class GestorEstadisticasGlobalesCliente {

    private final ServicioEstadisticasGlobales servicio;

    public GestorEstadisticasGlobalesCliente(ServicioEstadisticasGlobales servicio) {
        this.servicio = servicio;
    }

    /** Tipos de prueba para el filtro. */
    public ResultadoEstadisticas<List<TipoPrueba>> tiposPrueba() {
        return GestorEstadisticasCliente.llamar(servicio::listarTiposPrueba, l -> "");
    }

    /** Flujo 6.1: solicitudes por tipo de prueba y estado, con la línea del total al final si hay datos. */
    public ResultadoEstadisticas<List<LineaSolicitudesMedico>> solicitudes(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return consultar(desdeTexto, hastaTexto, (desde, hasta) -> {
            List<LineaSolicitudesMedico> lineas = servicio.solicitudes(desde, hasta, idTipoPrueba);
            return conTotal(lineas, LineaSolicitudesMedico.total(lineas));
        }, l -> l.isEmpty() ? MensajesEstadisticas.SIN_DATOS_GLOBAL : MensajesEstadisticas.ADHERENCIA);
    }

    /** Flujo 6.2: tiempos de espera por tipo de prueba y prioridad. */
    public ResultadoEstadisticas<List<LineaEsperasMedico>> esperas(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return consultar(desdeTexto, hastaTexto, (desde, hasta) -> servicio.esperas(desde, hasta, idTipoPrueba),
                l -> l.isEmpty() ? MensajesEstadisticas.SIN_DATOS_GLOBAL : MensajesEstadisticas.ESPERAS_GLOBAL);
    }

    /** Flujo 6.3: uso de los recursos. */
    public ResultadoEstadisticas<List<LineaUsoRecurso>> recursos(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return consultar(desdeTexto, hastaTexto, (desde, hasta) -> servicio.recursos(desde, hasta, idTipoPrueba),
                l -> l.isEmpty() ? MensajesEstadisticas.SIN_CITAS_GLOBAL : MensajesEstadisticas.USO_GLOBAL);
    }

    /** Flujo 6.4: uso por médico, con la línea del total al final si hay datos. */
    public ResultadoEstadisticas<List<LineaUsoMedico>> medicos(String desdeTexto, String hastaTexto,
            Integer idTipoPrueba) {
        return consultar(desdeTexto, hastaTexto, (desde, hasta) -> {
            List<LineaUsoMedico> lineas = servicio.medicos(desde, hasta, idTipoPrueba);
            return conTotal(lineas, LineaUsoMedico.total(lineas));
        }, l -> l.isEmpty() ? MensajesEstadisticas.SIN_DATOS_GLOBAL : MensajesEstadisticas.USO_MEDICOS);
    }

    // ---- Auxiliares ----

    private static <T> List<T> conTotal(List<T> lineas, T total) {
        if (lineas.isEmpty()) {
            return lineas;
        }
        List<T> resultado = new ArrayList<>(lineas);
        resultado.add(total);
        return resultado;
    }

    /** Convierte y valida el periodo (FA-01 y FA-02) y, si es correcto, pide la estadística. */
    private <T> ResultadoEstadisticas<T> consultar(String desdeTexto, String hastaTexto,
            BiFunction<LocalDate, LocalDate, T> estadistica, Function<T, String> mensajeExito) {
        Optional<LocalDate> desde = FormatosEstadisticas.fecha(desdeTexto);
        if (desde.isEmpty() && !GestorEstadisticasCliente.vacio(desdeTexto)) {
            return GestorEstadisticasCliente.noValido(ProtocoloEstadisticas.CAMPO_DESDE);
        }
        Optional<LocalDate> hasta = FormatosEstadisticas.fecha(hastaTexto);
        if (desde.isPresent() && hasta.isEmpty() && !GestorEstadisticasCliente.vacio(hastaTexto)) {
            return GestorEstadisticasCliente.noValido(ProtocoloEstadisticas.CAMPO_HASTA);
        }
        Optional<ErrorCampo> error = ValidadorInformeOperativo.validarPeriodo(desde.orElse(null), hasta.orElse(null));
        if (error.isPresent()) {
            return GestorEstadisticasCliente.errorDeValidacion(error.get());
        }
        return GestorEstadisticasCliente.llamar(() -> estadistica.apply(desde.get(), hasta.get()), mensajeExito);
    }
}
