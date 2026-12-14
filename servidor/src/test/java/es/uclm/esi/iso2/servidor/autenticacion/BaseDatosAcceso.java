package es.uclm.esi.iso2.servidor.autenticacion;

import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base de datos H2 en memoria para las pruebas de CU23, con el mismo esquema que MySQL y estos usuarios,
 * todos con la contraseña {@code clave}: {@code admin1} (administrador), {@code medico1} (médico) y
 * {@code baja1} (administrativo desactivado).
 */
public final class BaseDatosAcceso {

    public static final String CONTRASENA = "clave";
    /** Iteraciones con las que se calculan los hashes de ejemplo; el servicio de la prueba usa las mismas. */
    public static final int ITERACIONES = 10;

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosAcceso() {
    }

    public static FabricaConexiones nueva() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:acceso" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        insertar(conexiones, "admin1", "ADMINISTRADOR", true);
        insertar(conexiones, "medico1", "MEDICO", true);
        insertar(conexiones, "baja1", "ADMINISTRATIVO", false);
        return conexiones;
    }

    private static void insertar(FabricaConexiones conexiones, String id, String rol, boolean activo) {
        HasheadorContrasenas hasheador = new HasheadorContrasenas(ITERACIONES);
        byte[] sal = hasheador.nuevaSal();
        try (Connection c = conexiones.abrir();
             PreparedStatement usuario = c.prepareStatement("INSERT INTO usuario (id, rol, activo) VALUES (?, ?, ?)");
             PreparedStatement credencial = c.prepareStatement(
                     "INSERT INTO credencial (id_usuario, hash, sal) VALUES (?, ?, ?)")) {
            usuario.setString(1, id);
            usuario.setString(2, rol);
            usuario.setBoolean(3, activo);
            usuario.executeUpdate();
            credencial.setString(1, id);
            credencial.setString(2, HasheadorContrasenas.aBase64(hasheador.hash(CONTRASENA, sal)));
            credencial.setString(3, HasheadorContrasenas.aBase64(sal));
            credencial.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron cargar los usuarios de ejemplo", e);
        }
    }
}
