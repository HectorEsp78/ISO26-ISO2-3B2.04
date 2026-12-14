package es.uclm.esi.iso2.servidor.configuracion;

import es.uclm.esi.iso2.comun.dominio.ErrorCampo;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.dominio.ValidadorHorario;
import es.uclm.esi.iso2.comun.dominio.ValidadorTipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.List;
import java.util.Optional;

/**
 * Reglas de CU17 «Configurar parámetros del sistema» (DEC-147 a DEC-151).
 *
 * <p>En cada operación se validan primero los datos (con {@link ValidadorTipoPrueba} y
 * {@link ValidadorHorario}, las mismas reglas que usa el cliente) y después las reglas que dependen de
 * la base de datos: que el tipo exista y que su nombre no esté repetido. Ese orden evita que un dato
 * mal escrito dé un error de otra cosa. Los tipos de prueba no se borran, solo se desactivan, y los
 * cambios no afectan a lo que ya existe. Los otros casos de uso leen {@code tipo_prueba} directamente
 * y ven los cambios sin modificarse (DEC-052).</p>
 */
public class ConfiguracionService implements IConfiguracionService {

    private final ConfiguracionDAO dao;

    public ConfiguracionService(ConfiguracionDAO dao) {
        this.dao = dao;
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return dao.listarTipos();
    }

    @Override
    public TipoPrueba crearTipoPrueba(String nombre, Integer duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        comprobar(ValidadorTipoPrueba.validarDatos(nombre, duracionMinutos, preparacion));
        String limpio = nombre.strip();
        if (dao.existeNombre(limpio, 0)) {
            throw new ConfiguracionException(CodigoError.TIPO_PRUEBA_DUPLICADO);
        }
        return dao.insertarTipo(limpio, duracionMinutos, texto(preparacion), requiereContraste,
                requiereConsentimiento);
    }

    @Override
    public TipoPrueba modificarTipoPrueba(Integer id, String nombre, Integer duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento) {
        comprobar(ValidadorTipoPrueba.validarId(id));
        comprobar(ValidadorTipoPrueba.validarDatos(nombre, duracionMinutos, preparacion));
        TipoPrueba actual = existente(id);
        String limpio = nombre.strip();
        if (dao.existeNombre(limpio, id)) {
            throw new ConfiguracionException(CodigoError.TIPO_PRUEBA_DUPLICADO);
        }
        String prep = texto(preparacion);
        if (!dao.actualizarTipo(id, limpio, duracionMinutos, prep, requiereContraste, requiereConsentimiento)) {
            throw new ConfiguracionException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);
        }
        return new TipoPrueba(id, limpio, duracionMinutos, prep, requiereContraste, requiereConsentimiento,
                actual.activo());
    }

    @Override
    public TipoPrueba cambiarEstadoTipoPrueba(Integer id, boolean activo) {
        comprobar(ValidadorTipoPrueba.validarId(id));
        TipoPrueba actual = existente(id);
        if (actual.activo() == activo) {
            return actual;
        }
        if (!dao.actualizarEstado(id, activo)) {
            throw new ConfiguracionException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);
        }
        return new TipoPrueba(actual.id(), actual.nombre(), actual.duracionMinutos(), actual.preparacion(),
                actual.requiereContraste(), actual.requiereConsentimiento(), activo);
    }

    @Override
    public List<TramoSemanal> obtenerHorario() {
        return dao.listarHorario();
    }

    @Override
    public List<TramoSemanal> guardarHorarioDia(Integer dia, List<TramoHorario> tramos) {
        comprobar(ValidadorHorario.validarHorarioDia(dia, tramos));
        dao.reemplazarDia(dia, tramos);
        return dao.listarHorario();
    }

    // ---- Auxiliares ----

    private TipoPrueba existente(int id) {
        return dao.buscarTipo(id).orElseThrow(() -> new ConfiguracionException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO));
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.strip();
    }

    private static void comprobar(Optional<ErrorCampo> error) {
        error.ifPresent(e -> {
            throw new ConfiguracionException(e.codigo(), e.campo());
        });
    }
}
