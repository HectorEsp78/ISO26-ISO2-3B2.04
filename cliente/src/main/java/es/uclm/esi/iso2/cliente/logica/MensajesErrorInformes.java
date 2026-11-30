package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

/**
 * Traduce los errores del protocolo de CU09 (DEC-070) a mensajes para el médico.
 */
public final class MensajesErrorInformes {

    /** Campo del formulario que corresponde a la prueba. */
    public static final String CAMPO_PRUEBA = "idPrueba";

    private MensajesErrorInformes() {
    }

    /** Nombre del campo tal como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        if (campo == null) {
            return "";
        }
        return switch (campo) {
            case ValidadorInforme.CAMPO_HALLAZGOS -> "Hallazgos";
            case ValidadorInforme.CAMPO_CONCLUSION -> "Conclusión";
            case ValidadorInforme.CAMPO_NOMBRE -> "Nombre del fichero";
            case ValidadorInforme.CAMPO_CONTENIDO -> "Contenido de la imagen";
            case CAMPO_PRUEBA -> "Prueba";
            case "dni" -> "DNI/NIE";
            case "desde" -> "Fecha desde";
            case "hasta" -> "Fecha hasta";
            default -> campo;
        };
    }

    /** Explicación de lo que se espera en cada campo (DEC-068). */
    public static String formatoEsperado(String campo) {
        if (campo == null) {
            return "un valor válido";
        }
        return switch (campo) {
            case ValidadorInforme.CAMPO_HALLAZGOS -> "un texto de hasta " + ValidadorInforme.MAX_HALLAZGOS + " caracteres";
            case ValidadorInforme.CAMPO_CONCLUSION -> "un texto de hasta " + ValidadorInforme.MAX_CONCLUSION + " caracteres";
            case ValidadorInforme.CAMPO_NOMBRE -> "un nombre de hasta " + ValidadorInforme.MAX_NOMBRE
                    + " caracteres, sin «/» ni «\\»";
            case CAMPO_PRUEBA -> "el número de una prueba";
            case "dni" -> "un DNI/NIE válido, con la letra de control correcta";
            case "hasta" -> "una fecha igual o posterior a la fecha «desde»";
            default -> "un valor válido";
        };
    }

    /**
     * Mensaje para un código de error y, si lo hay, su detalle (el campo afectado o, en
     * {@link CodigoError#INFORME_YA_EXISTE}, el identificador del informe existente).
     */
    public static String mensaje(CodigoError codigo, String detalle) {
        return switch (codigo) {
            case CAMPO_OBLIGATORIO -> detalle == null
                    ? "Falta un campo obligatorio."
                    : "Falta el campo obligatorio «" + etiqueta(detalle) + "».";
            case CAMPO_NO_VALIDO -> detalle == null
                    ? "Hay un campo con un formato no válido."
                    : "El campo «" + etiqueta(detalle) + "» no es válido: debe ser " + formatoEsperado(detalle) + ".";
            case PRUEBA_NO_ENCONTRADA -> "No existe ninguna prueba con ese número.";
            case PRUEBA_NO_REALIZADA -> "La prueba todavía no se ha realizado: solo se puede informar una prueba realizada.";
            case PRUEBA_NO_PERMITIDA -> "No tienes permiso para esta prueba: solo puedes informar las de tus pacientes.";
            case INFORME_YA_EXISTE -> detalle == null
                    ? "Ya existe un informe para esa prueba."
                    : "Ya existe un informe para esa prueba (informe n.º " + detalle + ").";
            case INFORME_NO_ENCONTRADO -> "No existe ese informe, o no es de uno de tus pacientes.";
            case INFORME_NO_EDITABLE -> "El informe ya está finalizado y no se puede modificar.";
            case IMAGEN_FORMATO_NO_VALIDO -> "El formato de la imagen no es válido: solo se admiten ficheros JPG y PNG.";
            case IMAGEN_DEMASIADO_GRANDE -> "La imagen es demasiado grande: el máximo es de 5 MB.";
            case IMAGEN_NO_DISPONIBLE -> "La imagen no está disponible.";
            case PETICION_NO_VALIDA -> "El servidor no ha entendido la petición. Avisa al administrador del sistema.";
            case ERROR_INTERNO -> "Se ha producido un error en el servidor. Inténtalo de nuevo más tarde.";
            case SIN_CONEXION -> "No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.";
            case RESPUESTA_NO_VALIDA -> "El servidor ha enviado una respuesta no válida. Avisa al administrador del sistema.";
            default -> "Se ha producido un error inesperado (" + codigo.name() + ").";
        };
    }
}
