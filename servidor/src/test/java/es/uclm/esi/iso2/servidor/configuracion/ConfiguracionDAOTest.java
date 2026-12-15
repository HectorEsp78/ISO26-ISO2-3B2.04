package es.uclm.esi.iso2.servidor.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Acceso a datos de CU17 con H2 en modo MySQL: SQL, restricciones de la base de datos y transacciones. */
class ConfiguracionDAOTest {

    private FabricaConexiones conexiones;
    private ConfiguracionDAO dao;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosConfiguracion.nueva();
        dao = new ConfiguracionDAO(conexiones);
    }

    private static TramoHorario t(int h1, int m1, int h2, int m2) {
        return new TramoHorario(LocalTime.of(h1, m1), LocalTime.of(h2, m2));
    }

    @Test
    @DisplayName("Tipos: se leen todos, ordenados por nombre, y se busca uno por identificador")
    void leerTipos() {
        assertEquals(List.of(2, 4, 1, 3), dao.listarTipos().stream().map(TipoPrueba::id).toList());
        assertEquals("TAC craneal", dao.buscarTipo(3).orElseThrow().nombre());
        assertTrue(dao.buscarTipo(99).isEmpty());
    }

    @Test
    @DisplayName("Tipos: el nombre se compara sin distinguir mayúsculas y sin contar el propio tipo")
    void existeNombre() {
        assertTrue(dao.existeNombre("tac CRANEAL", 0));
        assertTrue(dao.existeNombre("TAC craneal", 1));
        assertFalse(dao.existeNombre("TAC craneal", 3));
        assertFalse(dao.existeNombre("Mamografía", 0));
    }

    @Test
    @DisplayName("Tipos: insertar guarda un tipo activo con la preparación vacía como nula")
    void insertar() {
        TipoPrueba nuevo = dao.insertarTipo("Mamografía", 20, "", true, false);
        assertEquals(nuevo, dao.buscarTipo(nuevo.id()).orElseThrow());
        assertTrue(nuevo.activo());
        assertEquals("", nuevo.preparacion());
    }

    @Test
    @DisplayName("Tipos: la restricción UNIQUE da TIPO_PRUEBA_DUPLICADO al insertar y al modificar")
    void duplicadoPorLaBaseDeDatos() {
        ConfiguracionException alta = assertThrows(ConfiguracionException.class,
                () -> dao.insertarTipo("TAC craneal", 20, "", false, false));
        assertEquals(CodigoError.TIPO_PRUEBA_DUPLICADO, alta.codigo());
        ConfiguracionException cambio = assertThrows(ConfiguracionException.class,
                () -> dao.actualizarTipo(2, "TAC craneal", 20, "", false, false));
        assertEquals(CodigoError.TIPO_PRUEBA_DUPLICADO, cambio.codigo());
        assertEquals("Ecografía abdominal", dao.buscarTipo(2).orElseThrow().nombre());
    }

    @Test
    @DisplayName("Tipos: modificar y cambiar el estado de un tipo que no existe devuelven false")
    void actualizarInexistente() {
        assertFalse(dao.actualizarTipo(99, "Rx", 15, "", false, false));
        assertFalse(dao.actualizarEstado(99, true));
        assertTrue(dao.actualizarEstado(4, true));
        assertTrue(dao.buscarTipo(4).orElseThrow().activo());
    }

    @Test
    @DisplayName("Horario: se lee ordenado por día y apertura, con las horas tal como se guardaron")
    void horario() {
        dao.reemplazarDia(1, List.of(t(16, 5, 20, 0), t(8, 0, 14, 30)));
        List<TramoSemanal> lunes = dao.listarHorario().stream().filter(x -> x.dia() == 1).toList();
        assertEquals(List.of(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(14, 30)),
                new TramoSemanal(1, LocalTime.of(16, 5), LocalTime.of(20, 0))), lunes);
        assertEquals(1, dao.listarHorario().get(0).dia());
        assertEquals(6, dao.listarHorario().size());
    }

    @Test
    @DisplayName("Horario: si un tramo falla la transacción se deshace y el día queda como estaba")
    void reemplazarEsAtomico() {
        List<TramoSemanal> antes = dao.listarHorario();
        assertThrows(ErrorPersistencia.class, () -> dao.reemplazarDia(1, List.of(t(8, 0, 9, 0), t(10, 0, 9, 0))));
        assertEquals(antes, dao.listarHorario());
    }

    @Test
    @DisplayName("Horario: la base de datos rechaza un día fuera de 1 a 7 y dos tramos con la misma apertura")
    void restriccionesDelHorario() {
        assertThrows(ErrorPersistencia.class, () -> dao.reemplazarDia(8, List.of(t(8, 0, 9, 0))));
        assertThrows(ErrorPersistencia.class, () -> dao.reemplazarDia(6, List.of(t(8, 0, 9, 0), t(8, 0, 10, 0))));
        assertTrue(dao.listarHorario().stream().noneMatch(x -> x.dia() == 6 || x.dia() == 8));
    }

    @Test
    @DisplayName("Integración: CU06 ve los cambios de CU17 en el catálogo sin modificarse")
    void elCatalogoDeCU06VeLosCambios() {
        CatalogoPruebasDAO catalogo = new CatalogoPruebasDAO(conexiones);
        assertEquals(3, catalogo.listarActivos().size());
        dao.actualizarEstado(3, false);
        dao.actualizarEstado(4, true);
        assertEquals(List.of("Ecografía abdominal", "Gammagrafía", "Radiografía de tórax"),
                catalogo.listarActivos().stream().map(TipoPrueba::nombre).toList());
        dao.actualizarTipo(1, "Rx de tórax", 20, "Quitar objetos", true, true);
        TipoPrueba cambiado = catalogo.buscar(1).orElseThrow();
        assertEquals("Rx de tórax", cambiado.nombre());
        assertEquals(20, cambiado.duracionMinutos());
        assertTrue(cambiado.requiereContraste());
    }
}
