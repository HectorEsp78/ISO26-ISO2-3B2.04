package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticasGlobales;

import java.time.LocalDate;
import java.util.List;

/**
 * Servicio de estadísticas globales que habla con el servidor por sockets TCP (DEC-135). Envía y lee
 * los mensajes con {@link ServicioEstadisticasSocket} de CU11: la conexión, el tiempo de espera y la
 * traducción de errores son los mismos.
 */
public class ServicioEstadisticasGlobalesSocket implements ServicioEstadisticasGlobales {

    private final ServicioEstadisticasSocket conexion;

    public ServicioEstadisticasGlobalesSocket(String host, int puerto) {
        this(new ServicioEstadisticasSocket(host, puerto));
    }

    public ServicioEstadisticasGlobalesSocket(String host, int puerto, int tiempoEsperaMs) {
        this(new ServicioEstadisticasSocket(host, puerto, tiempoEsperaMs));
    }

    private ServicioEstadisticasGlobalesSocket(ServicioEstadisticasSocket conexion) {
        this.conexion = conexion;
    }

    @Override
    public List<TipoPrueba> listarTiposPrueba() {
        return conexion.pedir(ProtocoloCitas.LISTAR_TIPOS_PRUEBA, ProtocoloCitas::tiposDesdeCampos);
    }

    @Override
    public List<LineaSolicitudesMedico> solicitudes(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return conexion.pedir(peticion(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_SOLICITUDES, desde, hasta,
                idTipoPrueba), ProtocoloEstadisticas::solicitudesDesdeCampos);
    }

    @Override
    public List<LineaEsperasMedico> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return conexion.pedir(peticion(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_ESPERAS, desde, hasta,
                idTipoPrueba), ProtocoloEstadisticas::esperasDesdeCampos);
    }

    @Override
    public List<LineaUsoRecurso> recursos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return conexion.pedir(peticion(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_RECURSOS, desde, hasta,
                idTipoPrueba), ProtocoloEstadisticas::recursosDesdeCampos);
    }

    @Override
    public List<LineaUsoMedico> medicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return conexion.pedir(peticion(ProtocoloEstadisticasGlobales.ESTADISTICAS_GLOBALES_MEDICOS, desde, hasta,
                idTipoPrueba), ProtocoloEstadisticasGlobales::medicosDesdeCampos);
    }

    public String host() {
        return conexion.host();
    }

    public int puerto() {
        return conexion.puerto();
    }

    private static String peticion(String operacion, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return ProtocoloEstadisticasGlobales.peticion(operacion, desde, hasta, idTipoPrueba);
    }
}
