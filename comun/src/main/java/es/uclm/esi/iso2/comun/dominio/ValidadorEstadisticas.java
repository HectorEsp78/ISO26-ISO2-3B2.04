package es.uclm.esi.iso2.comun.dominio;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Reglas de validación de CU11 «Consultar estadísticas». Las usan el cliente, antes de enviar la
 * petición, y el servidor, que vuelve a comprobarlas (DEC-130).
 *
 * <p>Reutiliza sin cambios la validación del médico de CU06 ({@link ValidadorSolicitud}) y la del
 * periodo de CU16 ({@link ValidadorInformeOperativo}).</p>
 */
public final class ValidadorEstadisticas {

    private static final ValidadorSolicitud SOLICITUDES = new ValidadorSolicitud();

    private ValidadorEstadisticas() {
    }

    /**
     * @return el primer error, en este orden: médico vacío o de más de 20 caracteres, falta
     *         {@code desde} (FA-01), falta {@code hasta} (FA-01) o {@code hasta} anterior a
     *         {@code desde} (FA-02); vacío si todo es correcto
     */
    public static Optional<ErrorCampo> validar(String idMedico, LocalDate desde, LocalDate hasta) {
        Optional<ErrorCampo> error = SOLICITUDES.validarMedico(idMedico);
        if (error.isPresent()) {
            return error;
        }
        return ValidadorInformeOperativo.validarPeriodo(desde, hasta);
    }
}
