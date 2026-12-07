package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

/**
 * Mensajes de CU03 para el paciente. Se le habla de tú y no se le dan detalles internos: por
 * ejemplo, una prueba de otro paciente se trata igual que una que no existe (DEC-102).
 */
public final class MensajesHistorial {

    public static final String SIN_PRUEBAS = "No tienes pruebas realizadas.";
    public static final String SIN_PRUEBAS_EN_FECHAS = "No tienes pruebas realizadas entre esas fechas.";
    public static final String INFORME_NO_DISPONIBLE =
            "El informe de esta prueba todavía no está disponible. Te avisaremos cuando lo esté.";

    private MensajesHistorial() {
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloHistorial.CAMPO_DNI -> "DNI/NIE";
            case ProtocoloHistorial.CAMPO_DESDE -> "Desde";
            case ProtocoloHistorial.CAMPO_HASTA -> "Hasta";
            case ProtocoloHistorial.CAMPO_ID_PRUEBA -> "Prueba";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloHistorial.CAMPO_DNI -> "un DNI (8 números y letra) o NIE (X, Y o Z, 7 números y letra)";
            case ProtocoloHistorial.CAMPO_DESDE, ProtocoloHistorial.CAMPO_HASTA ->
                    "una fecha dd/mm/aaaa, y «Hasta» no puede ser anterior a «Desde»";
            case ProtocoloHistorial.CAMPO_ID_PRUEBA -> "un número";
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
            case PACIENTE_NO_ENCONTRADO -> "No hay ningún paciente registrado con ese DNI/NIE.";
            case PACIENTE_DE_BAJA -> "Ese paciente está dado de baja y no puede consultar su historial.";
            case PRUEBA_NO_ENCONTRADA -> "Esa prueba no está en tu historial.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}
