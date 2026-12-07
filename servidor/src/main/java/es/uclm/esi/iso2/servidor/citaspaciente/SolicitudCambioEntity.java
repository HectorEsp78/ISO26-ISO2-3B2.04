package es.uclm.esi.iso2.servidor.citaspaciente;

import java.time.LocalDateTime;

/**
 * Entidad de servidor para una solicitud de cambio de fecha u hora de una cita (CU01, FA-02).
 */
public class SolicitudCambioEntity {

    private final long idSolicitud;
    private final long idCita;
    private final LocalDateTime nuevaFechaHora;
    private final String motivoCambio;
    private final LocalDateTime fechaSolicitud;

    public SolicitudCambioEntity(long idSolicitud, long idCita, LocalDateTime nuevaFechaHora,
            String motivoCambio, LocalDateTime fechaSolicitud) {
        this.idSolicitud = idSolicitud;
        this.idCita = idCita;
        this.nuevaFechaHora = nuevaFechaHora;
        this.motivoCambio = motivoCambio == null ? "" : motivoCambio;
        this.fechaSolicitud = fechaSolicitud;
    }

    public long getIdSolicitud() {
        return idSolicitud;
    }

    public long getIdCita() {
        return idCita;
    }

    public LocalDateTime getNuevaFechaHora() {
        return nuevaFechaHora;
    }

    public String getMotivoCambio() {
        return motivoCambio;
    }

    public LocalDateTime getFechaSolicitud() {
        return fechaSolicitud;
    }

    /** Devuelve una copia con el identificador generado en base de datos. */
    public SolicitudCambioEntity conId(long nuevoId) {
        return new SolicitudCambioEntity(nuevoId, idCita, nuevaFechaHora, motivoCambio, fechaSolicitud);
    }
}
