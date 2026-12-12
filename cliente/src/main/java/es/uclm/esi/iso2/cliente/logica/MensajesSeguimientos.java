package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;

/**
 * Traducción de códigos de error y campos de CU07 a mensajes claros para el médico.
 */
public final class MensajesSeguimientos {

    public static final String SIN_RESULTADOS = "No se han encontrado prescripciones de seguimiento para esos criterios.";

    private MensajesSeguimientos() {
    }

    public static String mensaje(CodigoError codigo, String campo) {
        String etiqueta = etiquetaCampo(campo);
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> etiqueta.isEmpty()
                    ? "Falta un dato obligatorio."
                    : "El campo «" + etiqueta + "» es obligatorio.";
            case CAMPO_NO_VALIDO -> etiqueta.isEmpty()
                    ? "Alguno de los datos introducidos no es válido."
                    : "El valor de «" + etiqueta + "» no es válido.";
            case PACIENTE_NO_ENCONTRADO -> "El paciente indicado no está registrado en el sistema (CU12).";
            case PACIENTE_DE_BAJA -> "El paciente está dado de baja y no se le pueden prescribir seguimientos.";
            case TIPO_PRUEBA_NO_ENCONTRADO -> "El tipo de prueba seleccionado no existe en el catálogo.";
            case TIPO_PRUEBA_INACTIVO -> "El tipo de prueba seleccionado está inactivo en el catálogo.";
            case PERIODICIDAD_NO_VALIDA -> "La periodicidad está fuera del rango permitido (1-365 días, 1-52 semanas, 1-60 meses o 1-5 años).";
            case VIGENCIA_NO_VALIDA -> "La vigencia o el límite de revisiones no son válidos (primera revisión >= hoy, fecha fin >= primera revisión, máximo 1-100).";
            case SEGUIMIENTO_NO_ENCONTRADO -> "No se ha encontrado el seguimiento indicado o pertenece a otro médico.";
            case SEGUIMIENTO_NO_MODIFICABLE -> "El seguimiento ya está finalizado y no admite modificaciones.";
            case SIN_CONEXION -> "No hay conexión con el servidor. Los datos introducidos se han conservado.";
            case RESPUESTA_NO_VALIDA -> "La respuesta recibida del servidor no es válida.";
            default -> "No se ha podido completar la operación (" + codigo.name() + ").";
        };
    }

    public static String etiquetaCampo(String campo) {
        if (campo == null || campo.isBlank()) {
            return "";
        }
        return switch (campo) {
            case ProtocoloSeguimientos.CAMPO_MEDICO -> "Médico";
            case ProtocoloSeguimientos.CAMPO_DNI -> "DNI/NIE del paciente";
            case ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA -> "Tipo de prueba";
            case ProtocoloSeguimientos.CAMPO_INDICACION -> "Indicación clínica";
            case ProtocoloSeguimientos.CAMPO_JUSTIFICACION -> "Justificación";
            case ProtocoloSeguimientos.CAMPO_PRIORIDAD -> "Prioridad";
            case ProtocoloSeguimientos.CAMPO_INTERVALO -> "Intervalo de periodicidad";
            case ProtocoloSeguimientos.CAMPO_UNIDAD -> "Unidad de periodicidad";
            case ProtocoloSeguimientos.CAMPO_PRIMERA_REVISION -> "Fecha de primera revisión";
            case ProtocoloSeguimientos.CAMPO_FECHA_FIN -> "Fecha de fin";
            case ProtocoloSeguimientos.CAMPO_MAX_REVISIONES -> "Número máximo de revisiones";
            case ProtocoloSeguimientos.CAMPO_MOTIVO -> "Motivo de finalización";
            default -> campo;
        };
    }
}
