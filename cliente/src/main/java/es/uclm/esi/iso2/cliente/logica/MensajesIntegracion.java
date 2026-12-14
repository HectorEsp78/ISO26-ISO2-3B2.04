package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

/** Mensajes de CU20 para el administrador. */
public final class MensajesIntegracion {

    public static final String SIN_SISTEMAS = "No hay ningún sistema externo dado de alta.";
    public static final String SISTEMA_CREADO = "Sistema externo dado de alta. Pruébalo con «Probar conexión».";
    public static final String SISTEMA_MODIFICADO = "Sistema externo modificado.";
    public static final String SISTEMA_MODIFICADO_SIN_PROBAR =
            "Sistema externo modificado. Ha cambiado su dirección o su tipo: vuelve a probar la conexión.";
    public static final String SISTEMA_ACTIVADO = "Sistema externo activado.";
    public static final String SISTEMA_DESACTIVADO = "Sistema externo desactivado: ya no se usará ni se podrá probar.";

    private MensajesIntegracion() {
    }

    /** Mensaje tras probar la conexión: si ha ido bien y lo que ha respondido el sistema. */
    public static String resultadoPrueba(boolean correcta, String detalle) {
        String inicio = correcta ? "Conexión correcta. " : "La conexión ha fallado. ";
        return detalle == null || detalle.isBlank() ? inicio.strip() : inicio + detalle;
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloIntegracion.CAMPO_ID -> "Sistema";
            case ProtocoloIntegracion.CAMPO_NOMBRE -> "Nombre";
            case ProtocoloIntegracion.CAMPO_TIPO -> "Tipo";
            case ProtocoloIntegracion.CAMPO_DIRECCION -> "Dirección";
            case ProtocoloIntegracion.CAMPO_ACTIVO -> "Estado";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloIntegracion.CAMPO_ID -> "uno de los sistemas de la tabla";
            case ProtocoloIntegracion.CAMPO_NOMBRE -> "un texto de 1 a 100 caracteres";
            case ProtocoloIntegracion.CAMPO_TIPO -> "uno de los tipos de la lista";
            case ProtocoloIntegracion.CAMPO_DIRECCION ->
                    "una dirección sin espacios como https://servidor/ruta (hasta 255 caracteres), con un esquema "
                            + "que admita el tipo: https o http para la historia clínica; mllp, https o http para "
                            + "admisión; dicom, https o http para RIS/PACS";
            default -> "un valor válido";
        };
    }

    /** Mensaje de un código de error, con el campo si es un error de campo. */
    public static String mensaje(CodigoError codigo, String campo) {
        String etiqueta = etiqueta(campo);
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> etiqueta.isEmpty()
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta + "».";
            case CAMPO_NO_VALIDO -> etiqueta.isEmpty()
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta + "» no es válido: debe ser " + formatoEsperado(campo) + ".";
            case SISTEMA_EXTERNO_NO_ENCONTRADO -> "Ese sistema externo ya no existe. Actualiza la lista.";
            case SISTEMA_EXTERNO_DUPLICADO -> "Ya hay un sistema externo con ese nombre.";
            case SISTEMA_EXTERNO_INACTIVO -> "El sistema está desactivado. Actívalo antes de probar la conexión.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}
