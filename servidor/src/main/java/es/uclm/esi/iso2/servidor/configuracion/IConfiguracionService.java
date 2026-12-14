package es.uclm.esi.iso2.servidor.configuracion;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;

import java.util.List;

/**
 * Servicio de CU17 «Configurar parámetros del sistema» (DEC-149): tipos de prueba con su protocolo y
 * horario general del centro. Lanza {@link ConfiguracionException} con el código del protocolo si una
 * regla no se cumple.
 *
 * <p>Es la interfaz que podrán usar otros casos de uso para leer la configuración
 * ({@link #listarTiposPrueba()} y {@link #obtenerHorario()}) sin conocer las tablas.</p>
 */
public interface IConfiguracionService {

    /** Todos los tipos de prueba, activos o no, ordenados por nombre. */
    List<TipoPrueba> listarTiposPrueba();

    /** Da de alta un tipo de prueba, que queda activo. */
    TipoPrueba crearTipoPrueba(String nombre, Integer duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento);

    /** Cambia los datos de un tipo de prueba, sin cambiar si está activo. */
    TipoPrueba modificarTipoPrueba(Integer id, String nombre, Integer duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento);

    /** Activa o desactiva un tipo de prueba; si ya estaba en ese estado no cambia nada. */
    TipoPrueba cambiarEstadoTipoPrueba(Integer id, boolean activo);

    /** El horario del centro completo, ordenado por día y hora de apertura. */
    List<TramoSemanal> obtenerHorario();

    /**
     * Sustituye todos los tramos de un día; una lista vacía cierra el día.
     *
     * @return el horario completo ya guardado
     */
    List<TramoSemanal> guardarHorarioDia(Integer dia, List<TramoHorario> tramos);
}
