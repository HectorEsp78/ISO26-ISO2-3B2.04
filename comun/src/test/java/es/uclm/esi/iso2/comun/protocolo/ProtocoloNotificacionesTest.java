package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del protocolo de CU02 (DEC-106): ida y vuelta de cada mensaje y respuestas mal formadas. */
class ProtocoloNotificacionesTest {

    private static final Notificacion N = new Notificacion(3, "12345678Z", TipoNotificacion.PREPARACION_PRUEBA, 5,
            "Preparación de su prueba", "Acuda en ayunas; no\ncome ni beba\\nada", EstadoNotificacion.ENVIADA, 2,
            LocalDateTime.of(2026, 12, 10, 10, 0), LocalDateTime.of(2026, 12, 10, 11, 30), null);

    private static List<String> trasOk(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("CP-CU02-26: una notificación con «;», saltos de línea y «\\» en el texto hace ida y vuelta sin perder datos")
    void idaYVuelta() {
        List<String> campos = trasOk(ProtocoloNotificaciones.respuestaNotificacion(N));

        assertEquals(ProtocoloNotificaciones.CAMPOS_NOTIFICACION, campos.size());
        assertEquals(N, ProtocoloNotificaciones.notificacionDesdeRespuesta(campos));
    }

    @Test
    @DisplayName("CP-CU02-35: Las fechas viajan como aaaa-mm-ddThh:mm y el campo vacío es «no indicado»")
    void formatoDeLasFechas() {
        List<String> campos = ProtocoloNotificaciones.camposNotificacion(N);

        assertEquals("2026-12-10T10:00", campos.get(8));
        assertEquals("2026-12-10T11:30", campos.get(9));
        assertEquals("", campos.get(10));
        assertEquals("PREPARACION_PRUEBA", campos.get(2));
        assertEquals("ENVIADA", campos.get(6));
    }

    @Test
    @DisplayName("CP-CU02-36: Un listado sin notificaciones es solo OK y se lee como lista vacía")
    void listadoVacio() {
        assertEquals("OK", ProtocoloNotificaciones.respuestaListado(List.of()));
        assertTrue(ProtocoloNotificaciones.listadoDesdeCampos(trasOk("OK")).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-37: Un listado con varias notificaciones conserva el orden")
    void listadoConVarias() {
        Notificacion otra = N.leida(LocalDateTime.of(2026, 12, 11, 8, 0));
        List<Notificacion> original = List.of(otra, N);

        List<Notificacion> leidas = ProtocoloNotificaciones.listadoDesdeCampos(
                trasOk(ProtocoloNotificaciones.respuestaListado(original)));

        assertEquals(original, leidas);
    }

    @Test
    @DisplayName("CP-CU02-38: Las peticiones llevan el DNI primero; un DNI nulo viaja vacío")
    void peticiones() {
        assertEquals("LISTAR_NOTIFICACIONES;12345678Z", ProtocoloNotificaciones.peticionListar("12345678Z"));
        assertEquals("LISTAR_NOTIFICACIONES;", ProtocoloNotificaciones.peticionListar(null));
        assertEquals("ABRIR_NOTIFICACION;12345678Z;3", ProtocoloNotificaciones.peticionAbrir("12345678Z", 3));
        assertEquals("ABRIR_NOTIFICACION;;3", ProtocoloNotificaciones.peticionAbrir(null, 3));
    }

    @Test
    @DisplayName("CP-CU02-39: Respuestas mal formadas → IllegalArgumentException")
    void respuestasMalFormadas() {
        List<String> buenos = new ArrayList<>(ProtocoloNotificaciones.camposNotificacion(N));

        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloNotificaciones.notificacionDesdeRespuesta(buenos.subList(0, 10)));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloNotificaciones.listadoDesdeCampos(buenos.subList(0, 10)));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloNotificaciones.notificacionDesdeCampos(buenos, 1));
        for (int posicion : new int[] {0, 2, 3, 6, 7, 8}) {
            List<String> mal = new ArrayList<>(buenos);
            mal.set(posicion, "no válido");
            assertThrows(IllegalArgumentException.class,
                    () -> ProtocoloNotificaciones.notificacionDesdeRespuesta(mal), "campo " + posicion);
        }
    }

    @Test
    @DisplayName("CP-CU02-40: El error NOTIFICACION_NO_ENCONTRADA se serializa y se lee como cualquier otro")
    void errorNuevo() {
        String linea = Protocolo.respuestaErrorConDetalle(CodigoError.NOTIFICACION_NO_ENCONTRADA, null);

        assertEquals("ERROR;NOTIFICACION_NO_ENCONTRADA", linea);
        assertEquals(CodigoError.NOTIFICACION_NO_ENCONTRADA, Respuesta.leer(linea).codigo());
    }
}
