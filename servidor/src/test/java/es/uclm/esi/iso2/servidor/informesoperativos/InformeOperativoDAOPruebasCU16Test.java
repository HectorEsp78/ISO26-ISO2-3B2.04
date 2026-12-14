package es.uclm.esi.iso2.servidor.informesoperativos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class InformeOperativoDAOPruebasCU16Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    private BaseDatosInformesOperativos bd;
    private InformeOperativoDAO dao;

    @BeforeEach
    void preparar() throws Exception {
        bd = new BaseDatosInformesOperativos();
        dao = new InformeOperativoDAO(bd.conexiones());
    }

    @Test
    @DisplayName("CP-CU16-114: un periodo de un solo día solo incluye ese día")
    void periodoDeUnDia() throws Exception {
        bd.cita(1, 1, "2026-12-13 09:00:00", "PROGRAMADA", null);
        bd.cita(1, 1, "2026-12-14 09:00:00", "PROGRAMADA", null);
        LocalDate dia = LocalDate.of(2026, 12, 13);
        assertEquals(1, dao.citasNoCanceladas(dia, dia, null).size());
    }

    @Test
    @DisplayName("CP-CU16-115: filtro 0 en las cuatro consultas -> listas vacías")
    void filtroCero() throws Exception {
        bd.agenda(1, 1, "2026-12-13", "ABIERTA");
        bd.franja(1, "08:00:00", "10:00:00", "DISPONIBLE");
        bd.cita(1, 1, "2026-12-13 09:00:00", "PROGRAMADA", null);
        bd.espera(1, 1, "PENDIENTE_DE_CITAR", "2026-12-13 10:00:00", "EN_ESPERA", null);

        assertTrue(dao.franjas(DESDE, HASTA, 0).isEmpty());
        assertTrue(dao.citasNoCanceladas(DESDE, HASTA, 0).isEmpty());
        assertTrue(dao.entradasEspera(DESDE, HASTA, 0).isEmpty());
        assertTrue(dao.motivosCitas(DESDE, HASTA, 0).isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-116: EN_ESPERA con solicitud CANCELADA o REALIZADA -> no se devuelve")
    void enEsperaConSolicitudNoPendiente() throws Exception {
        bd.espera(1, 1, "CANCELADA", "2026-12-10 10:00:00", "EN_ESPERA", null);
        bd.espera(2, 1, "REALIZADA", "2026-12-11 10:00:00", "EN_ESPERA", null);
        assertTrue(dao.entradasEspera(DESDE, HASTA, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-117: ASIGNADA con resolución anterior a la entrada -> el DAO devuelve la fila")
    void asignadaConResolucionAnterior() throws Exception {
        bd.espera(1, 1, "CITADA", "2026-12-10 10:00:00", "ASIGNADA", "2026-12-09 10:00:00");
        assertEquals(1, dao.entradasEspera(DESDE, HASTA, null).size());
    }

    @Test
    @DisplayName("CP-CU16-118 (corrección del caso): motivo null o vacío en cita no cancelada -> no falla")
    void motivosNulosYVacios() throws Exception {
        bd.cita(1, 1, "2026-12-13 09:00:00", "PROGRAMADA", null);
        bd.cita(1, 1, "2026-12-13 10:00:00", "PROGRAMADA", "");
        assertEquals(2, dao.motivosCitas(DESDE, HASTA, null).size());
    }

    @Test
    @DisplayName("CP-CU16-119: dos franjas de la misma agenda -> 2 filas y 1 agenda distinta")
    void dosFranjasMismaAgenda() throws Exception {
        bd.agenda(1, 1, "2026-12-13", "ABIERTA");
        bd.franja(1, "08:00:00", "09:00:00", "DISPONIBLE");
        bd.franja(1, "09:00:00", "10:00:00", "BLOQUEADA");
        List<DatoFranja> franjas = dao.franjas(DESDE, HASTA, null);
        assertEquals(2, franjas.size());
        assertEquals(1, franjas.stream().map(DatoFranja::idAgenda).collect(Collectors.toSet()).size());
    }

    @Test
    @DisplayName("CP-CU16-120: periodo sin datos -> las cuatro consultas vacías")
    void periodoSinDatos() {
        assertTrue(dao.franjas(DESDE, HASTA, null).isEmpty());
        assertTrue(dao.citasNoCanceladas(DESDE, HASTA, null).isEmpty());
        assertTrue(dao.entradasEspera(DESDE, HASTA, null).isEmpty());
        assertTrue(dao.motivosCitas(DESDE, HASTA, null).isEmpty());
    }

    static Stream<Arguments> consultas() {
        return Stream.of(
                Arguments.of((Executable) () -> new InformeOperativoDAO(caida()).franjas(DESDE, HASTA, null)),
                Arguments.of((Executable) () -> new InformeOperativoDAO(caida())
                        .citasNoCanceladas(DESDE, HASTA, null)),
                Arguments.of((Executable) () -> new InformeOperativoDAO(caida())
                        .entradasEspera(DESDE, HASTA, null)),
                Arguments.of((Executable) () -> new InformeOperativoDAO(caida()).motivosCitas(DESDE, HASTA, null)));
    }

    @ParameterizedTest(name = "CP-CU16-121: consulta {index} -> ErrorPersistencia")
    @MethodSource("consultas")
    void falloDeBaseDeDatos(Executable consulta) {
        assertThrows(ErrorPersistencia.class, consulta);
    }

    private static es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones caida() {
        return () -> {
            throw new SQLException("BD caída");
        };
    }
}
