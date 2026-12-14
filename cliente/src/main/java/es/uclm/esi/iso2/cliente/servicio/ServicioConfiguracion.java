package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;

import java.util.List;

/**
 * Operaciones de CU17 que el cliente pide al servidor (DEC-150). Lanzan
 * {@link ExcepcionServicioConfiguracion} si el servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioConfiguracion {

    /** Todos los tipos de prueba, activos o no, ordenados por nombre. */
    List<TipoPrueba> tiposPrueba();

    /** Da de alta un tipo de prueba, que queda activo. */
    TipoPrueba crearTipo(String nombre, int duracionMinutos, String preparacion, boolean requiereContraste,
            boolean requiereConsentimiento);

    /** Cambia los datos de un tipo de prueba, sin cambiar si está activo. */
    TipoPrueba modificarTipo(int id, String nombre, int duracionMinutos, String preparacion,
            boolean requiereContraste, boolean requiereConsentimiento);

    /** Activa o desactiva un tipo de prueba. */
    TipoPrueba cambiarEstadoTipo(int id, boolean activo);

    /** El horario del centro completo, ordenado por día y hora de apertura. */
    List<TramoSemanal> horario();

    /**
     * Sustituye todos los tramos de un día (de 1, lunes, a 7, domingo); una lista vacía cierra el día.
     *
     * @return el horario completo ya guardado
     */
    List<TramoSemanal> guardarHorarioDia(int dia, List<TramoHorario> tramos);
}
