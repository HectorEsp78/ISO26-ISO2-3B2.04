package es.uclm.esi.iso2.servidor.informes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Pruebas de {@link InformeDAO} con H2 (DEC-072). */
class InformeDAOTest {

    private static final LocalDateTime T1 = LocalDateTime.of(2026, 11, 20, 9, 0);
    private static final LocalDateTime T2 = LocalDateTime.of(2026, 11, 25, 18, 30);

    private InformeDAO dao;

    @BeforeEach
    void preparar() {
        dao = new InformeDAO(BaseDatosInformes.nueva());
    }

    @Test
    void insertaYBuscaUnInforme() {
        Informe guardado = dao.insertar(1, "12345678Z", "MEDICO1", "Hallazgos", "Conclusión", T1);

        assertEquals(EstadoInforme.BORRADOR, guardado.estado());
        assertNull(guardado.fechaFinalizacion());
        assertEquals(guardado, dao.buscarPorId(guardado.id()).orElseThrow());
        assertEquals(guardado, dao.buscarPorPrueba(1).orElseThrow());
        assertTrue(dao.buscarPorId(999).isEmpty());
        assertTrue(dao.buscarPorPrueba(999).isEmpty());
    }

    @Test
    void unaPruebaSoloTieneUnInforme() {
        Informe primero = dao.insertar(1, "12345678Z", "MEDICO1", "a", "b", T1);

        InformeException e = assertThrows(InformeException.class,
                () -> dao.insertar(1, "12345678Z", "MEDICO2", "c", "d", T2));

        assertEquals(CodigoError.INFORME_YA_EXISTE, e.codigo());
        assertEquals(String.valueOf(primero.id()), e.detalle());
    }

    @Test
    void editarYFinalizarSoloFuncionanEnBorrador() {
        Informe informe = dao.insertar(1, "12345678Z", "MEDICO1", "a", "b", T1);

        assertTrue(dao.actualizarTextosSiBorrador(informe.id(), "nuevo", "nueva"));
        assertEquals("nuevo", dao.buscarPorId(informe.id()).orElseThrow().hallazgos());

        assertTrue(dao.finalizarSiBorrador(informe.id(), T2));
        Informe finalizado = dao.buscarPorId(informe.id()).orElseThrow();
        assertEquals(EstadoInforme.FINALIZADO, finalizado.estado());
        assertEquals(T2, finalizado.fechaFinalizacion());

        // Ya finalizado: ninguna de las dos actualizaciones cambia nada
        assertFalse(dao.actualizarTextosSiBorrador(informe.id(), "otro", "otra"));
        assertFalse(dao.finalizarSiBorrador(informe.id(), T1));
        assertEquals("nuevo", dao.buscarPorId(informe.id()).orElseThrow().hallazgos());
        assertEquals(T2, dao.buscarPorId(informe.id()).orElseThrow().fechaFinalizacion());
    }

    @Test
    void buscaConFiltrosYOrdenaDelMasRecienteAlMasAntiguo() {
        Informe a = dao.insertar(1, "12345678Z", "MEDICO1", "a", "b", T1);
        Informe b = dao.insertar(2, "X1234567L", "MEDICO1", "c", "d", T2);
        dao.insertar(3, "12345678Z", "MEDICO2", "e", "f", T2);
        dao.finalizarSiBorrador(a.id(), T2);

        assertEquals(List.of(b.id(), a.id()), ids(dao.buscar("MEDICO1", null, null, null, null, null)));
        assertEquals(List.of(a.id()), ids(dao.buscar("MEDICO1", "12345678Z", null, null, null, null)));
        assertEquals(List.of(b.id()), ids(dao.buscar("MEDICO1", null, 2L, null, null, null)));
        assertEquals(List.of(a.id()), ids(dao.buscar("MEDICO1", null, null, null, null, EstadoInforme.FINALIZADO)));
        // Los límites incluyen el día completo
        assertEquals(List.of(b.id()),
                ids(dao.buscar("MEDICO1", null, null, LocalDate.of(2026, 11, 25), LocalDate.of(2026, 11, 25), null)));
        assertEquals(List.of(a.id()),
                ids(dao.buscar("MEDICO1", null, null, null, LocalDate.of(2026, 11, 20), null)));
        assertTrue(dao.buscar("NADIE", null, null, null, null, null).isEmpty());
    }

    @Test
    void guardaListaYBorraImagenes() {
        ImagenDiagnostica una = dao.insertarImagen(1, "torax.png", FormatoImagen.PNG, 1234, T1);
        ImagenDiagnostica otra = dao.insertarImagen(1, "torax2.jpg", FormatoImagen.JPG, 99, T2);
        dao.insertarImagen(2, "otra.png", FormatoImagen.PNG, 5, T2);

        assertEquals(una, dao.buscarImagen(una.id()).orElseThrow());
        assertEquals(List.of(una, otra), dao.listarImagenes(1));

        dao.borrarImagen(una.id());
        assertTrue(dao.buscarImagen(una.id()).isEmpty());
        assertEquals(List.of(otra), dao.listarImagenes(1));
        assertTrue(dao.listarImagenes(77).isEmpty());
    }

    @Test
    void unFalloDeBaseDeDatosEsErrorDePersistencia() {
        InformeDAO roto = new InformeDAO(romper());
        assertThrows(ErrorPersistencia.class, () -> roto.insertar(1, "12345678Z", "M", "a", "b", T1));
        assertThrows(ErrorPersistencia.class, () -> roto.buscarPorId(1));
        assertThrows(ErrorPersistencia.class, () -> roto.actualizarTextosSiBorrador(1, "a", "b"));
        assertThrows(ErrorPersistencia.class, () -> roto.finalizarSiBorrador(1, T1));
        assertThrows(ErrorPersistencia.class, () -> roto.buscar("M", null, null, null, null, null));
        assertThrows(ErrorPersistencia.class, () -> roto.insertarImagen(1, "a.png", FormatoImagen.PNG, 1, T1));
        assertThrows(ErrorPersistencia.class, () -> roto.borrarImagen(1));
        assertThrows(ErrorPersistencia.class, () -> roto.buscarImagen(1));
        assertThrows(ErrorPersistencia.class, () -> roto.listarImagenes(1));
    }

    private static FabricaConexiones romper() {
        return () -> {
            throw new SQLException("sin conexión");
        };
    }

    private static List<Long> ids(List<Informe> informes) {
        return informes.stream().map(Informe::id).toList();
    }

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use en persistencia (InformeDAO)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-15: Búsqueda por día completo inclusivo desde==hasta y estado FINALIZADO (AVL-V12, CEV-22)")
        void cpCu0915BusquedaDiaCompletoInclusivo() {
            Informe inf = dao.insertar(1, "12345678Z", "MEDICO1", "h", "c", T2);
            dao.finalizarSiBorrador(inf.id(), T2);
            LocalDate dia = T2.toLocalDate();

            assertEquals(List.of(inf.id()), ids(dao.buscar("MEDICO1", null, null, dia, dia, EstadoInforme.FINALIZADO)));
            assertTrue(dao.buscar("MEDICO1", null, null, dia.plusDays(1), null, null).isEmpty());
        }

        @Test
        @DisplayName("CP-CU09-39: Restricción UNIQUE sobre id_prueba devuelve INFORME_YA_EXISTE con id existente (CEI-12, RN-03)")
        void cpCu0939UnicidadEnBaseDeDatos() {
            Informe primero = dao.insertar(10, "12345678Z", "MEDICO1", "h1", "c1", T1);
            InformeException ex = assertThrows(InformeException.class,
                    () -> dao.insertar(10, "12345678Z", "MEDICO2", "h2", "c2", T2));

            assertEquals(CodigoError.INFORME_YA_EXISTE, ex.codigo());
            assertEquals(String.valueOf(primero.id()), ex.detalle());
        }
    }
}
