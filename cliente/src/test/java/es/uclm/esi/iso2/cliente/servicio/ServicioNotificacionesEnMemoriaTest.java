package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del servicio simulado de notificaciones (CP-CU02-nn). */
class ServicioNotificacionesEnMemoriaTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);

    private static ServicioNotificacionesEnMemoria servicio() {
        return new ServicioNotificacionesEnMemoria(
                ServicioNotificacionesEnMemoria.conDatosDeEjemplo().listar("12345678Z").stream()
                        .collect(java.util.stream.Collectors.groupingBy(Notificacion::dniPaciente)),
                RELOJ);
    }

    @Test
    @DisplayName("CP-CU02-92: listar → solo las del paciente (DNI normalizado), de más reciente a más antigua")
    void listar() {
        ServicioNotificacionesEnMemoria s = ServicioNotificacionesEnMemoria.conDatosDeEjemplo();

        List<Notificacion> lista = s.listar(" 12345678z ");

        assertEquals(List.of(2L, 3L, 1L), lista.stream().map(Notificacion::id).toList());
        assertTrue(s.listar(ServicioNotificacionesEnMemoria.PACIENTE_SIN_NOTIFICACIONES).isEmpty());
        assertTrue(s.listar("11111111H").isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-93: abrir una sin leer → LEIDA con la fecha del reloj, y se conserva al listar")
    void abrir() {
        ServicioNotificacionesEnMemoria s = servicio();

        Notificacion abierta = s.abrir("12345678Z", 1);

        assertEquals(EstadoNotificacion.LEIDA, abierta.estado());
        assertEquals(LocalDateTime.of(2026, 12, 10, 10, 0), abierta.fechaLectura());
        assertEquals(EstadoNotificacion.LEIDA, s.listar("12345678Z").stream()
                .filter(n -> n.id() == 1).findFirst().orElseThrow().estado());
        assertEquals(abierta, s.abrir("12345678Z", 1));
    }

    @Test
    @DisplayName("CP-CU02-94: abrir una ajena o inexistente → NOTIFICACION_NO_ENCONTRADA (RN-07)")
    void abrirAjena() {
        ServicioNotificacionesEnMemoria s = ServicioNotificacionesEnMemoria.conDatosDeEjemplo();

        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA,
                assertThrows(ExcepcionNotificaciones.class, () -> s.abrir("X1234567L", 1)).codigo());
        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA,
                assertThrows(ExcepcionNotificaciones.class, () -> s.abrir("12345678Z", 999)).codigo());
    }

    @Test
    @DisplayName("CP-CU02-95: sin DNI → CAMPO_OBLIGATORIO en dni")
    void sinDni() {
        ServicioNotificacionesEnMemoria s = ServicioNotificacionesEnMemoria.conDatosDeEjemplo();

        for (String dni : new String[] {null, "", "  "}) {
            ExcepcionNotificaciones e = assertThrows(ExcepcionNotificaciones.class, () -> s.listar(dni));
            assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
            assertEquals("dni", e.detalle());
            assertEquals(CodigoError.CAMPO_OBLIGATORIO,
                    assertThrows(ExcepcionNotificaciones.class, () -> s.abrir(dni, 1)).codigo());
        }
    }
}
