package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;
import es.uclm.esi.iso2.servidor.informesoperativos.IInformeOperativoService;
import es.uclm.esi.iso2.servidor.informesoperativos.InformeOperativoException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo de CU16 (DEC-127): convierten los campos recibidos en llamadas a
 * {@link IInformeOperativoService} y su resultado en la línea de respuesta.
 *
 * <p>Aquí solo se comprueba el formato de los campos; las reglas las aplica el servicio.</p>
 */
public final class OperacionesInformesOperativos {

    /** Las tres peticiones llevan {@code desde}, {@code hasta} y el filtro. */
    private static final int ARGUMENTOS = 3;

    private OperacionesInformesOperativos() {
    }

    /** Registra en el manejador las operaciones de los informes operativos. */
    public static void registrar(ManejadorPeticiones manejador, IInformeOperativoService servicio) {
        manejador.registrar(ProtocoloInformesOperativos.INFORME_OCUPACION, a -> responder(a,
                () -> ProtocoloInformesOperativos.respuestaOcupacion(servicio.ocupacion(desde(a), hasta(a),
                        filtro(a, ProtocoloInformesOperativos.CAMPO_RECURSO)))));

        manejador.registrar(ProtocoloInformesOperativos.INFORME_ESPERAS, a -> responder(a,
                () -> ProtocoloInformesOperativos.respuestaEsperas(servicio.esperas(desde(a), hasta(a),
                        filtro(a, ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA)))));

        manejador.registrar(ProtocoloInformesOperativos.INFORME_CANCELACIONES, a -> responder(a,
                () -> ProtocoloInformesOperativos.respuestaCancelaciones(servicio.cancelaciones(desde(a), hasta(a),
                        filtro(a, ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA)))));
    }

    /**
     * Comprueba el número de argumentos, ejecuta la operación y convierte una
     * {@link InformeOperativoException} en {@code ERROR;<código>;<campo>}.
     *
     * @throws IllegalArgumentException si el número de argumentos no es el esperado (el manejador
     *                                  responde {@code PETICION_NO_VALIDA})
     */
    private static String responder(List<String> a, Supplier<String> operacion) {
        if (a.size() != ARGUMENTOS) {
            throw new IllegalArgumentException("Se esperaban " + ARGUMENTOS + " argumentos y hay " + a.size());
        }
        try {
            return operacion.get();
        } catch (InformeOperativoException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    private static LocalDate desde(List<String> a) {
        return fecha(a.get(0), ProtocoloInformesOperativos.CAMPO_DESDE);
    }

    private static LocalDate hasta(List<String> a) {
        return fecha(a.get(1), ProtocoloInformesOperativos.CAMPO_HASTA);
    }

    /** Campo vacío → {@code null}; mal formado → {@code CAMPO_NO_VALIDO} con el nombre del campo. */
    private static LocalDate fecha(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new InformeOperativoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    /** Campo vacío → {@code null} (no restringe); si no es un número → {@code CAMPO_NO_VALIDO}. */
    private static Integer filtro(List<String> a, String campo) {
        String limpio = a.get(2).strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(limpio);
        } catch (NumberFormatException e) {
            throw new InformeOperativoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }
}
