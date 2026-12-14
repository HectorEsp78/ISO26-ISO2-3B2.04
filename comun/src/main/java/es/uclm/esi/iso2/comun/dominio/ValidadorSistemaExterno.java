package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Optional;

/**
 * Reglas de los datos de un sistema externo de CU20 (DEC-153). Las usan el cliente, antes de enviar,
 * y el servidor, para que los dos apliquen las mismas.
 *
 * <p>Todos los métodos devuelven el primer error encontrado, o vacío si el dato es válido.</p>
 */
public final class ValidadorSistemaExterno {

    /** Longitud máxima del nombre: la de la columna {@code nombre} de {@code sistema_externo}. */
    public static final int MAX_NOMBRE = 100;
    /** Longitud máxima de la dirección: la de la columna {@code direccion}. */
    public static final int MAX_DIRECCION = 255;

    private ValidadorSistemaExterno() {
    }

    public static Optional<ErrorCampo> validarId(Integer id) {
        return id == null ? error(ProtocoloIntegracion.CAMPO_ID, CodigoError.CAMPO_OBLIGATORIO) : Optional.empty();
    }

    public static Optional<ErrorCampo> validarNombre(String nombre) {
        String texto = nombre == null ? "" : nombre.strip();
        if (texto.isEmpty()) {
            return error(ProtocoloIntegracion.CAMPO_NOMBRE, CodigoError.CAMPO_OBLIGATORIO);
        }
        return texto.length() > MAX_NOMBRE
                ? error(ProtocoloIntegracion.CAMPO_NOMBRE, CodigoError.CAMPO_NO_VALIDO)
                : Optional.empty();
    }

    public static Optional<ErrorCampo> validarTipo(TipoSistemaExterno tipo) {
        return tipo == null ? error(ProtocoloIntegracion.CAMPO_TIPO, CodigoError.CAMPO_OBLIGATORIO) : Optional.empty();
    }

    /**
     * La dirección es obligatoria, de hasta {@value #MAX_DIRECCION} caracteres, sin espacios, con la forma
     * {@code esquema://servidor[:puerto][/ruta]} y con un esquema que admita el tipo (por ejemplo,
     * {@code dicom} solo para RIS/PACS). Si el tipo es {@code null} solo se comprueba la forma.
     */
    public static Optional<ErrorCampo> validarDireccion(String direccion, TipoSistemaExterno tipo) {
        String texto = direccion == null ? "" : direccion.strip();
        if (texto.isEmpty()) {
            return error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (texto.length() > MAX_DIRECCION || texto.chars().anyMatch(Character::isWhitespace)) {
            return error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_NO_VALIDO);
        }
        Optional<String> esquema = esquema(texto);
        boolean valida = esquema.isPresent() && (tipo == null || tipo.admiteEsquema(esquema.get()));
        return valida ? Optional.empty() : error(ProtocoloIntegracion.CAMPO_DIRECCION, CodigoError.CAMPO_NO_VALIDO);
    }

    /** Valida, por este orden, nombre, tipo y dirección (el orden del formulario). */
    public static Optional<ErrorCampo> validarDatos(String nombre, TipoSistemaExterno tipo, String direccion) {
        Optional<ErrorCampo> error = validarNombre(nombre);
        if (error.isEmpty()) {
            error = validarTipo(tipo);
        }
        return error.isPresent() ? error : validarDireccion(direccion, tipo);
    }

    /** El esquema en minúsculas si la dirección es una URI absoluta con servidor; vacío si no lo es. */
    static Optional<String> esquema(String direccion) {
        try {
            URI uri = new URI(direccion);
            if (uri.getScheme() == null || uri.getHost() == null) {
                return Optional.empty();
            }
            return Optional.of(uri.getScheme().toLowerCase(Locale.ROOT));
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
    }

    private static Optional<ErrorCampo> error(String campo, CodigoError codigo) {
        return Optional.of(new ErrorCampo(campo, codigo));
    }
}
