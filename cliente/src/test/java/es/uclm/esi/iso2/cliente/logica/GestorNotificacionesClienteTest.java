package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionNotificaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioNotificaciones;
import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de CU02 en el cliente con un servicio falso (DEC-060: la pantalla no se prueba, solo
 * lo que esta decide). Cada prueba lleva el identificador del caso (CP-CU02-nn).
 */
class GestorNotificacionesClienteTest {

    private static final String DNI = "12345678Z";

    private static Notificacion notificacion(long id, EstadoNotificacion estado) {
        return new Notificacion(id, DNI, TipoNotificacion.RECORDATORIO_CITA, 7, "Asunto " + id, "Mensaje", estado, 1,
                LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 9, 0), null);
    }

    /** Servicio falso: devuelve lo que se le indica, o lanza el error indicado, y anota las llamadas. */
    private static final class ServicioFalso implements ServicioNotificaciones {
        List<Notificacion> lista = List.of();
        Notificacion abierta = notificacion(1, EstadoNotificacion.LEIDA);
        ExcepcionNotificaciones error;
        final List<String> llamadas = new ArrayList<>();

        @Override
        public List<Notificacion> listar(String dni) {
            llamadas.add("listar:" + dni);
            if (error != null) {
                throw error;
            }
            return lista;
        }

        @Override
        public Notificacion abrir(String dni, long idNotificacion) {
            llamadas.add("abrir:" + dni + ":" + idNotificacion);
            if (error != null) {
                throw error;
            }
            return abierta;
        }
    }

    @Test
    @DisplayName("CP-CU02-80: listar con notificaciones → éxito sin mensaje y con el DNI normalizado")
    void listarConNotificaciones() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.lista = List.of(notificacion(2, EstadoNotificacion.ENVIADA), notificacion(1, EstadoNotificacion.LEIDA));

        ResultadoNotificaciones<List<Notificacion>> r = new GestorNotificacionesCliente(servicio, " 12345678z ").listar();

        assertTrue(r.exito());
        assertEquals(servicio.lista, r.valor());
        assertEquals("", r.mensaje());
        assertEquals(List.of("listar:12345678Z"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-28: lista vacía → éxito con el mensaje «no tienes notificaciones» (FA-07)")
    void listaVacia() {
        ResultadoNotificaciones<List<Notificacion>> r = new GestorNotificacionesCliente(new ServicioFalso(), DNI).listar();

        assertTrue(r.exito());
        assertTrue(r.valor().isEmpty());
        assertEquals(MensajesNotificaciones.SIN_NOTIFICACIONES, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU02-29: sin conexión con el servidor → resultado sinConexion y mensaje claro (FA-09)")
    void sinConexion() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.error = new ExcepcionNotificaciones(CodigoError.SIN_CONEXION);
        GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(servicio, DNI);

        ResultadoNotificaciones<List<Notificacion>> lista = gestor.listar();
        ResultadoNotificaciones<Notificacion> abierta = gestor.abrir(1);

        for (ResultadoNotificaciones<?> r : List.of(lista, abierta)) {
            assertFalse(r.exito());
            assertTrue(r.sinConexion());
            assertEquals(MensajesError.mensaje(CodigoError.SIN_CONEXION, null), r.mensaje());
            assertTrue(r.campo().isEmpty());
        }
    }

    @Test
    @DisplayName("CP-CU02-81: abrir una notificación → se pide con su id y el DNI normalizado")
    void abrir() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.abierta = notificacion(5, EstadoNotificacion.LEIDA);

        ResultadoNotificaciones<Notificacion> r = new GestorNotificacionesCliente(servicio, " 12345678z ").abrir(5);

        assertTrue(r.exito());
        assertEquals(EstadoNotificacion.LEIDA, r.valor().estado());
        assertEquals(List.of("abrir:12345678Z:5"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU02-82: abrir una ajena o inexistente → mensaje sin detalles internos y sin campo (RN-07, FA-08)")
    void abrirAjena() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.error = new ExcepcionNotificaciones(CodigoError.NOTIFICACION_NO_ENCONTRADA);

        ResultadoNotificaciones<Notificacion> r = new GestorNotificacionesCliente(servicio, DNI).abrir(99);

        assertFalse(r.exito());
        assertFalse(r.sinConexion());
        assertEquals("Esa notificación no está entre las tuyas.", r.mensaje());
        assertTrue(r.campo().isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-83: sin DNI del paciente → error en el campo dni sin llamar al servicio")
    void sinDni() {
        ServicioFalso servicio = new ServicioFalso();
        for (String dni : new String[] {null, "", "   "}) {
            GestorNotificacionesCliente gestor = new GestorNotificacionesCliente(servicio, dni);
            ResultadoNotificaciones<?> lista = gestor.listar();
            ResultadoNotificaciones<?> abierta = gestor.abrir(1);
            for (ResultadoNotificaciones<?> r : List.of(lista, abierta)) {
                assertFalse(r.exito());
                assertEquals("dni", r.campoConError());
                assertEquals("Falta el campo obligatorio «DNI/NIE».", r.mensaje());
            }
        }
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-84: error de campo devuelto por el servidor → se señala el campo")
    void errorDeCampo() {
        ServicioFalso servicio = new ServicioFalso();
        servicio.error = new ExcepcionNotificaciones(CodigoError.CAMPO_NO_VALIDO, "id", null);

        ResultadoNotificaciones<Notificacion> r = new GestorNotificacionesCliente(servicio, DNI).abrir(1);

        assertFalse(r.exito());
        assertEquals("id", r.campoConError());
        assertEquals("El campo «Notificación» no es válido: debe ser un número.", r.mensaje());
    }
}
