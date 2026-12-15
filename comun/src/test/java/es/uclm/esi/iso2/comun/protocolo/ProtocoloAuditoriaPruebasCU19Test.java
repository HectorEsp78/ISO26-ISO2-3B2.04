package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.Rol;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas cruzadas de CU19 (DEC-052 y DEC-096): mensajes del protocolo (DEC-172). */
class ProtocoloAuditoriaPruebasCU19Test {

    private static FiltroAuditoria leer(String operacionOModulo) {
        return ProtocoloAuditoria.consultaDesdeArgumentos(
                List.of("2026-12-01", "2026-12-15", "", operacionOModulo, "", "", "1", "50")).filtro();
    }

    @Test
    @DisplayName("CP-CU19-66: un detalle con «;», «\\» y salto de línea llega igual al otro lado")
    void detalleConCaracteresEspeciales() {
        // Preparar
        EventoAuditoria evento = new EventoAuditoria(7, LocalDateTime.of(2026, 12, 15, 10, 30, 5), "medico1",
                Rol.MEDICO, "CREAR_SOLICITUD", "Creación de solicitud", "CU06", "SOLICITUD", "1", "12345678Z",
                ResultadoEvento.FALLO, "CAMPO_NO_VALIDO", "a;b\\c\nd", true);
        // Ejecutar
        List<String> campos = Protocolo.descomponer(ProtocoloAuditoria.respuestaEvento(evento));
        EventoAuditoria leido = ProtocoloAuditoria.eventoDesdeCampos(campos, 1);
        // Comprobar
        assertEquals(evento, leido);
    }

    @Test
    @DisplayName("CP-CU19-67: «CU06» filtra por módulo y «CREAR_SOLICITUD», por operación")
    void moduloYOperacion() {
        // Ejecutar
        FiltroAuditoria porModulo = leer("CU06");
        FiltroAuditoria porOperacion = leer("CREAR_SOLICITUD");
        // Comprobar
        assertAll(
                () -> assertEquals("CU06", porModulo.modulo()),
                () -> assertEquals("", porModulo.operacion()),
                () -> assertEquals("", porOperacion.modulo()),
                () -> assertEquals("CREAR_SOLICITUD", porOperacion.operacion()));
    }

    @Test
    @DisplayName("CP-CU19-68: una consulta con 7 o con 9 argumentos se rechaza")
    void numeroDeArgumentos() {
        // Preparar
        List<String> siete = List.of("2026-12-01", "2026-12-15", "", "", "", "", "1");
        List<String> nueve = List.of("2026-12-01", "2026-12-15", "", "", "", "", "1", "50", "sobra");
        // Ejecutar y comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloAuditoria.consultaDesdeArgumentos(siete)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloAuditoria.consultaDesdeArgumentos(nueve)));
    }
}
