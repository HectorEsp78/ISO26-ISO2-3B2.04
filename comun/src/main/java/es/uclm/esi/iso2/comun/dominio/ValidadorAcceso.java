package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAcceso;

import java.util.ArrayList;
import java.util.List;

/**
 * Reglas de validación de CU23 (DEC-160). Las usan el cliente, antes de enviar la petición, y el
 * servidor, que vuelve a comprobarlas. Devuelve todos los errores a la vez, en este orden:
 * identificador y contraseña.
 */
public final class ValidadorAcceso {

    public static final int MAX_IDENTIFICADOR = 20;
    public static final int MAX_CONTRASENA = 128;

    /**
     * @return lista vacía si los datos son válidos; si no, un {@link ErrorCampo} por campo:
     *         {@code CAMPO_OBLIGATORIO} si falta (el identificador no puede ser solo espacios) o
     *         {@code CAMPO_NO_VALIDO} si supera la longitud máxima
     */
    public List<ErrorCampo> validar(DatosAcceso datos) {
        List<ErrorCampo> errores = new ArrayList<>();
        String identificador = datos == null ? null : datos.identificador();
        String contrasena = datos == null ? null : datos.contrasena();

        if (identificador == null || identificador.isBlank()) {
            errores.add(new ErrorCampo(ProtocoloAcceso.CAMPO_IDENTIFICADOR, CodigoError.CAMPO_OBLIGATORIO));
        } else if (identificador.length() > MAX_IDENTIFICADOR) {
            errores.add(new ErrorCampo(ProtocoloAcceso.CAMPO_IDENTIFICADOR, CodigoError.CAMPO_NO_VALIDO));
        }
        if (contrasena == null || contrasena.isEmpty()) {
            errores.add(new ErrorCampo(ProtocoloAcceso.CAMPO_CONTRASENA, CodigoError.CAMPO_OBLIGATORIO));
        } else if (contrasena.length() > MAX_CONTRASENA) {
            errores.add(new ErrorCampo(ProtocoloAcceso.CAMPO_CONTRASENA, CodigoError.CAMPO_NO_VALIDO));
        }
        return errores;
    }
}
