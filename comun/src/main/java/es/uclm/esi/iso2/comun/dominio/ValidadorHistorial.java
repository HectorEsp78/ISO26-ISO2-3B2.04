package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Reglas de validación de CU03 «Consultar historial de pruebas». Las usan el cliente, antes de
 * enviar la petición, y el servidor, que vuelve a comprobarlas (igual que en CU10).
 */
public final class ValidadorHistorial {

    private static final ValidadorPaciente VALIDADOR_PACIENTE = new ValidadorPaciente();

    private ValidadorHistorial() {
    }

    /**
     * DNI/NIE del paciente que consulta (identificación provisional hasta CU23, DEC-099).
     *
     * @return {@code CAMPO_OBLIGATORIO} si está vacío o {@code CAMPO_NO_VALIDO} si no es un DNI/NIE
     *         válido, siempre con el campo {@code dni}
     */
    public static Optional<ErrorCampo> validarDni(String dni) {
        return VALIDADOR_PACIENTE.validarDni(dni)
                .map(e -> new ErrorCampo(ProtocoloHistorial.CAMPO_DNI, e.codigo()));
    }

    /**
     * Rango de fechas del filtro; las dos son opcionales.
     *
     * @return {@code CAMPO_NO_VALIDO} en {@code hasta} si es anterior a {@code desde}
     */
    public static Optional<ErrorCampo> validarRango(LocalDate desde, LocalDate hasta) {
        if (desde != null && hasta != null && hasta.isBefore(desde)) {
            return Optional.of(new ErrorCampo(ProtocoloHistorial.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }
}
