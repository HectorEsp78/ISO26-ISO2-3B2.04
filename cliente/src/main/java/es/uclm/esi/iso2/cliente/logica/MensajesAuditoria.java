package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

public final class MensajesAuditoria {

    public static final String SIN_EVENTOS = "No hay eventos en el periodo.";
    public static final String ACCESO_DENEGADO = "Solo el administrador del sistema puede consultar la auditoría.";
    public static final String EVENTO_NO_ENCONTRADO = "Ese evento de auditoría ya no existe.";

    private MensajesAuditoria() {
    }

    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloAuditoria.CAMPO_DESDE -> "Desde";
            case ProtocoloAuditoria.CAMPO_HASTA -> "Hasta";
            case ProtocoloAuditoria.CAMPO_USUARIO -> "Usuario";
            case ProtocoloAuditoria.CAMPO_OPERACION -> "Operación o módulo";
            case ProtocoloAuditoria.CAMPO_PACIENTE -> "Paciente";
            case ProtocoloAuditoria.CAMPO_RESULTADO -> "Resultado";
            case ProtocoloAuditoria.CAMPO_PAGINA -> "Página";
            case ProtocoloAuditoria.CAMPO_TAMANO -> "Tamaño de página";
            case ProtocoloAuditoria.CAMPO_ID_EVENTO -> "Evento";
            default -> "";
        };
    }

    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloAuditoria.CAMPO_DESDE, ProtocoloAuditoria.CAMPO_HASTA ->
                    "una fecha dd/mm/aaaa, y «Hasta» no puede ser anterior a «Desde»";
            case ProtocoloAuditoria.CAMPO_USUARIO -> "un identificador de 1 a 20 caracteres";
            case ProtocoloAuditoria.CAMPO_OPERACION -> "una operación o un módulo (por ejemplo CU12)";
            case ProtocoloAuditoria.CAMPO_PACIENTE -> "un DNI/NIE de un paciente registrado";
            case ProtocoloAuditoria.CAMPO_RESULTADO -> "EXITO, FALLO o DENEGADO";
            case ProtocoloAuditoria.CAMPO_PAGINA, ProtocoloAuditoria.CAMPO_TAMANO -> "un número mayor que cero";
            case ProtocoloAuditoria.CAMPO_ID_EVENTO -> "un número";
            default -> "un valor válido";
        };
    }

    public static String mensaje(CodigoError codigo, String campo) {
        String etiqueta = etiqueta(campo);
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> etiqueta.isEmpty()
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta + "».";
            case CAMPO_NO_VALIDO -> etiqueta.isEmpty()
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta + "» no es válido: debe ser " + formatoEsperado(campo) + ".";
            case PACIENTE_NO_ENCONTRADO -> "No hay ningún paciente registrado con ese DNI/NIE.";
            case ACCESO_DENEGADO -> ACCESO_DENEGADO;
            case EVENTO_NO_ENCONTRADO -> EVENTO_NO_ENCONTRADO;
            case SESION_NO_VALIDA -> MensajesAcceso.mensaje(codigo, null);
            default -> MensajesError.mensaje(codigo, null);
        };
    }

    public static String recuento(long eventos) {
        return eventos == 1 ? "1 evento." : eventos + " eventos.";
    }
}
