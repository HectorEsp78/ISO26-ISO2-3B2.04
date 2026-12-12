package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import es.uclm.esi.iso2.servidor.notificaciones.INotificacionService;
import es.uclm.esi.iso2.servidor.notificaciones.NotificacionException;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las operaciones de CU02 a nivel de protocolo, con un servicio simulado que guarda lo
 * que recibe. Las reglas se prueban en {@code NotificacionServiceTest}.
 */
class OperacionesNotificacionesTest {

    private static final Notificacion NOTIFICACION = new Notificacion(3, "12345678Z",
            TipoNotificacion.RECORDATORIO_CITA, 5, "Recordatorio de cita", "Tiene una cita; mañana\nsin falta",
            EstadoNotificacion.ENVIADA, 1, LocalDateTime.of(2026, 12, 10, 10, 0),
            LocalDateTime.of(2026, 12, 10, 10, 1), null);

    private ManejadorPeticiones manejador;
    private final StringBuilder llamadas = new StringBuilder();
    private NotificacionException error;
    private List<Notificacion> lista = List.of(NOTIFICACION);

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesNotificaciones.registrar(manejador, new INotificacionService() {
            @Override
            public List<Notificacion> listarNotificaciones(String dni) {
                llamadas.append("listar ").append(dni);
                if (error != null) {
                    throw error;
                }
                return lista;
            }

            @Override
            public Notificacion abrirNotificacion(String dni, long id) {
                llamadas.append("abrir ").append(dni).append(' ').append(id);
                if (error != null) {
                    throw error;
                }
                return NOTIFICACION.leida(LocalDateTime.of(2026, 12, 10, 11, 0));
            }

            @Override
            public int revisarAvisos() {
                throw new UnsupportedOperationException();
            }
        });
    }

    @Test
    @DisplayName("CP-CU02-68: LISTAR_NOTIFICACIONES correcta → OK con las notificaciones de 11 campos")
    void listarCorrecta() {
        String respuesta = manejador.atender("LISTAR_NOTIFICACIONES;12345678Z");

        assertEquals("listar 12345678Z", llamadas.toString());
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0));
        assertEquals(List.of(NOTIFICACION),
                ProtocoloNotificaciones.listadoDesdeCampos(campos.subList(1, campos.size())));
    }

    @Test
    @DisplayName("CP-CU02-69: LISTAR_NOTIFICACIONES sin notificaciones → solo OK")
    void listarVacia() {
        lista = List.of();

        assertEquals("OK", manejador.atender("LISTAR_NOTIFICACIONES;12345678Z"));
    }

    @Test
    @DisplayName("CP-CU02-24: LISTAR_NOTIFICACIONES con DNI vacío → ERROR;CAMPO_OBLIGATORIO;dni (lo decide el servicio)")
    void listarSinDni() {
        error = new NotificacionException(CodigoError.CAMPO_OBLIGATORIO, "dni");

        assertEquals("ERROR;CAMPO_OBLIGATORIO;dni", manejador.atender("LISTAR_NOTIFICACIONES;"));
        assertEquals("listar ", llamadas.toString());
    }

    @Test
    @DisplayName("CP-CU02-70: ABRIR_NOTIFICACION correcta → OK con la notificación ya LEIDA")
    void abrirCorrecta() {
        String respuesta = manejador.atender("ABRIR_NOTIFICACION;12345678Z;3");

        assertEquals("abrir 12345678Z 3", llamadas.toString());
        List<String> campos = Protocolo.descomponer(respuesta);
        Notificacion n = ProtocoloNotificaciones.notificacionDesdeRespuesta(campos.subList(1, campos.size()));
        assertEquals(EstadoNotificacion.LEIDA, n.estado());
        assertEquals(LocalDateTime.of(2026, 12, 10, 11, 0), n.fechaLectura());
    }

    @Test
    @DisplayName("CP-CU02-25: ABRIR_NOTIFICACION con id no numérico → ERROR;CAMPO_NO_VALIDO;id sin llamar al servicio")
    void abrirConIdNoNumerico() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("ABRIR_NOTIFICACION;12345678Z;abc"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("ABRIR_NOTIFICACION;12345678Z;1.5"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;id", manejador.atender("ABRIR_NOTIFICACION;12345678Z;"));
        assertEquals("", llamadas.toString());
    }

    @Test
    @DisplayName("CP-CU02-71: ABRIR_NOTIFICACION de una ajena o inexistente → ERROR;NOTIFICACION_NO_ENCONTRADA")
    void abrirNoEncontrada() {
        error = new NotificacionException(CodigoError.NOTIFICACION_NO_ENCONTRADA);

        assertEquals("ERROR;NOTIFICACION_NO_ENCONTRADA", manejador.atender("ABRIR_NOTIFICACION;12345678Z;99"));
    }

    @Test
    @DisplayName("CP-CU02-72: Número de argumentos incorrecto → ERROR;PETICION_NO_VALIDA")
    void numeroDeArgumentosIncorrecto() {
        for (String peticion : new String[] {"LISTAR_NOTIFICACIONES", "LISTAR_NOTIFICACIONES;a;b",
                "ABRIR_NOTIFICACION;a", "ABRIR_NOTIFICACION;a;1;2"}) {
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(peticion), peticion);
        }
        assertEquals("", llamadas.toString());
    }

    @Test
    @DisplayName("CP-CU02-73: Un fallo inesperado del servicio → ERROR;ERROR_INTERNO sin cortar el manejador")
    void falloInesperado() {
        ManejadorPeticiones otro = new ManejadorPeticiones();
        OperacionesNotificaciones.registrar(otro, new INotificacionService() {
            @Override
            public List<Notificacion> listarNotificaciones(String dni) {
                throw new IllegalStateException("fallo de prueba");
            }

            @Override
            public Notificacion abrirNotificacion(String dni, long id) {
                throw new IllegalStateException("fallo de prueba");
            }

            @Override
            public int revisarAvisos() {
                return 0;
            }
        });

        assertEquals("ERROR;ERROR_INTERNO", otro.atender("LISTAR_NOTIFICACIONES;12345678Z"));
        assertTrue(otro.atender("PING").startsWith("OK"));
    }
}
