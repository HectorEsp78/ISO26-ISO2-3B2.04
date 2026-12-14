package es.uclm.esi.iso2.servidor.copiasseguridad;

/**
 * Servidor, puerto y base de datos de MySQL, sacados de la URL JDBC de la configuración (DEC-165).
 *
 * @param host      servidor de MySQL
 * @param puerto    puerto (3306 si la URL no lo indica)
 * @param baseDatos nombre de la base de datos
 */
public record DatosConexionMysql(String host, int puerto, String baseDatos) {

    public static final String PREFIJO = "jdbc:mysql://";
    public static final int PUERTO_POR_DEFECTO = 3306;

    /**
     * Lee una URL {@code jdbc:mysql://host[:puerto]/baseDatos[?parámetros]}.
     *
     * @throws IllegalArgumentException si no tiene esa forma o el puerto no es un número de 1 a 65535
     */
    public static DatosConexionMysql desdeUrl(String url) {
        if (url == null || !url.startsWith(PREFIJO)) {
            throw new IllegalArgumentException("La URL no es de MySQL: " + url);
        }
        String resto = url.substring(PREFIJO.length());
        int parametros = resto.indexOf('?');
        if (parametros >= 0) {
            resto = resto.substring(0, parametros);
        }
        int barra = resto.indexOf('/');
        if (barra <= 0) {
            throw new IllegalArgumentException("Falta el servidor o la base de datos en " + url);
        }
        String servidor = resto.substring(0, barra);
        String baseDatos = resto.substring(barra + 1);
        if (baseDatos.isEmpty() || baseDatos.contains("/")) {
            throw new IllegalArgumentException("Base de datos no válida en " + url);
        }
        int dosPuntos = servidor.indexOf(':');
        if (dosPuntos < 0) {
            return new DatosConexionMysql(servidor, PUERTO_POR_DEFECTO, baseDatos);
        }
        String host = servidor.substring(0, dosPuntos);
        if (host.isEmpty()) {
            throw new IllegalArgumentException("Falta el servidor en " + url);
        }
        return new DatosConexionMysql(host, puerto(servidor.substring(dosPuntos + 1), url), baseDatos);
    }

    private static int puerto(String texto, String url) {
        try {
            int puerto = Integer.parseInt(texto);
            if (puerto >= 1 && puerto <= 65535) {
                return puerto;
            }
        } catch (NumberFormatException e) {
            // se informa abajo
        }
        throw new IllegalArgumentException("Puerto no válido en " + url);
    }
}
