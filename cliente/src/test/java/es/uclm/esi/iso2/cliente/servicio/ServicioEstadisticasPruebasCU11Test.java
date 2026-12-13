package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link ServicioEstadisticasSocket}, contra un
 * servidor simulado (DEC-131), y sobre {@link ServicioEstadisticasEnMemoria}: lo que el cliente
 * envía y cómo interpreta las respuestas vacías y los errores de campo. Complementan a
 * {@code ServicioEstadisticasSocketTest} y {@code ServicioEstadisticasEnMemoriaTest} (CP-CU11-50 a 62).
 */
class ServicioEstadisticasPruebasCU11Test {

    private static final LocalDate DESDE = LocalDate.of(2026, 12, 1);
    private static final LocalDate HASTA = LocalDate.of(2026, 12, 31);

    @Test
    @DisplayName("CP-CU11-138: un médico con «;» y «\\» se envía escapado en la petición")
    void cp138MedicoConCaracteresDeEscape() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;0")) {
            servidor.servicio().solicitudes("me;d\\ico", DESDE, HASTA, 4);

            assertEquals("ESTADISTICAS_SOLICITUDES;me\\;d\\\\ico;2026-12-01;2026-12-31;4", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU11-139: la respuesta «OK;0» de las tres estadísticas se lee como lista vacía")
    void cp139RespuestasSinLineas() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;0")) {
            assertTrue(servidor.servicio().solicitudes("medico1", DESDE, HASTA, null).isEmpty());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;0")) {
            assertTrue(servidor.servicio().esperas("medico1", DESDE, HASTA, null).isEmpty());
        }
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("OK;0")) {
            assertTrue(servidor.servicio().recursos("medico1", DESDE, HASTA, null).isEmpty());
        }
    }

    @Test
    @DisplayName("CP-CU11-140: «desde» ausente se envía vacía y el error de campo del servidor llega con su código y su campo")
    void cp140ErrorDeCampoDelServidor() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("ERROR;CAMPO_OBLIGATORIO;desde")) {
            ExcepcionServicioEstadisticas e = assertThrows(ExcepcionServicioEstadisticas.class,
                    () -> servidor.servicio().solicitudes("medico1", null, HASTA, null));

            assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
            assertEquals("desde", e.detalle());
            assertEquals("ESTADISTICAS_SOLICITUDES;medico1;;2026-12-31;", servidor.peticion());
        }
    }

    @Test
    @DisplayName("CP-CU11-141: en memoria, los extremos del periodo se incluyen y un médico con espacios alrededor ve sus datos")
    void cp141ExtremosDelPeriodoEnMemoria() {
        ServicioEstadisticasEnMemoria servicio = ServicioEstadisticasEnMemoria.conDatosDeEjemplo("medico1");
        LocalDate dia1 = LocalDate.of(2026, 12, 2);
        LocalDate dia2 = LocalDate.of(2026, 12, 9);

        List<LineaSolicitudesMedico> soloElDia1 = servicio.solicitudes("medico1", dia1, dia1, null);
        List<LineaSolicitudesMedico> entreMedias = servicio.solicitudes("medico1", dia1.plusDays(1), dia2.minusDays(1), null);
        List<LineaSolicitudesMedico> soloElDia2 = servicio.solicitudes("medico1", dia2, dia2, null);

        assertEquals(List.of(1, 4), soloElDia1.stream().map(LineaSolicitudesMedico::idTipoPrueba).toList());
        assertTrue(entreMedias.isEmpty(), "entre el 03/12 y el 08/12 no hay muestras");
        assertEquals(List.of(1), soloElDia2.stream().map(LineaSolicitudesMedico::idTipoPrueba).toList());
        assertEquals(soloElDia1, servicio.solicitudes("  medico1  ", dia1, dia1, null));
        assertTrue(servicio.solicitudes("medico2", dia1, dia2, null).isEmpty());
    }
}
