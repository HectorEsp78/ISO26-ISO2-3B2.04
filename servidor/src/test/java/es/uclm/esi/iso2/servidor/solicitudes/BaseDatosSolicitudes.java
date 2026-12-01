package es.uclm.esi.iso2.servidor.solicitudes;

import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base de datos H2 en memoria para las pruebas de CU06, creada con los mismos scripts que MySQL.
 * Cada llamada crea una base de datos nueva con el esquema y los datos de ejemplo.
 */
public final class BaseDatosSolicitudes {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosSolicitudes() {
    }

    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:solicitudes" + CONTADOR.incrementAndGet()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        return conexiones;
    }
}
