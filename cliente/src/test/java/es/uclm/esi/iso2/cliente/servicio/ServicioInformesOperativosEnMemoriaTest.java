package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.DatosEspera;
import es.uclm.esi.iso2.comun.dominio.GrupoMotivo;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.*;

/** Pruebas del modo sin servidor de CU16. Los datos de ejemplo son del 10 y del 14/12/2026. */
class ServicioInformesOperativosEnMemoriaTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final DatosEspera NINGUNA = new DatosEspera(0, 0, 0);

    private ServicioInformesOperativosEnMemoria servicio;

    @BeforeEach
    void setUp() {
        servicio = ServicioInformesOperativosEnMemoria.conDatosDeEjemplo();
    }

    @Test
    @DisplayName("CP-CU16-79: la ocupación suma los días y da una línea por recurso, ordenadas por nombre")
    void ocupacion() {
        // Ejecutar
        List<LineaOcupacion> lineas = servicio.ocupacion(DESDE, HASTA, null);

        // Comprobar
        assertEquals(List.of(new LineaOcupacion(2, "Ecógrafo 1", 0, 0, 0, 3),
                new LineaOcupacion(3, "Mamógrafo 1", 1, 0, 0, 0),
                new LineaOcupacion(5, "Resonancia 1", 0, 0, 0, 0),
                new LineaOcupacion(1, "Sala de rayos X 1", 2, 600, 165, 1),
                new LineaOcupacion(4, "TAC 1", 2, 600, 420, 0)), lineas);
    }

    @Test
    @DisplayName("CP-CU16-80: el periodo incluye sus dos extremos")
    void extremosDelPeriodo() {
        // Preparar
        LocalDate dia10 = LocalDate.of(2026, 12, 10);
        LocalDate dia14 = LocalDate.of(2026, 12, 14);

        // Comprobar
        assertEquals(2, servicio.ocupacion(dia10, dia14, 4).get(0).agendas());
        assertEquals(1, servicio.ocupacion(dia10.plusDays(1), dia14, 4).get(0).agendas());
        assertEquals(1, servicio.ocupacion(dia10, dia14.minusDays(1), 4).get(0).agendas());
    }

    @Test
    @DisplayName("CP-CU16-81: las esperas se agrupan por tipo de prueba y prioridad, con o sin filtro")
    void esperas() {
        // Preparar
        LineaEsperas ecografia = new LineaEsperas(2, "Ecografía abdominal", Prioridad.PREFERENTE,
                new DatosEspera(4, 14, 6), new DatosEspera(1, 2, 2));
        LineaEsperas tacUrgente = new LineaEsperas(4, "TAC craneal", Prioridad.URGENTE,
                new DatosEspera(2, 2, 1), NINGUNA);
        LineaEsperas tacOrdinario = new LineaEsperas(4, "TAC craneal", Prioridad.ORDINARIO,
                NINGUNA, new DatosEspera(3, 19, 9));

        // Ejecutar
        List<LineaEsperas> todas = servicio.esperas(DESDE, HASTA, null);
        List<LineaEsperas> soloTac = servicio.esperas(DESDE, HASTA, 4);

        // Comprobar
        assertEquals(List.of(ecografia, tacUrgente, tacOrdinario), todas);
        assertEquals(List.of(tacUrgente, tacOrdinario), soloTac);
    }

    @Test
    @DisplayName("CP-CU16-82: las cancelaciones suman los motivos de cada tipo, con o sin filtro")
    void cancelaciones() {
        // Preparar
        LineaCancelaciones ecografia = new LineaCancelaciones(2, "Ecografía abdominal", 20,
                Map.of(GrupoMotivo.PACIENTE, 2, GrupoMotivo.OTROS, 1));
        LineaCancelaciones radiografia = new LineaCancelaciones(1, "Radiografía de tórax", 40,
                Map.of(GrupoMotivo.PACIENTE, 1, GrupoMotivo.MEDICO, 1, GrupoMotivo.BAJA_PACIENTE, 1,
                        GrupoMotivo.OTROS, 1));

        // Ejecutar
        List<LineaCancelaciones> todas = servicio.cancelaciones(DESDE, HASTA, null);
        List<LineaCancelaciones> soloRadiografia = servicio.cancelaciones(DESDE, HASTA, 1);

        // Comprobar
        assertEquals(List.of(ecografia, radiografia), todas);
        assertEquals(List.of(radiografia), soloRadiografia);
    }

    @Test
    @DisplayName("CP-CU16-83: periodo invertido o filtro inexistente → CAMPO_NO_VALIDO, como en el servidor")
    void criteriosNoValidos() {
        // Ejecutar
        ExcepcionServicioInformesOperativos periodo = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.ocupacion(HASTA, DESDE, null));
        ExcepcionServicioInformesOperativos recurso = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.ocupacion(DESDE, HASTA, 99));
        ExcepcionServicioInformesOperativos tipo = assertThrows(ExcepcionServicioInformesOperativos.class,
                () -> servicio.esperas(DESDE, HASTA, 99));

        // Comprobar
        assertEquals(CodigoError.CAMPO_NO_VALIDO, periodo.codigo());
        assertEquals("hasta", periodo.detalle());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, recurso.codigo());
        assertEquals("idRecurso", recurso.detalle());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, tipo.codigo());
        assertEquals("idTipoPrueba", tipo.detalle());
    }
}
