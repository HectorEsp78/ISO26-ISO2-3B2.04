package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;

/** Mensajes de CU17 para el administrador. */
public final class MensajesConfiguracion {

    public static final String SIN_TIPOS = "No hay ningún tipo de prueba configurado.";
    public static final String TIPO_CREADO = "Tipo de prueba creado.";
    public static final String TIPO_MODIFICADO = "Tipo de prueba modificado.";
    public static final String TIPO_ACTIVADO = "Tipo de prueba activado: ya se puede solicitar.";
    public static final String TIPO_DESACTIVADO =
            "Tipo de prueba desactivado: no se podrá solicitar, pero lo ya solicitado no cambia.";
    public static final String SELECCIONA_TIPO = "Selecciona un tipo de prueba de la tabla.";

    private MensajesConfiguracion() {
    }

    /** Mensaje al guardar el horario de un día: dice si queda cerrado. */
    public static String horarioGuardado(int dia, boolean cerrado) {
        String nombre = FormatosConfiguracion.nombreDia(dia).toLowerCase();
        return cerrado ? "El " + nombre + " queda cerrado." : "Horario del " + nombre + " guardado.";
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloConfiguracion.CAMPO_ID_TIPO -> "Tipo de prueba";
            case ProtocoloConfiguracion.CAMPO_NOMBRE -> "Nombre";
            case ProtocoloConfiguracion.CAMPO_DURACION -> "Duración";
            case ProtocoloConfiguracion.CAMPO_PREPARACION -> "Preparación";
            case ProtocoloConfiguracion.CAMPO_CONTRASTE -> "Requiere contraste";
            case ProtocoloConfiguracion.CAMPO_CONSENTIMIENTO -> "Requiere consentimiento";
            case ProtocoloConfiguracion.CAMPO_ACTIVO -> "Estado";
            case ProtocoloConfiguracion.CAMPO_DIA -> "Día";
            case ProtocoloConfiguracion.CAMPO_TRAMOS -> "Horario";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloConfiguracion.CAMPO_ID_TIPO -> "uno de los tipos de la tabla";
            case ProtocoloConfiguracion.CAMPO_NOMBRE -> "un texto de 1 a 100 caracteres";
            case ProtocoloConfiguracion.CAMPO_DURACION -> "un número de minutos entre 5 y 480, de 5 en 5";
            case ProtocoloConfiguracion.CAMPO_PREPARACION -> "un texto de hasta 500 caracteres";
            case ProtocoloConfiguracion.CAMPO_DIA -> "un día de la semana de la tabla";
            case ProtocoloConfiguracion.CAMPO_TRAMOS ->
                    "hasta 4 tramos como 08:00-14:00, separados por comas, con horas de 5 en 5 minutos y la "
                            + "apertura antes del cierre (vacío = cerrado)";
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
            case TIPO_PRUEBA_NO_ENCONTRADO -> "Ese tipo de prueba ya no existe. Actualiza la lista.";
            case TIPO_PRUEBA_DUPLICADO -> "Ya hay un tipo de prueba con ese nombre.";
            case HORARIO_SOLAPADO -> "Hay tramos que se solapan en ese día. Corrígelos y vuelve a guardar.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}
