package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.dominio.ValidadorOperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * CU22 «Guardar estado de operaciones en curso». Guarda lo que el usuario lleva escrito de una
 * operación compleja para que pueda continuarla después, aunque se cierre la aplicación (RF22).
 *
 * <p>Solo comprueba la forma de lo guardado; el contenido lo valida la operación real al
 * confirmarla, a través de su {@link EjecutorOperacion} (DEC-112 y DEC-113). Una operación sin
 * actividad durante {@link #CADUCIDAD} deja de poder recuperarse (DEC-110).</p>
 */
public class OperacionEnCursoService implements IOperacionEnCursoService {

    /** Tiempo sin actividad tras el cual una operación en curso caduca (RN-04, DEC-110). */
    public static final Duration CADUCIDAD = Duration.ofHours(24);

    private final IOperacionEnCursoDAO dao;
    private final Map<TipoOperacion, EjecutorOperacion> ejecutores = new EnumMap<>(TipoOperacion.class);
    private final Clock reloj;

    public OperacionEnCursoService(IOperacionEnCursoDAO dao, List<EjecutorOperacion> ejecutores, Clock reloj) {
        this.dao = dao;
        ejecutores.forEach(e -> this.ejecutores.put(e.tipo(), e));
        this.reloj = reloj;
    }

    @Override
    public OperacionEnCurso guardar(String idUsuario, Long id, String tipo, Map<String, String> datos) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        exigir(ValidadorOperacionEnCurso.validarTipo(tipo));
        TipoOperacion tipoOperacion = ValidadorOperacionEnCurso.tipoDesde(tipo).orElseThrow();
        exigir(ValidadorOperacionEnCurso.validarDatos(tipoOperacion, datos));
        Map<String, String> limpios = ValidadorOperacionEnCurso.normalizar(datos);
        LocalDateTime ahora = LocalDateTime.now(reloj);
        String usuario = idUsuario.strip();

        if (id == null) {
            return dao.insertar(new OperacionEnCurso(0, usuario, tipoOperacion, limpios, EstadoOperacion.EN_CURSO,
                    "", ahora, ahora, ahora.plus(CADUCIDAD)));
        }
        OperacionEnCurso actual = propia(usuario, id);
        exigirUsable(actual, ahora);
        if (actual.tipo() != tipoOperacion) {
            throw new OperacionEnCursoException(CodigoError.CAMPO_NO_VALIDO, ProtocoloOperaciones.CAMPO_TIPO);
        }
        OperacionEnCurso nueva = actual.conDatos(limpios, ahora, ahora.plus(CADUCIDAD));
        guardarCambios(nueva);
        return nueva;
    }

    @Override
    public OperacionEnCurso recuperar(String idUsuario, long id) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        OperacionEnCurso operacion = propia(idUsuario.strip(), id);
        if (operacion.enCurso() && operacion.caducada(LocalDateTime.now(reloj))) {
            throw new OperacionEnCursoException(CodigoError.OPERACION_CADUCADA);
        }
        return operacion;
    }

    @Override
    public List<ResumenOperacion> listar(String idUsuario, String tipo) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        TipoOperacion filtro = null;
        if (tipo != null && !tipo.isBlank()) {
            exigir(ValidadorOperacionEnCurso.validarTipo(tipo));
            filtro = ValidadorOperacionEnCurso.tipoDesde(tipo).orElseThrow();
        }
        return dao.listarEnCurso(idUsuario.strip(), filtro, LocalDateTime.now(reloj)).stream()
                .map(OperacionEnCurso::resumen).toList();
    }

    @Override
    public OperacionEnCurso confirmar(String idUsuario, long id) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        LocalDateTime ahora = LocalDateTime.now(reloj);
        OperacionEnCurso actual = propia(idUsuario.strip(), id);
        exigirUsable(actual, ahora);
        EjecutorOperacion ejecutor = ejecutores.get(actual.tipo());
        if (ejecutor == null) {
            throw new IllegalStateException("No hay ejecutor para " + actual.tipo());
        }
        // Si falla, la excepción sale tal cual y la operación sigue en curso con sus datos (RN-06).
        String resultado = ejecutor.ejecutar(actual.datos());
        OperacionEnCurso confirmada = actual.conEstado(EstadoOperacion.CONFIRMADA,
                recortar(resultado), LocalDateTime.now(reloj));
        guardarCambios(confirmada);
        return confirmada;
    }

    @Override
    public OperacionEnCurso descartar(String idUsuario, long id) {
        exigir(ValidadorOperacionEnCurso.validarUsuario(idUsuario));
        LocalDateTime ahora = LocalDateTime.now(reloj);
        OperacionEnCurso actual = propia(idUsuario.strip(), id);
        exigirUsable(actual, ahora);
        OperacionEnCurso descartada = actual.conEstado(EstadoOperacion.DESCARTADA, "", ahora);
        guardarCambios(descartada);
        return descartada;
    }

    // ---- Auxiliares ----

    /** La operación, si existe y es de ese usuario; si no, no se dice cuál de las dos cosas pasa (RN-02). */
    private OperacionEnCurso propia(String usuario, long id) {
        Optional<OperacionEnCurso> operacion = dao.buscarPorId(id);
        if (operacion.isEmpty() || !operacion.get().idUsuario().equals(usuario)) {
            throw new OperacionEnCursoException(CodigoError.OPERACION_NO_ENCONTRADA);
        }
        return operacion.get();
    }

    private static void exigirUsable(OperacionEnCurso operacion, LocalDateTime ahora) {
        if (!operacion.enCurso()) {
            throw new OperacionEnCursoException(CodigoError.OPERACION_NO_EN_CURSO);
        }
        if (operacion.caducada(ahora)) {
            throw new OperacionEnCursoException(CodigoError.OPERACION_CADUCADA);
        }
    }

    /** Si otro cambio se adelantó (la fila ya no está en curso), se informa como operación que no está en curso. */
    private void guardarCambios(OperacionEnCurso operacion) {
        if (!dao.actualizar(operacion)) {
            throw new OperacionEnCursoException(CodigoError.OPERACION_NO_EN_CURSO);
        }
    }

    private static void exigir(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new OperacionEnCursoException(e.codigo(), e.campo());
        });
    }

    private static String recortar(String resultado) {
        String texto = resultado == null ? "" : resultado;
        return texto.length() <= ValidadorOperacionEnCurso.MAX_RESULTADO ? texto
                : texto.substring(0, ValidadorOperacionEnCurso.MAX_RESULTADO);
    }
}
