package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;

import java.util.Optional;

/**
 * Reglas de validación de CU05 «Consultar pruebas de seguimiento».
 *
 * <p>Las usan el cliente, antes de enviar la petición, y el servidor, que vuelve a comprobarlas
 * (igual que en CU03 y CU10).</p>
 */
public final class ValidadorConsultaSeguimientos {

    private static final ValidadorPaciente VALIDADOR_PACIENTE = new ValidadorPaciente();

    private ValidadorConsultaSeguimientos() {
    }

    /**
     * DNI/NIE del paciente que consulta (identificación provisional hasta CU23, DEC-099).
     *
     * @return {@code CAMPO_OBLIGATORIO} si está vacío o {@code CAMPO_NO_VALIDO} si no es un DNI/NIE
     *         válido, siempre con el campo {@code dni}
     */
    public static Optional<ErrorCampo> validarDni(String dni) {
        return VALIDADOR_PACIENTE.validarDni(dni)
                .map(e -> new ErrorCampo(ProtocoloConsultaSeguimientos.CAMPO_DNI, e.codigo()));
    }

    /**
     * Identificador de seguimiento ya convertido a número.
     *
     * @return {@code CAMPO_NO_VALIDO} en {@code idSeguimiento} si no es positivo
     */
    public static Optional<ErrorCampo> validarId(long idSeguimiento) {
        if (idSeguimiento <= 0) {
            return Optional.of(new ErrorCampo(ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO,
                    CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }
}
