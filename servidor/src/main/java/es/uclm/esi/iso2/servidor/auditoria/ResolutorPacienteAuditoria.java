package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pruebas.IConsultaPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;

/**
 * Obtiene el DNI del paciente a partir de la entidad y su identificador, usando solo consultas de
 * lectura de otros casos de uso. Si no puede resolverlo, devuelve cadena vacía: la auditoría no
 * debe romper la operación observada.
 */
public class ResolutorPacienteAuditoria {

    private final IConsultaPruebas pruebas;
    private final ICitaService citas;
    private final ISolicitudService solicitudes;

    public ResolutorPacienteAuditoria(IConsultaPruebas pruebas, ICitaService citas, ISolicitudService solicitudes) {
        this.pruebas = pruebas;
        this.citas = citas;
        this.solicitudes = solicitudes;
    }

    public String resolver(String entidad, String idEntidad) {
        if (entidad == null || idEntidad == null || idEntidad.isBlank()) {
            return "";
        }
        try {
            long id = Long.parseLong(idEntidad.strip());
            return switch (entidad) {
                case "PRUEBA", "IMAGEN" -> pruebas.obtenerPrueba(id).dniPaciente();
                case "CITA" -> citas.obtenerCita(id).dniPaciente();
                case "SOLICITUD" -> solicitudes.obtenerSolicitud(id).dniPaciente();
                default -> "";
            };
        } catch (RuntimeException e) {
            return "";
        }
    }
}
