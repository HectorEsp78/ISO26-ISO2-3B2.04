package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de los datos de ejemplo de CU21, todos de diciembre de 2026. */
class ServicioEstadisticasGlobalesEnMemoriaTest {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);
    private static final LocalDate DIA_9 = LocalDate.of(2026, 12, 9);

    private final ServicioEstadisticasGlobalesEnMemoria servicio =
            ServicioEstadisticasGlobalesEnMemoria.conDatosDeEjemplo();

    @Test
    @DisplayName("CP-CU21-41: todo diciembre → suma los datos de ejemplo de cada tipo de prueba")
    void todoDiciembre() {
        assertEquals(List.of(new LineaSolicitudesMedico(1, "Radiografía de tórax", 3, 3, 5, 1),
                new LineaSolicitudesMedico(4, "TAC craneal", 0, 1, 2, 2)), servicio.solicitudes(DESDE, HASTA, null));
        assertEquals(2, servicio.esperas(DESDE, HASTA, null).size());
        assertEquals(2, servicio.recursos(DESDE, HASTA, null).size());
    }

    @Test
    @DisplayName("CP-CU21-42: solo el 9/12 y filtro por tipo → solo esa muestra")
    void unDiaYUnTipo() {
        assertEquals(List.of(new LineaSolicitudesMedico(1, "Radiografía de tórax", 2, 1, 0, 0)),
                servicio.solicitudes(DIA_9, DIA_9, 1));
        assertEquals(List.of(new LineaUsoMedico("medico1", 2, 1, 0, 0)), servicio.medicos(DIA_9, DIA_9, 1));
        assertTrue(servicio.solicitudes(DESDE, HASTA, 2).isEmpty());
        assertTrue(servicio.medicos(DIA_9, DIA_9, 4).isEmpty());
    }

    @Test
    @DisplayName("CP-CU21-43: uso por médico → una línea por médico de ejemplo, ordenada por identificador")
    void usoPorMedico() {
        assertEquals(List.of(new LineaUsoMedico("medico1", 3, 3, 4, 1), new LineaUsoMedico("medico2", 0, 1, 3, 2)),
                servicio.medicos(DESDE, HASTA, null));
    }

    @Test
    @DisplayName("CP-CU21-44: tipo inexistente, periodo invertido o sin «desde» → error de campo")
    void errores() {
        ExcepcionServicioEstadisticas tipo = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> servicio.medicos(DESDE, HASTA, 99));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, tipo.codigo());
        assertEquals("idTipoPrueba", tipo.detalle());

        ExcepcionServicioEstadisticas invertido = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> servicio.recursos(HASTA, DESDE, null));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, invertido.codigo());
        assertEquals("hasta", invertido.detalle());

        ExcepcionServicioEstadisticas sinDesde = assertThrows(ExcepcionServicioEstadisticas.class,
                () -> servicio.esperas(null, HASTA, null));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, sinDesde.codigo());
        assertEquals("desde", sinDesde.detalle());
        assertEquals(3, servicio.listarTiposPrueba().size());
    }
}
