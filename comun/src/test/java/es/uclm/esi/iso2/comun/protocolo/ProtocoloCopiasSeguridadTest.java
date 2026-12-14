package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas del protocolo de CU24 (DEC-167). */
class ProtocoloCopiasSeguridadTest {

    private static final CopiaSeguridad COPIA = new CopiaSeguridad("copia_radiodiagnostico_20261214_235800.sql",
            LocalDateTime.of(2026, 12, 14, 23, 58, 0), 1288490);
    private static final CopiaSeguridad OTRA = new CopiaSeguridad("copia;rara.sql",
            LocalDateTime.of(2026, 12, 10, 9, 30, 15), 0);

    /** Campos de una respuesta correcta, sin el {@code OK}. */
    private static List<String> datos(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("CP-CU24-36: una copia y las listas de 0, 1 y 2 copias van y vuelven igual")
    void idaYVuelta() {
        // Ejecutar
        CopiaSeguridad copia = ProtocoloCopiasSeguridad.copiaDesdeCampos(
                datos(ProtocoloCopiasSeguridad.respuestaCopia(COPIA)));
        List<CopiaSeguridad> ninguna = ProtocoloCopiasSeguridad.listaDesdeCampos(
                datos(ProtocoloCopiasSeguridad.respuestaLista(List.of())));
        List<CopiaSeguridad> una = ProtocoloCopiasSeguridad.listaDesdeCampos(
                datos(ProtocoloCopiasSeguridad.respuestaLista(List.of(COPIA))));
        List<CopiaSeguridad> dos = ProtocoloCopiasSeguridad.listaDesdeCampos(
                datos(ProtocoloCopiasSeguridad.respuestaLista(List.of(COPIA, OTRA))));

        // Comprobar
        assertEquals(COPIA, copia);
        assertEquals(List.of(), ninguna);
        assertEquals(List.of(COPIA), una);
        assertEquals(List.of(COPIA, OTRA), dos);
        assertEquals("OK;copia_radiodiagnostico_20261214_235800.sql;2026-12-14T23:58:00;1288490",
                ProtocoloCopiasSeguridad.respuestaCopia(COPIA));
    }

    @Test
    @DisplayName("CP-CU24-37: número que no cuadra, tamaño negativo, fecha sin segundos o campos que faltan se rechazan")
    void respuestasMalFormadas() {
        // Comprobar
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.listaDesdeCampos(List.of())),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.listaDesdeCampos(List.of("dos"))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.listaDesdeCampos(List.of("-1"))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.listaDesdeCampos(List.of("2", "a.sql", "2026-12-14T23:58:00", "1"))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.copiaDesdeCampos(List.of("a.sql", "2026-12-14T23:58:00", "-5"))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.copiaDesdeCampos(List.of("a.sql", "2026-12-14T23:58", "5"))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.copiaDesdeCampos(List.of("a.sql", "2026-02-30T10:00:00", "5"))),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> ProtocoloCopiasSeguridad.copiaDesdeCampos(List.of("a.sql", "2026-12-14T23:58:00"))));
    }

    @Test
    @DisplayName("CP-CU24-38: las dos peticiones son el nombre de la operación, sin argumentos")
    void peticiones() {
        // Comprobar
        assertEquals("CREAR_COPIA_SEGURIDAD", ProtocoloCopiasSeguridad.peticionCrear());
        assertEquals("LISTAR_COPIAS_SEGURIDAD", ProtocoloCopiasSeguridad.peticionListar());
    }

    @Test
    @DisplayName("CP-CU24-50: el fallo lleva el motivo en el detalle y el cliente lo lee; un motivo desconocido o ausente es nulo")
    void motivoDelFallo() {
        // Ejecutar
        Respuesta respuesta = Respuesta.leer(ProtocoloCopiasSeguridad.respuestaFallo(MotivoFalloCopia.TIEMPO_AGOTADO));

        // Comprobar
        assertFalse(respuesta.correcta());
        assertEquals(CodigoError.COPIA_FALLIDA, respuesta.codigo());
        assertEquals(MotivoFalloCopia.TIEMPO_AGOTADO, ProtocoloCopiasSeguridad.motivoDesdeTexto(respuesta.detalle()));
        assertNull(ProtocoloCopiasSeguridad.motivoDesdeTexto("OTRO_MOTIVO"));
        assertNull(ProtocoloCopiasSeguridad.motivoDesdeTexto(null));
    }
}
