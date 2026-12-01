package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base de datos H2 en memoria para las pruebas de CU09, creada con el mismo esquema que MySQL.
 * Cada llamada crea una base de datos nueva y vacía.
 */
public final class BaseDatosInformes {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosInformes() {
    }

    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:informes" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        return conexiones;
    }
}
