package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;
import es.uclm.esi.iso2.servidor.configuracion.ConfiguracionException;
import es.uclm.esi.iso2.servidor.configuracion.IConfiguracionService;

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU17 (DEC-150): convierten los campos recibidos en llamadas a
 * {@link IConfiguracionService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato de los números, los booleanos y las horas; el resto de
 * validaciones y las reglas las aplica el servicio.</p>
 */
public final class OperacionesConfiguracion {

    private OperacionesConfiguracion() {
    }

    /** Registra en el manejador las operaciones de tipos de prueba y de horario. */
    public static void registrar(ManejadorPeticiones manejador, IConfiguracionService servicio) {
        manejador.registrar(ProtocoloConfiguracion.LISTAR_TODOS_TIPOS_PRUEBA, a -> responder(0, a,
                () -> ProtocoloConfiguracion.respuestaTipos(servicio.listarTiposPrueba())));

        manejador.registrar(ProtocoloConfiguracion.CREAR_TIPO_PRUEBA, a -> responder(5, a,
                () -> ProtocoloConfiguracion.respuestaTipo(servicio.crearTipoPrueba(a.get(0),
                        entero(a.get(1), ProtocoloConfiguracion.CAMPO_DURACION), a.get(2),
                        booleano(a.get(3), ProtocoloConfiguracion.CAMPO_CONTRASTE),
                        booleano(a.get(4), ProtocoloConfiguracion.CAMPO_CONSENTIMIENTO)))));

        manejador.registrar(ProtocoloConfiguracion.MODIFICAR_TIPO_PRUEBA, a -> responder(6, a,
                () -> ProtocoloConfiguracion.respuestaTipo(servicio.modificarTipoPrueba(
                        entero(a.get(0), ProtocoloConfiguracion.CAMPO_ID_TIPO), a.get(1),
                        entero(a.get(2), ProtocoloConfiguracion.CAMPO_DURACION), a.get(3),
                        booleano(a.get(4), ProtocoloConfiguracion.CAMPO_CONTRASTE),
                        booleano(a.get(5), ProtocoloConfiguracion.CAMPO_CONSENTIMIENTO)))));

        manejador.registrar(ProtocoloConfiguracion.CAMBIAR_ESTADO_TIPO_PRUEBA, a -> responder(2, a,
                () -> ProtocoloConfiguracion.respuestaTipo(servicio.cambiarEstadoTipoPrueba(
                        entero(a.get(0), ProtocoloConfiguracion.CAMPO_ID_TIPO),
                        booleano(a.get(1), ProtocoloConfiguracion.CAMPO_ACTIVO)))));

        manejador.registrar(ProtocoloConfiguracion.OBTENER_HORARIO, a -> responder(0, a,
                () -> ProtocoloConfiguracion.respuestaHorario(servicio.obtenerHorario())));

        manejador.registrar(ProtocoloConfiguracion.GUARDAR_HORARIO_DIA, a -> guardarHorarioDia(servicio, a));
    }

    /** {@code dia;n;(apertura;cierre)*n}: el número de argumentos depende de {@code n}. */
    private static String guardarHorarioDia(IConfiguracionService servicio, List<String> a) {
        if (a.size() < 2) {
            throw new IllegalArgumentException("Faltan argumentos");
        }
        return ejecutar(() -> {
            Integer dia = entero(a.get(0), ProtocoloConfiguracion.CAMPO_DIA);
            Integer n = entero(a.get(1), ProtocoloConfiguracion.CAMPO_TRAMOS);
            if (n == null || n < 0 || a.size() != 2 + 2 * (long) n) {
                throw new IllegalArgumentException("El número de argumentos no cuadra con " + n + " tramos");
            }
            List<TramoHorario> tramos = new ArrayList<>(n);
            for (int i = 0; i < n; i++) {
                tramos.add(new TramoHorario(hora(a.get(2 + 2 * i)), hora(a.get(3 + 2 * i))));
            }
            return ProtocoloConfiguracion.respuestaHorario(servicio.guardarHorarioDia(dia, tramos));
        });
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link ConfiguracionException} en {@code ERROR;<código>[;<detalle>]}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(int argumentos, List<String> a, Supplier<String> operacion) {
        if (a.size() != argumentos) {
            throw new IllegalArgumentException("Se esperaban " + argumentos + " argumentos y hay " + a.size());
        }
        return ejecutar(operacion);
    }

    private static String ejecutar(Supplier<String> operacion) {
        try {
            return operacion.get();
        } catch (ConfiguracionException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    /** Vacío → {@code null} (el servicio responde {@code CAMPO_OBLIGATORIO}); no numérico → {@code CAMPO_NO_VALIDO}. */
    private static Integer entero(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(limpio);
        } catch (NumberFormatException e) {
            throw new ConfiguracionException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    /** {@code true} o {@code false}; vacío → {@code CAMPO_OBLIGATORIO}, otra cosa → {@code CAMPO_NO_VALIDO}. */
    private static boolean booleano(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new ConfiguracionException(CodigoError.CAMPO_OBLIGATORIO, campo);
        }
        if ("true".equals(limpio)) {
            return true;
        }
        if ("false".equals(limpio)) {
            return false;
        }
        throw new ConfiguracionException(CodigoError.CAMPO_NO_VALIDO, campo);
    }

    /** Vacía → {@code null} (el servicio responde {@code CAMPO_OBLIGATORIO}); mal escrita → {@code CAMPO_NO_VALIDO}. */
    private static LocalTime hora(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return ProtocoloConfiguracion.horaDesdeTexto(limpio);
        } catch (DateTimeParseException e) {
            throw new ConfiguracionException(CodigoError.CAMPO_NO_VALIDO, ProtocoloConfiguracion.CAMPO_TRAMOS);
        }
    }
}
