package es.uclm.esi.iso2.cliente.logica;

import java.util.Optional;

public record ResultadoAuditoria<T>(boolean exito, T valor, String mensaje, String campoConError,
        boolean sinConexion) {

    public static <T> ResultadoAuditoria<T> correcto(T valor, String mensaje) {
        return new ResultadoAuditoria<>(true, valor, mensaje, null, false);
    }

    public static <T> ResultadoAuditoria<T> error(String mensaje, String campoConError) {
        return new ResultadoAuditoria<>(false, null, mensaje, campoConError, false);
    }

    public static <T> ResultadoAuditoria<T> sinConexion(String mensaje) {
        return new ResultadoAuditoria<>(false, null, mensaje, null, true);
    }

    public Optional<String> campo() {
        return Optional.ofNullable(campoConError);
    }
}
