package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.util.Optional;

/**
 * Validaciones de CU06 que comparten el cliente y el servidor (DEC-081).
 *
 * <p>Antes de validar se eliminan los espacios del principio y del final de los textos y se
 * normaliza el DNI/NIE. El servidor valida siempre, aunque el cliente ya lo haya hecho.</p>
 */
public final class ValidadorSolicitud {

    /** Longitud máxima del identificador del médico (DEC-081). */
    public static final int MAX_MEDICO = 20;
    /** Longitud máxima de la indicación clínica y de la justificación (DEC-081). */
    public static final int MAX_TEXTO = 500;

    /** Quita los espacios del principio y del final; un texto {@code null} queda vacío. */
    public String normalizar(String texto) {
        return texto == null ? "" : texto.strip();
    }

    /** Copia de los datos con el DNI normalizado y los textos sin espacios. */
    public DatosSolicitud normalizar(DatosSolicitud datos) {
        return new DatosSolicitud(Paciente.normalizarDni(datos.dniPaciente()), datos.idTipoPrueba(),
                normalizar(datos.indicacionClinica()), normalizar(datos.justificacion()), datos.prioridad());
    }

    /**
     * Valida el médico y los datos de la solicitud y devuelve el primer error, en el orden de la
     * tabla de DEC-081. La lista está vacía si todo es válido.
     */
    public Optional<ErrorCampo> validar(String idMedico, DatosSolicitud datos) {
        DatosSolicitud d = normalizar(datos);
        String medico = normalizar(idMedico);

        Optional<ErrorCampo> error = validarDni(d.dniPaciente());
        if (error.isPresent()) {
            return error;
        }
        error = validarMedicoNormalizado(medico);
        if (error.isPresent()) {
            return error;
        }
        error = validarTipo(d.idTipoPrueba());
        if (error.isPresent()) {
            return error;
        }
        error = validarTexto(d.indicacionClinica(), ProtocoloSolicitudes.CAMPO_INDICACION);
        if (error.isPresent()) {
            return error;
        }
        error = validarTexto(d.justificacion(), ProtocoloSolicitudes.CAMPO_JUSTIFICACION);
        if (error.isPresent()) {
            return error;
        }
        if (d.prioridad() == null) {
            return error(ProtocoloSolicitudes.CAMPO_PRIORIDAD, CodigoError.CAMPO_OBLIGATORIO);
        }
        return Optional.empty();
    }

    private static Optional<ErrorCampo> validarDni(String dni) {
        if (dni.isEmpty()) {
            return error(ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (!ValidadorPaciente.dniValido(dni)) {
            return error(ProtocoloSolicitudes.CAMPO_DNI, CodigoError.CAMPO_NO_VALIDO);
        }
        return Optional.empty();
    }

    /**
     * Valida solo el identificador del médico (por ejemplo, al buscar sus solicitudes) y devuelve
     * el primer error. La lista está vacía si es válido.
     */
    public Optional<ErrorCampo> validarMedico(String idMedico) {
        return validarMedicoNormalizado(normalizar(idMedico));
    }

    private static Optional<ErrorCampo> validarMedicoNormalizado(String medico) {
        if (medico.isEmpty()) {
            return error(ProtocoloSolicitudes.CAMPO_MEDICO, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (medico.length() > MAX_MEDICO) {
            return error(ProtocoloSolicitudes.CAMPO_MEDICO, CodigoError.CAMPO_NO_VALIDO);
        }
        return Optional.empty();
    }

    private static Optional<ErrorCampo> validarTipo(int idTipoPrueba) {
        if (idTipoPrueba == 0) {
            return error(ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (idTipoPrueba < 0) {
            return error(ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, CodigoError.CAMPO_NO_VALIDO);
        }
        return Optional.empty();
    }

    private static Optional<ErrorCampo> validarTexto(String texto, String campo) {
        if (texto.isEmpty()) {
            return error(campo, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (texto.length() > MAX_TEXTO) {
            return error(campo, CodigoError.CAMPO_NO_VALIDO);
        }
        return Optional.empty();
    }

    private static Optional<ErrorCampo> error(String campo, CodigoError codigo) {
        return Optional.of(new ErrorCampo(campo, codigo));
    }
}
