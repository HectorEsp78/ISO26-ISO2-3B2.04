package es.uclm.esi.iso2.servidor.autenticacion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.Rol;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Acceso a datos de CU23 con H2 en modo MySQL: SQL y restricciones de las tablas usuario y credencial. */
class CredencialDAOTest {

    private FabricaConexiones conexiones;
    private CredencialDAO dao;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosAcceso.nueva();
        dao = new CredencialDAO(conexiones);
    }

    @Test
    @DisplayName("buscar: lee rol, estado, hash, sal, intentos y bloqueo del usuario")
    void buscaUsuario() {
        CuentaAcceso cuenta = dao.buscar("medico1").orElseThrow();
        assertEquals("medico1", cuenta.idUsuario());
        assertEquals(Rol.MEDICO, cuenta.rol());
        assertTrue(cuenta.activo());
        assertEquals(0, cuenta.intentosFallidos());
        assertNull(cuenta.bloqueadoHasta());
        assertNotNull(cuenta.hash());
        assertNotNull(cuenta.sal());
        assertFalse(dao.buscar("baja1").orElseThrow().activo());
    }

    @Test
    @DisplayName("buscar: un identificador que no existe, o vacío, da resultado vacío")
    void noEncuentra() {
        assertTrue(dao.buscar("nadie").isEmpty());
        assertTrue(dao.buscar("").isEmpty());
    }

    @Test
    @DisplayName("El hash guardado se corresponde con la contraseña de ejemplo")
    void hashGuardado() {
        CuentaAcceso cuenta = dao.buscar("admin1").orElseThrow();
        assertTrue(new HasheadorContrasenas(BaseDatosAcceso.ITERACIONES).coincide(BaseDatosAcceso.CONTRASENA,
                HasheadorContrasenas.deBase64(cuenta.sal()), HasheadorContrasenas.deBase64(cuenta.hash())));
    }

    @Test
    @DisplayName("registrarFallo guarda los intentos y el bloqueo; reiniciarIntentos los borra")
    void registraYReinicia() {
        Instant hasta = Instant.parse("2026-12-14T10:15:00Z");
        dao.registrarFallo("medico1", 5, hasta);
        CuentaAcceso cuenta = dao.buscar("medico1").orElseThrow();
        assertEquals(5, cuenta.intentosFallidos());
        assertEquals(hasta.truncatedTo(ChronoUnit.SECONDS), cuenta.bloqueadoHasta().truncatedTo(ChronoUnit.SECONDS));

        dao.reiniciarIntentos("medico1");
        cuenta = dao.buscar("medico1").orElseThrow();
        assertEquals(0, cuenta.intentosFallidos());
        assertNull(cuenta.bloqueadoHasta());
    }

    @Test
    @DisplayName("registrarFallo sin bloqueo deja el bloqueo vacío y solo cambia al usuario indicado")
    void falloSinBloqueo() {
        dao.registrarFallo("medico1", 2, null);
        assertEquals(2, dao.buscar("medico1").orElseThrow().intentosFallidos());
        assertNull(dao.buscar("medico1").orElseThrow().bloqueadoHasta());
        assertEquals(0, dao.buscar("admin1").orElseThrow().intentosFallidos());
    }

    @Test
    @DisplayName("Restricciones: no hay credencial sin usuario, ni intentos negativos, ni rol desconocido")
    void restricciones() throws SQLException {
        try (var c = conexiones.abrir(); var st = c.createStatement()) {
            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO credencial (id_usuario, hash, sal) VALUES ('fantasma', 'h', 's')"));
            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "INSERT INTO usuario (id, rol, activo) VALUES ('raro', 'JEFE', TRUE)"));
            assertThrows(SQLException.class, () -> st.executeUpdate(
                    "UPDATE credencial SET intentos_fallidos = -1 WHERE id_usuario = 'medico1'"));
        }
    }

    @Test
    @DisplayName("Si la base de datos falla se lanza ErrorPersistencia en las tres operaciones")
    void errorDeBaseDeDatos() {
        CredencialDAO roto = new CredencialDAO(() -> {
            throw new SQLException("sin conexión");
        });
        assertThrows(ErrorPersistencia.class, () -> roto.buscar("medico1"));
        assertThrows(ErrorPersistencia.class, () -> roto.registrarFallo("medico1", 1, null));
        assertThrows(ErrorPersistencia.class, () -> roto.reiniciarIntentos("medico1"));
    }
}
