package es.uclm.esi.iso2.servidor.auditoria;

import es.uclm.esi.iso2.comun.dominio.DatosEventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.comun.dominio.Sesion;

/** Construcción de eventos especiales de CU19 (intentos denegados). */
public final class AuditoriaEventos {

    private AuditoriaEventos() {
    }

    /** Evento DENEGADO de una consulta de auditoría no autorizada (FA-05). */
    public static DatosEventoAuditoria denegado(Sesion sesion, String operacion, String descripcion,
            String modulo) {
        String usuario = sesion == null || sesion.idUsuario() == null || sesion.idUsuario().isEmpty()
                ? "desconocido" : sesion.idUsuario();
        Rol rol = sesion == null || sesion.rol() == null ? Rol.DESCONOCIDO : sesion.rol();
        return new DatosEventoAuditoria(usuario, rol, operacion, descripcion, modulo, "AUDITORIA", "", "",
                ResultadoEvento.DENEGADO, "ACCESO_DENEGADO", "", false);
    }
}
