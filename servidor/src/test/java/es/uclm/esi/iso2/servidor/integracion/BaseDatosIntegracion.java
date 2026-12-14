package es.uclm.esi.iso2.servidor.integracion;

import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base de datos H2 en memoria para las pruebas de CU20, con el mismo esquema que MySQL. Cada llamada a
 * {@link #nueva()} crea una base de datos nueva con:
 *
 * <ul>
 *   <li>1 «Historia clínica» (HCE, {@code https://hce.example/fhir}, activo, sin probar).</li>
 *   <li>2 «Admisión» (ADMISION, {@code mllp://admision.example:2575}, activo, CORRECTA el 01/12/2026 10:00).</li>
 *   <li>3 «PACS antiguo» (RIS_PACS, {@code dicom://pacs.invalid:104}, desactivado, FALLIDA el 02/12/2026 09:30).</li>
 * </ul>
 */
public final class BaseDatosIntegracion {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosIntegracion() {
    }

    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:integracion" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        cargarDatos(conexiones);
        return conexiones;
    }

    /** Inserta los sistemas de ejemplo en una base de datos que ya tiene el esquema. */
    public static void cargarDatos(FabricaConexiones conexiones) {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO sistema_externo (id, nombre, tipo, direccion, activo, estado_conexion, "
                    + "ultima_prueba) VALUES "
                    + "(1, 'Historia clínica', 'HCE', 'https://hce.example/fhir', TRUE, 'SIN_PROBAR', NULL), "
                    + "(2, 'Admisión', 'ADMISION', 'mllp://admision.example:2575', TRUE, 'CORRECTA', "
                    + "'2026-12-01 10:00:00'), "
                    + "(3, 'PACS antiguo', 'RIS_PACS', 'dicom://pacs.invalid:104', FALSE, 'FALLIDA', "
                    + "'2026-12-02 09:30:00')");
            st.executeUpdate("ALTER TABLE sistema_externo ALTER COLUMN id RESTART WITH 4");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron cargar los datos de ejemplo", e);
        }
    }
}
