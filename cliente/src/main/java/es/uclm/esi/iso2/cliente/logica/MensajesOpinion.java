package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOpinion;

/**
 * Mensajes de CU04 para el paciente. Se le habla de tú y no se le dan detalles internos: por
 * ejemplo, una prueba de otro paciente se trata igual que una que no existe (DEC-102).
 */
public final class MensajesOpinion {

    public static final String SIN_PRUEBAS =
            "No tienes pruebas realizadas. Aun así puedes registrar una incidencia sobre el servicio.";
    public static final String INCIDENCIA_REGISTRADA = "Hemos registrado tu incidencia. Gracias por avisarnos.";
    public static final String ENCUESTA_REGISTRADA = "Hemos registrado tu encuesta. Gracias por tu opinión.";

    private MensajesOpinion() {
    }

    /** Nombre del campo tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloOpinion.CAMPO_DNI -> "DNI/NIE";
            case ProtocoloOpinion.CAMPO_CATEGORIA -> "Categoría";
            case ProtocoloOpinion.CAMPO_ID_PRUEBA -> "Prueba";
            case ProtocoloOpinion.CAMPO_DESCRIPCION -> "Descripción";
            case ProtocoloOpinion.CAMPO_TRATO -> "Trato recibido";
            case ProtocoloOpinion.CAMPO_ESPERA -> "Tiempo de espera";
            case ProtocoloOpinion.CAMPO_INSTALACIONES -> "Instalaciones";
            case ProtocoloOpinion.CAMPO_COMENTARIO -> "Comentario";
            default -> "";
        };
    }

    /** Qué se espera en cada campo. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloOpinion.CAMPO_DNI -> "un DNI (8 números y letra) o NIE (X, Y o Z, 7 números y letra)";
            case ProtocoloOpinion.CAMPO_CATEGORIA -> "una de las categorías de la lista";
            case ProtocoloOpinion.CAMPO_ID_PRUEBA -> "una de tus pruebas";
            case ProtocoloOpinion.CAMPO_DESCRIPCION, ProtocoloOpinion.CAMPO_COMENTARIO -> "un texto de hasta 500 caracteres";
            case ProtocoloOpinion.CAMPO_TRATO, ProtocoloOpinion.CAMPO_ESPERA, ProtocoloOpinion.CAMPO_INSTALACIONES ->
                    "una valoración de 1 a 5";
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
            case PACIENTE_DE_BAJA -> "Ese paciente está dado de baja y no puede registrar incidencias ni encuestas.";
            case PRUEBA_NO_ENCONTRADA -> "Esa prueba no está entre tus pruebas realizadas.";
            case ENCUESTA_YA_EXISTE -> "Ya has enviado la encuesta de esta prueba. Solo se puede valorar una vez.";
            default -> MensajesError.mensaje(codigo, null);
        };
    }
}
