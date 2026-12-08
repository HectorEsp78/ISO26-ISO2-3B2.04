package es.uclm.esi.iso2.cliente.logica;

import es.uclm.esi.iso2.comun.dominio.CampoOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import es.uclm.esi.iso2.comun.dominio.ValidadorOperacionEnCurso;

/**
 * Mensajes de CU22 para el personal administrativo. Al confirmar, los errores de la operación real
 * (CU12 o CU13) se explican con los mensajes de siempre y, si es un lote, con el número de línea.
 */
public final class MensajesOperaciones {

    public static final String SIN_OPERACIONES = "No tienes operaciones guardadas.";
    public static final String GUARDADA = "Operación guardada. Podrás continuarla después; si no la tocas, caduca a las 24 horas.";
    public static final String DESCARTADA = "Operación descartada.";

    private MensajesOperaciones() {
    }

    /** Nombre del dato tal y como aparece en la pantalla. */
    public static String etiqueta(String campo) {
        String nombre = campo == null ? "" : campo;
        switch (nombre) {
            case ProtocoloOperaciones.CAMPO_USUARIO:
                return "Usuario";
            case ProtocoloOperaciones.CAMPO_ID:
                return "Operación";
            case ProtocoloOperaciones.CAMPO_TIPO:
                return "Tipo de operación";
            case ProtocoloOperaciones.CAMPO_DATOS:
                return "Datos";
            default:
                break;
        }
        for (TipoOperacion tipo : TipoOperacion.values()) {
            for (CampoOperacion c : tipo.campos()) {
                if (c.nombre().equals(nombre)) {
                    return c.etiqueta();
                }
            }
        }
        return "";
    }

    /** Qué se espera en un dato guardado, para los errores de formato. */
    public static String formatoEsperado(String campo) {
        return switch (campo == null ? "" : campo) {
            case ProtocoloOperaciones.CAMPO_USUARIO -> "de hasta " + ValidadorOperacionEnCurso.LONGITUD_USUARIO + " caracteres";
            case ProtocoloOperaciones.CAMPO_ID -> "un número";
            case ProtocoloOperaciones.CAMPO_TIPO -> "uno de los tipos de operación";
            case ProtocoloOperaciones.CAMPO_DATOS -> "como máximo " + ValidadorOperacionEnCurso.MAX_CAMPOS
                    + " datos y " + ValidadorOperacionEnCurso.MAX_TOTAL + " caracteres en total";
            default -> "de hasta " + ValidadorOperacionEnCurso.MAX_VALOR + " caracteres para guardarse; el formato se comprueba al confirmar";
        };
    }

    /**
     * Mensaje de un código de error. {@code detalle} es el del protocolo: el dato que falla y, en un
     * lote, la línea ({@code citas:2}).
     */
    public static String mensaje(CodigoError codigo, String detalle) {
        String campo = ProtocoloOperaciones.campoDelDetalle(detalle);
        int linea = ProtocoloOperaciones.lineaDelDetalle(detalle);
        String prefijo = linea > 0 ? "Línea " + linea + ": " : "";
        String etiqueta = etiqueta(campo);
        String texto = switch (codigo) {
            case CAMPO_OBLIGATORIO -> campo == null || etiqueta.isEmpty() ? "Falta un dato obligatorio."
                    : ProtocoloOperaciones.CAMPO_DATOS.equals(campo) ? "No hay ningún dato que guardar: rellena al menos uno."
                    : "Falta el dato obligatorio «" + etiqueta + "».";
            case CAMPO_NO_VALIDO -> campo == null || etiqueta.isEmpty() ? "Hay un dato con un formato no válido."
                    : "El dato «" + etiqueta + "» no es válido: debe ser " + formatoEsperado(campo) + ".";
            case OPERACION_NO_ENCONTRADA -> "Esa operación guardada no existe o no es tuya.";
            case OPERACION_CADUCADA -> "Esa operación ha caducado: llevaba más de 24 horas sin guardarse.";
            case OPERACION_NO_EN_CURSO -> "Esa operación ya se ha confirmado o descartado y no se puede cambiar.";
            default -> MensajesError.mensaje(codigo, null);
        };
        return prefijo + texto;
    }

    /**
     * Dato de la pantalla que hay que señalar para un error, aunque el protocolo no lo diga (por
     * ejemplo el DNI en {@link CodigoError#DNI_DUPLICADO}); {@code null} si no hay ninguno.
     */
    public static String campoAfectado(CodigoError codigo, String detalle) {
        String campo = ProtocoloOperaciones.campoDelDetalle(detalle);
        boolean deCampo = codigo == CodigoError.CAMPO_OBLIGATORIO || codigo == CodigoError.CAMPO_NO_VALIDO;
        if (campo != null && (deCampo || esDato(campo))) {
            return campo;
        }
        return switch (codigo) {
            case DNI_DUPLICADO, PACIENTE_NO_ENCONTRADO, PACIENTE_DE_BAJA -> "dni";
            case TARJETA_DUPLICADA -> "tarjetaSanitaria";
            case FECHA_PASADA, FUERA_DE_HORARIO -> "inicio";
            case TIPO_PRUEBA_NO_ENCONTRADO, TIPO_PRUEBA_INACTIVO -> "idTipoPrueba";
            default -> null;
        };
    }

    private static boolean esDato(String campo) {
        for (TipoOperacion tipo : TipoOperacion.values()) {
            if (tipo.admiteCampo(campo)) {
                return true;
            }
        }
        return false;
    }
}
