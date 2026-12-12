package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;

/**
 * Traduce los códigos de error de CU01 en mensajes comprensibles para el paciente (RC-01).
 */
public final class MensajesCitasPaciente {

    private MensajesCitasPaciente() {
    }

    /** Etiqueta visible de cada campo del formulario o petición. */
    public static String etiqueta(String campo) {
        return switch (campo) {
            case ProtocoloCitasPaciente.CAMPO_DNI -> "DNI/NIE del paciente";
            case GestorCitasPacienteCliente.CAMPO_NUEVA_FECHA -> "Nueva fecha propuesta";
            case GestorCitasPacienteCliente.CAMPO_NUEVA_HORA -> "Nueva hora propuesta";
            case ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA -> "Nueva fecha y hora propuestas";
            case ProtocoloCitasPaciente.CAMPO_MOTIVO -> "Motivo";
            default -> campo;
        };
    }

    /** Descripción del formato esperado para los campos validados en cliente. */
    public static String formatoEsperado(String campo) {
        return switch (campo) {
            case ProtocoloCitasPaciente.CAMPO_DNI -> MensajesError.formatoEsperado(CampoPaciente.DNI);
            case GestorCitasPacienteCliente.CAMPO_NUEVA_FECHA -> "una fecha dd/mm/aaaa";
            case GestorCitasPacienteCliente.CAMPO_NUEVA_HORA -> "una hora hh:mm, por ejemplo 10:00";
            case ProtocoloCitasPaciente.CAMPO_NUEVA_FECHA_HORA -> "una fecha y hora futuras en formato válido";
            case ProtocoloCitasPaciente.CAMPO_MOTIVO -> "un texto de hasta 250 caracteres";
            default -> "un valor válido";
        };
    }

    /** Traduce un código de error y su detalle opcional en un mensaje claro para el paciente. */
    public static String mensaje(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case SIN_CONEXION -> "No se ha podido conectar con el servidor. Inténtelo de nuevo más tarde.";
            case CITA_NO_MODIFICABLE -> "No es posible realizar acciones sobre una cita cancelada o pasada.";
            case CITA_NO_AUTORIZADA -> "No tiene permisos para operar sobre la cita seleccionada.";
            case CITA_NO_ENCONTRADA -> "No se ha encontrado la cita seleccionada.";
            case FECHA_PASADA -> "La nueva fecha y hora propuestas deben ser posteriores al momento actual.";
            case FUERA_DE_HORARIO -> "La nueva fecha y hora deben estar dentro del horario de atención "
                    + "(lunes a viernes, de 08:00 a 20:00).";
            case SIN_DISPONIBILIDAD -> "No hay hueco disponible para la especialidad y facultativo "
                    + "en la fecha y hora propuestas.";
            case PACIENTE_NO_ENCONTRADO -> "No existe ningún paciente registrado con ese DNI/NIE.";
            case PACIENTE_DE_BAJA -> "El paciente está dado de baja y no puede gestionar citas.";
            case CAMPO_OBLIGATORIO -> detalle == null
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta(detalle) + "».";
            case CAMPO_NO_VALIDO -> detalle == null
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta(detalle) + "» no es válido: debe ser " + formatoEsperado(detalle) + ".";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}
