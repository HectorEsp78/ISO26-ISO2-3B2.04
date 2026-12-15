package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;

/**
 * Filtros de la consulta de auditoría (CU19, apartado 4.1). Las cadenas vacías significan «todos».
 *
 * @param desde     primer día incluido
 * @param hasta     último día incluido
 * @param usuario   identificador de usuario; vacío = todos
 * @param operacion operación del protocolo; vacío = todas
 * @param modulo    módulo o caso de uso; vacío = todos
 * @param paciente  DNI del paciente; vacío = todos
 * @param resultado EXITO, FALLO o DENEGADO; {@code null} = todos
 * @param tipo      ACTIVIDADES o ACCESOS_CLINICOS
 */
public record FiltroAuditoria(
        LocalDate desde,
        LocalDate hasta,
        String usuario,
        String operacion,
        String modulo,
        String paciente,
        ResultadoEvento resultado,
        TipoAuditoria tipo) {

    public FiltroAuditoria {
        usuario = texto(usuario);
        operacion = texto(operacion);
        modulo = texto(modulo);
        paciente = texto(paciente);
    }

    public FiltroAuditoria conTipo(TipoAuditoria nuevoTipo) {
        return new FiltroAuditoria(desde, hasta, usuario, operacion, modulo, paciente, resultado, nuevoTipo);
    }

    private static String texto(String valor) {
        return valor == null ? "" : valor.strip();
    }
}
