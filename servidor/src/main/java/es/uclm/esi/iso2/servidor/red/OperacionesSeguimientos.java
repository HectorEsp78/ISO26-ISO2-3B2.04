package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;
import es.uclm.esi.iso2.servidor.seguimientos.ISeguimientoService;
import es.uclm.esi.iso2.servidor.seguimientos.SeguimientoException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Supplier;

/**
 * Operaciones del protocolo TCP para CU07 «Prescribir prueba de seguimiento» (DEC-039).
 */
public final class OperacionesSeguimientos {

    private static final int ARGS_PRESCRIBIR = 11;
    private static final int ARGS_BUSCAR = 4;
    private static final int ARGS_OBTENER = 2;
    private static final int ARGS_FINALIZAR = 3;

    private OperacionesSeguimientos() {
    }

    public static void registrar(ManejadorPeticiones manejador, ISeguimientoService servicio) {
        manejador.registrar(ProtocoloSeguimientos.PRESCRIBIR_SEGUIMIENTO, a -> responder(a, ARGS_PRESCRIBIR, () -> {
            PrescribirSeguimientoRequestDTO req = new PrescribirSeguimientoRequestDTO(
                    a.get(0),
                    a.get(1),
                    entero(a.get(2), ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA, 0),
                    a.get(3),
                    a.get(4),
                    prioridadOpcional(a.get(5)),
                    entero(a.get(6), ProtocoloSeguimientos.CAMPO_INTERVALO, 0),
                    unidadOpcional(a.get(7)),
                    fechaOpcional(a.get(8), ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION),
                    fechaOpcional(a.get(9), ProtocoloSeguimientos.CAMPO_FECHA_FIN),
                    enteroOpcional(a.get(10), ProtocoloSeguimientos.CAMPO_MAX_REVISIONES));
            return ProtocoloSeguimientos.respuestaSeguimiento(servicio.prescribirSeguimiento(req));
        }));

        manejador.registrar(ProtocoloSeguimientos.BUSCAR_SEGUIMIENTOS, a -> responder(a, ARGS_BUSCAR, () -> {
            FiltroSeguimientosDTO filtro = new FiltroSeguimientosDTO(
                    a.get(1).isBlank() ? null : a.get(1),
                    enteroOpcional(a.get(2), ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA),
                    estadoOpcional(a.get(3)));
            return ProtocoloSeguimientos.respuestaSeguimientos(servicio.buscarSeguimientos(a.get(0), filtro));
        }));

        manejador.registrar(ProtocoloSeguimientos.OBTENER_SEGUIMIENTO, a -> responder(a, ARGS_OBTENER, () -> {
            long id = idObligatorio(a.get(1));
            return ProtocoloSeguimientos.respuestaDetalle(servicio.obtenerDetalle(a.get(0), id));
        }));

        manejador.registrar(ProtocoloSeguimientos.FINALIZAR_SEGUIMIENTO, a -> responder(a, ARGS_FINALIZAR, () -> {
            long id = idObligatorio(a.get(1));
            FinalizarSeguimientoRequestDTO req = new FinalizarSeguimientoRequestDTO(a.get(0), id, a.get(2));
            return ProtocoloSeguimientos.respuestaSeguimiento(servicio.finalizarSeguimiento(req));
        }));
    }

    private static String responder(List<String> args, int esperados, Supplier<String> operacion) {
        if (args.size() != esperados) {
            throw new IllegalArgumentException("Se esperaban " + esperados + " argumentos y hay " + args.size());
        }
        try {
            return operacion.get();
        } catch (SeguimientoException e) {
            return ProtocoloSeguimientos.respuestaError(e.codigo(), e.detalle());
        }
    }

    private static long idObligatorio(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            throw new SeguimientoException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloSeguimientos.CAMPO_ID);
        }
        try {
            return Long.parseLong(limpio);
        } catch (NumberFormatException e) {
            throw new SeguimientoException(CodigoError.CAMPO_NO_VALIDO, ProtocoloSeguimientos.CAMPO_ID);
        }
    }

    private static int entero(String texto, String campo, int siVacio) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return siVacio;
        }
        try {
            return Integer.parseInt(limpio);
        } catch (NumberFormatException e) {
            throw new SeguimientoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    private static Integer enteroOpcional(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(limpio);
        } catch (NumberFormatException e) {
            throw new SeguimientoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    private static LocalDate fechaOpcional(String texto, String campo) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(limpio);
        } catch (DateTimeParseException e) {
            throw new SeguimientoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
    }

    private static Prioridad prioridadOpcional(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return Prioridad.valueOf(limpio);
        } catch (IllegalArgumentException e) {
            throw new SeguimientoException(CodigoError.CAMPO_NO_VALIDO, ProtocoloSeguimientos.CAMPO_PRIORIDAD);
        }
    }

    private static UnidadPeriodicidad unidadOpcional(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return UnidadPeriodicidad.valueOf(limpio);
        } catch (IllegalArgumentException e) {
            throw new SeguimientoException(CodigoError.PERIODICIDAD_NO_VALIDA, ProtocoloSeguimientos.CAMPO_UNIDAD);
        }
    }

    private static EstadoSeguimiento estadoOpcional(String texto) {
        String limpio = texto.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        try {
            return EstadoSeguimiento.valueOf(limpio);
        } catch (IllegalArgumentException e) {
            throw new SeguimientoException(CodigoError.CAMPO_NO_VALIDO, "estado");
        }
    }
}
