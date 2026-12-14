package es.uclm.esi.iso2.servidor.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Acceso a datos de CU20 con H2 en modo MySQL: SQL y restricciones de la tabla {@code sistema_externo}. */
class IntegracionDAOTest {

    private IntegracionDAO dao;

    @BeforeEach
    void preparar() {
        dao = new IntegracionDAO(BaseDatosIntegracion.nueva());
    }

    @Test
    @DisplayName("CP-CU20-18: se leen todos los sistemas ordenados por nombre, con su estado y su última prueba")
    void listarYBuscar() {
        assertEquals(List.of(2, 1, 3), dao.listar().stream().map(SistemaExterno::id).toList());
        SistemaExterno admision = dao.buscar(2).orElseThrow();
        assertEquals(TipoSistemaExterno.ADMISION, admision.tipo());
        assertEquals(EstadoConexion.CORRECTA, admision.estadoConexion());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), admision.ultimaPrueba());
        assertNull(dao.buscar(1).orElseThrow().ultimaPrueba());
        assertFalse(dao.buscar(3).orElseThrow().activo());
        assertTrue(dao.buscar(99).isEmpty());
    }

    @Test
    @DisplayName("CP-CU20-19: el nombre se compara sin distinguir mayúsculas y sin contar el propio sistema")
    void existeNombre() {
        assertTrue(dao.existeNombre("HISTORIA CLÍNICA", 0));
        assertTrue(dao.existeNombre("Historia clínica", 2));
        assertFalse(dao.existeNombre("Historia clínica", 1));
        assertFalse(dao.existeNombre("Laboratorio", 0));
    }

    @Test
    @DisplayName("CP-CU20-20: insertar guarda un sistema activo y sin probar")
    void insertar() {
        SistemaExterno nuevo = dao.insertar("PACS nuevo", TipoSistemaExterno.RIS_PACS, "dicom://pacs.example:104");
        assertEquals(4, nuevo.id());
        assertEquals(nuevo, dao.buscar(4).orElseThrow());
        assertTrue(nuevo.activo());
        assertEquals(EstadoConexion.SIN_PROBAR, nuevo.estadoConexion());
    }

    @Test
    @DisplayName("CP-CU20-21: un nombre repetido que llega a la base de datos se traduce a SISTEMA_EXTERNO_DUPLICADO")
    void insertarDuplicado() {
        IntegracionException e = assertThrows(IntegracionException.class,
                () -> dao.insertar("Admisión", TipoSistemaExterno.HCE, "https://x.example"));
        assertEquals(CodigoError.SISTEMA_EXTERNO_DUPLICADO, e.codigo());
        IntegracionException e2 = assertThrows(IntegracionException.class,
                () -> dao.actualizar(1, "Admisión", TipoSistemaExterno.HCE, "https://x.example", false));
        assertEquals(CodigoError.SISTEMA_EXTERNO_DUPLICADO, e2.codigo());
    }

    @Test
    @DisplayName("CP-CU20-22: actualizar cambia los datos y, si se pide, deja el sistema sin probar")
    void actualizar() {
        assertTrue(dao.actualizar(2, "Admisión central", TipoSistemaExterno.ADMISION, "mllp://admision.example:2575",
                false));
        SistemaExterno mismo = dao.buscar(2).orElseThrow();
        assertEquals("Admisión central", mismo.nombre());
        assertEquals(EstadoConexion.CORRECTA, mismo.estadoConexion());

        assertTrue(dao.actualizar(2, "Admisión central", TipoSistemaExterno.ADMISION, "https://admision.example",
                true));
        SistemaExterno reiniciado = dao.buscar(2).orElseThrow();
        assertEquals(EstadoConexion.SIN_PROBAR, reiniciado.estadoConexion());
        assertNull(reiniciado.ultimaPrueba());
        assertFalse(dao.actualizar(99, "X", TipoSistemaExterno.HCE, "https://x.example", true));
    }

    @Test
    @DisplayName("CP-CU20-23: activar, desactivar y guardar la prueba de conexión")
    void activoYPrueba() {
        assertTrue(dao.actualizarActivo(3, true));
        assertTrue(dao.buscar(3).orElseThrow().activo());
        assertFalse(dao.actualizarActivo(99, true));
        LocalDateTime cuando = LocalDateTime.of(2026, 12, 14, 22, 15);
        assertTrue(dao.guardarPrueba(1, EstadoConexion.FALLIDA, cuando));
        SistemaExterno s = dao.buscar(1).orElseThrow();
        assertEquals(EstadoConexion.FALLIDA, s.estadoConexion());
        assertEquals(cuando, s.ultimaPrueba());
        assertFalse(dao.guardarPrueba(99, EstadoConexion.CORRECTA, cuando));
    }

    @Test
    @DisplayName("CP-CU20-24: si la base de datos no está disponible, cada operación lanza ErrorPersistencia")
    void baseDeDatosCaida() {
        FabricaConexiones caida = () -> {
            throw new SQLException("caída", "08001");
        };
        IntegracionDAO roto = new IntegracionDAO(caida);
        LocalDateTime t = LocalDateTime.of(2026, 12, 14, 22, 0);
        assertThrows(ErrorPersistencia.class, roto::listar);
        assertThrows(ErrorPersistencia.class, () -> roto.buscar(1));
        assertThrows(ErrorPersistencia.class, () -> roto.existeNombre("x", 0));
        assertThrows(ErrorPersistencia.class, () -> roto.insertar("x", TipoSistemaExterno.HCE, "https://x.example"));
        assertThrows(ErrorPersistencia.class,
                () -> roto.actualizar(1, "x", TipoSistemaExterno.HCE, "https://x.example", false));
        assertThrows(ErrorPersistencia.class, () -> roto.actualizarActivo(1, true));
        assertThrows(ErrorPersistencia.class, () -> roto.guardarPrueba(1, EstadoConexion.CORRECTA, t));
    }

    @Test
    @DisplayName("CP-CU20-25: un error de SQL sin SQLState no se confunde con un nombre repetido")
    void errorSinEstado() {
        IntegracionDAO roto = new IntegracionDAO(() -> {
            throw new SQLException("sin estado");
        });
        assertThrows(ErrorPersistencia.class, () -> roto.insertar("x", TipoSistemaExterno.HCE, "https://x.example"));
    }
}
