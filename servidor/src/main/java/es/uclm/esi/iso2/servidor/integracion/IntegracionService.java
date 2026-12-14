package es.uclm.esi.iso2.servidor.integracion;

import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.dominio.ValidadorSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Reglas de CU20 «Integrar sistemas hospitalarios» (DEC-153 a DEC-155).
 *
 * <p>En cada operación se validan primero los datos (con {@link ValidadorSistemaExterno}, las mismas
 * reglas que usa el cliente) y después las reglas que dependen de la base de datos: que el sistema exista,
 * que su nombre no esté repetido y que esté activo para probarlo. Los sistemas no se borran, solo se
 * desactivan. La conexión se prueba siempre a través del adaptador de su tipo, así que el servicio no
 * depende de ningún producto concreto.</p>
 */
public class IntegracionService implements IIntegracionService {

    private final IntegracionDAO dao;
    private final RegistroAdaptadores adaptadores;
    private final Clock reloj;

    public IntegracionService(IntegracionDAO dao, RegistroAdaptadores adaptadores, Clock reloj) {
        this.dao = dao;
        this.adaptadores = adaptadores;
        this.reloj = reloj;
    }

    @Override
    public List<SistemaExterno> listarSistemas() {
        return dao.listar();
    }

    @Override
    public SistemaExterno crearSistema(String nombre, TipoSistemaExterno tipo, String direccion) {
        comprobar(ValidadorSistemaExterno.validarDatos(nombre, tipo, direccion));
        String limpio = nombre.strip();
        if (dao.existeNombre(limpio, 0)) {
            throw new IntegracionException(CodigoError.SISTEMA_EXTERNO_DUPLICADO);
        }
        return dao.insertar(limpio, tipo, direccion.strip());
    }

    @Override
    public SistemaExterno modificarSistema(Integer id, String nombre, TipoSistemaExterno tipo, String direccion) {
        comprobar(ValidadorSistemaExterno.validarId(id));
        comprobar(ValidadorSistemaExterno.validarDatos(nombre, tipo, direccion));
        SistemaExterno actual = existente(id);
        String limpio = nombre.strip();
        if (dao.existeNombre(limpio, id)) {
            throw new IntegracionException(CodigoError.SISTEMA_EXTERNO_DUPLICADO);
        }
        String dir = direccion.strip();
        boolean reiniciar = actual.tipo() != tipo || !actual.direccion().equals(dir);
        if (!dao.actualizar(id, limpio, tipo, dir, reiniciar)) {
            throw new IntegracionException(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO);
        }
        return reiniciar
                ? new SistemaExterno(id, limpio, tipo, dir, actual.activo(), EstadoConexion.SIN_PROBAR, null)
                : new SistemaExterno(id, limpio, tipo, dir, actual.activo(), actual.estadoConexion(),
                        actual.ultimaPrueba());
    }

    @Override
    public SistemaExterno cambiarEstado(Integer id, boolean activo) {
        comprobar(ValidadorSistemaExterno.validarId(id));
        SistemaExterno actual = existente(id);
        if (actual.activo() == activo) {
            return actual;
        }
        if (!dao.actualizarActivo(id, activo)) {
            throw new IntegracionException(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO);
        }
        return actual.conActivo(activo);
    }

    @Override
    public PruebaConexion probarConexion(Integer id) {
        comprobar(ValidadorSistemaExterno.validarId(id));
        SistemaExterno actual = existente(id);
        if (!actual.activo()) {
            throw new IntegracionException(CodigoError.SISTEMA_EXTERNO_INACTIVO);
        }
        RespuestaAdaptador respuesta = preguntar(actual);
        EstadoConexion estado = respuesta.correcta() ? EstadoConexion.CORRECTA : EstadoConexion.FALLIDA;
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
        if (!dao.guardarPrueba(id, estado, ahora)) {
            throw new IntegracionException(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO);
        }
        return new PruebaConexion(actual.conPrueba(estado, ahora), respuesta.detalle());
    }

    // ---- Auxiliares ----

    /**
     * Pregunta al adaptador del tipo. Si no hay adaptador o el adaptador falla, la prueba es
     * {@code FALLIDA}: un sistema externo que da problemas nunca deja al servidor sin responder (RN-06).
     */
    private RespuestaAdaptador preguntar(SistemaExterno sistema) {
        Optional<IAdaptadorSistemaExterno> adaptador = adaptadores.adaptador(sistema.tipo());
        if (adaptador.isEmpty()) {
            return new RespuestaAdaptador(false, "No hay ningún adaptador para sistemas de tipo "
                    + sistema.tipo().descripcion() + ".");
        }
        try {
            RespuestaAdaptador r = adaptador.get().comprobarConexion(sistema.direccion());
            return r == null ? new RespuestaAdaptador(false, "El adaptador no ha devuelto ninguna respuesta.") : r;
        } catch (RuntimeException e) {
            return new RespuestaAdaptador(false, "Error al comunicar con el sistema externo: " + e.getMessage());
        }
    }

    private SistemaExterno existente(int id) {
        return dao.buscar(id).orElseThrow(() -> new IntegracionException(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO));
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new IntegracionException(e.codigo(), e.campo());
        });
    }
}
