package es.uclm.esi.iso2.servidor.configuracion;

import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base de datos H2 en memoria para las pruebas de CU17, con el mismo esquema que MySQL. Cada llamada
 * a {@link #nueva()} crea una base de datos nueva con:
 *
 * <ul>
 *   <li>Tipos de prueba: 1 «Radiografía de tórax» (15 min, sin preparación), 2 «Ecografía abdominal»
 *       (30 min, ayuno), 3 «TAC craneal» (30 min, con contraste y consentimiento) y 4 «Gammagrafía»
 *       (45 min, desactivada).</li>
 *   <li>Horario: de lunes a viernes, de 08:00 a 20:00 (sábado y domingo cerrado).</li>
 * </ul>
 */
public final class BaseDatosConfiguracion {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosConfiguracion() {
    }

    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:configuracion" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        cargarDatos(conexiones);
        return conexiones;
    }

    /** Inserta los tipos de prueba y el horario de ejemplo en una base de datos que ya tiene el esquema. */
    public static void cargarDatos(FabricaConexiones conexiones) {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO tipo_prueba (id, nombre, duracion_minutos, preparacion, requiere_contraste, "
                    + "requiere_consentimiento, activo) VALUES "
                    + "(1, 'Radiografía de tórax', 15, NULL, FALSE, FALSE, TRUE), "
                    + "(2, 'Ecografía abdominal', 30, 'Ayuno de 6 horas', FALSE, FALSE, TRUE), "
                    + "(3, 'TAC craneal', 30, 'Retirar objetos metálicos', TRUE, TRUE, TRUE), "
                    + "(4, 'Gammagrafía', 45, NULL, FALSE, TRUE, FALSE)");
            st.executeUpdate("INSERT INTO horario_centro (dia_semana, apertura, cierre) VALUES "
                    + "(1, '08:00:00', '20:00:00'), (2, '08:00:00', '20:00:00'), (3, '08:00:00', '20:00:00'), "
                    + "(4, '08:00:00', '20:00:00'), (5, '08:00:00', '20:00:00')");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron cargar los datos de ejemplo", e);
        }
    }
}
