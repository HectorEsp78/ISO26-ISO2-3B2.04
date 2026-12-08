package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CampoOperacion;
import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.dominio.ValidadorOperacionEnCurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Operaciones en curso simuladas en memoria, para probar el cliente sin servidor (modo
 * {@code memoria}, DEC-059). Aplica las reglas de forma, de usuario propio y de caducidad del
 * servidor. Al confirmar solo comprueba que estén rellenos los datos imprescindibles de cada tipo; el
 * resto de comprobaciones las hace el servidor real con CU12 y CU13.
 */
public class ServicioOperacionesEnMemoria implements ServicioOperaciones {

    /** Usuario de los datos de ejemplo. */
    public static final String USUARIO_EJEMPLO = "recepcion1";

    private static final Duration CADUCIDAD = Duration.ofHours(24);

    private final Map<Long, OperacionEnCurso> operaciones = new LinkedHashMap<>();
    private final Clock reloj;
    private long siguienteId = 1;

    public ServicioOperacionesEnMemoria(Clock reloj) {
        this.reloj = reloj;
    }

    /** Datos de ejemplo para el modo sin servidor: un alta empezada y una reprogramación empezada. */
    public static ServicioOperacionesEnMemoria conDatosDeEjemplo() {
        ServicioOperacionesEnMemoria servicio = new ServicioOperacionesEnMemoria(Clock.systemDefaultZone());
        servicio.guardar(USUARIO_EJEMPLO, null, TipoOperacion.ALTA_PACIENTE,
                Map.of("dni", "12345678Z", "nombre", "Ana", "apellidos", "López Gómez"));
        servicio.guardar(USUARIO_EJEMPLO, null, TipoOperacion.REPROGRAMAR_CITAS,
                Map.of("citas", "15,2,2026-12-10T09:30,20\n16,,2026-12-10T10:00,"));
        return servicio;
    }

    @Override
    public synchronized OperacionEnCurso guardar(String idUsuario, Long id, TipoOperacion tipo,
            Map<String, String> datos) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        exigir(ValidadorOperacionEnCurso.validarDatos(tipo, datos));
        LocalDateTime ahora = LocalDateTime.now(reloj);
        Map<String, String> limpios = ValidadorOperacionEnCurso.normalizar(datos);
        String usuario = idUsuario.strip();
        if (id == null) {
            OperacionEnCurso nueva = new OperacionEnCurso(siguienteId++, usuario, tipo, limpios,
                    EstadoOperacion.EN_CURSO, "", ahora, ahora, ahora.plus(CADUCIDAD));
            operaciones.put(nueva.id(), nueva);
            return nueva;
        }
        OperacionEnCurso actual = utilizable(usuario, id, ahora);
        if (actual.tipo() != tipo) {
            throw new ExcepcionServicioOperaciones(CodigoError.CAMPO_NO_VALIDO, ProtocoloOperaciones.CAMPO_TIPO, null);
        }
        OperacionEnCurso nueva = actual.conDatos(limpios, ahora, ahora.plus(CADUCIDAD));
        operaciones.put(id, nueva);
        return nueva;
    }

    @Override
    public synchronized OperacionEnCurso recuperar(String idUsuario, long id) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        OperacionEnCurso o = propia(idUsuario.strip(), id);
        if (o.enCurso() && o.caducada(LocalDateTime.now(reloj))) {
            throw new ExcepcionServicioOperaciones(CodigoError.OPERACION_CADUCADA);
        }
        return o;
    }

    @Override
    public synchronized List<ResumenOperacion> listar(String idUsuario, TipoOperacion tipo) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        LocalDateTime ahora = LocalDateTime.now(reloj);
        List<OperacionEnCurso> lista = new ArrayList<>();
        for (OperacionEnCurso o : operaciones.values()) {
            if (o.idUsuario().equals(idUsuario.strip()) && o.enCurso() && !o.caducada(ahora)
                    && (tipo == null || o.tipo() == tipo)) {
                lista.add(o);
            }
        }
        lista.sort(Comparator.comparing(OperacionEnCurso::actualizada)
                .thenComparing(OperacionEnCurso::id).reversed());
        return lista.stream().map(OperacionEnCurso::resumen).toList();
    }

    @Override
    public synchronized OperacionEnCurso confirmar(String idUsuario, long id) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        LocalDateTime ahora = LocalDateTime.now(reloj);
        OperacionEnCurso o = utilizable(idUsuario.strip(), id, ahora);
        for (CampoOperacion campo : o.tipo().campos()) {
            if (obligatorio(o.tipo(), campo) && o.valor(campo.nombre()).isEmpty()) {
                throw new ExcepcionServicioOperaciones(CodigoError.CAMPO_OBLIGATORIO, campo.nombre(), null);
            }
        }
        OperacionEnCurso confirmada = o.conEstado(EstadoOperacion.CONFIRMADA, "Operación confirmada", ahora);
        operaciones.put(id, confirmada);
        return confirmada;
    }

    @Override
    public synchronized OperacionEnCurso descartar(String idUsuario, long id) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        LocalDateTime ahora = LocalDateTime.now(reloj);
        OperacionEnCurso descartada = utilizable(idUsuario.strip(), id, ahora).conEstado(
                EstadoOperacion.DESCARTADA, "", ahora);
        operaciones.put(id, descartada);
        return descartada;
    }

    // ---- Auxiliares ----

    /** Datos que no pueden faltar al confirmar, en esta simulación. */
    private static boolean obligatorio(TipoOperacion tipo, CampoOperacion campo) {
        return switch (tipo) {
            case ALTA_PACIENTE -> List.of("dni", "tarjetaSanitaria", "nombre", "apellidos", "telefono")
                    .contains(campo.nombre());
            case PROGRAMAR_CITA -> List.of("dni", "idTipoPrueba", "idRecurso", "inicio").contains(campo.nombre());
            case REPROGRAMAR_CITAS -> true;
        };
    }

    private OperacionEnCurso propia(String usuario, long id) {
        OperacionEnCurso o = operaciones.get(id);
        if (o == null || !o.idUsuario().equals(usuario)) {
            throw new ExcepcionServicioOperaciones(CodigoError.OPERACION_NO_ENCONTRADA);
        }
        return o;
    }

    private OperacionEnCurso utilizable(String usuario, long id, LocalDateTime ahora) {
        OperacionEnCurso o = propia(usuario, id);
        if (!o.enCurso()) {
            throw new ExcepcionServicioOperaciones(CodigoError.OPERACION_NO_EN_CURSO);
        }
        if (o.caducada(ahora)) {
            throw new ExcepcionServicioOperaciones(CodigoError.OPERACION_CADUCADA);
        }
        return o;
    }

    private static void exigir(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new ExcepcionServicioOperaciones(e.codigo(), e.campo(), null);
        });
    }
}
