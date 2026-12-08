package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioOperaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioOperaciones;
import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de CU22 en el cliente con un servicio falso (DEC-060: la pantalla no se prueba, solo lo
 * que esta decide). Cada prueba lleva el identificador del caso (CP-CU22-nn).
 */
class GestorOperacionesClienteTest {

    private static final String USUARIO = "recepcion1";
    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0);

    private static OperacionEnCurso operacion(long id, EstadoOperacion estado, String resultado) {
        return new OperacionEnCurso(id, USUARIO, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "12345678Z"), estado,
                resultado, T, T, T.plusHours(24));
    }

    /** Servicio falso: devuelve lo que se le indica, o lanza el error indicado, y anota las llamadas. */
    private static final class ServicioFalso implements ServicioOperaciones {
        OperacionEnCurso operacion = operacion(1, EstadoOperacion.EN_CURSO, "");
        List<ResumenOperacion> lista = List.of();
        ExcepcionServicioOperaciones error;
        final List<String> llamadas = new ArrayList<>();
        Map<String, String> datosRecibidos;

        private <R> R devolver(R valor) {
            if (error != null) {
                throw error;
            }
            return valor;
        }

        @Override
        public OperacionEnCurso guardar(String u, Long id, TipoOperacion tipo, Map<String, String> datos) {
            llamadas.add("guardar:" + u + ":" + id + ":" + tipo);
            datosRecibidos = datos;
            return devolver(operacion);
        }

        @Override
        public OperacionEnCurso recuperar(String u, long id) {
            llamadas.add("recuperar:" + u + ":" + id);
            return devolver(operacion);
        }

        @Override
        public List<ResumenOperacion> listar(String u, TipoOperacion tipo) {
            llamadas.add("listar:" + u + ":" + tipo);
            return devolver(lista);
        }

        @Override
        public OperacionEnCurso confirmar(String u, long id) {
            llamadas.add("confirmar:" + u + ":" + id);
            return devolver(operacion);
        }

        @Override
        public OperacionEnCurso descartar(String u, long id) {
            llamadas.add("descartar:" + u + ":" + id);
            return devolver(operacion);
        }
    }

    private final ServicioFalso servicio = new ServicioFalso();
    private final GestorOperacionesCliente gestor = new GestorOperacionesCliente(servicio, " " + USUARIO + " ");

    @Test
    @DisplayName("CP-CU22-85: guardar envía el usuario sin espacios y los datos sin espacios ni vacíos, y avisa de la caducidad")
    void guardar() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("dni", "  12345678Z ");
        datos.put("nombre", "   ");

        ResultadoOperaciones<OperacionEnCurso> r = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, datos);

        assertTrue(r.exito());
        assertEquals(MensajesOperaciones.GUARDADA, r.mensaje());
        assertEquals(List.of("guardar:recepcion1:null:ALTA_PACIENTE"), servicio.llamadas);
        assertEquals(Map.of("dni", "12345678Z"), servicio.datosRecibidos);
        assertEquals(USUARIO, gestor.idUsuario());
    }

    @Test
    @DisplayName("CP-CU22-86: guardar con un id actualiza esa operación")
    void guardarExistente() {
        gestor.guardar(7L, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"));

        assertEquals(List.of("guardar:recepcion1:7:ALTA_PACIENTE"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-87: sin ningún dato escrito no se llama al servidor y se señala «datos»")
    void guardarSinDatos() {
        ResultadoOperaciones<OperacionEnCurso> r = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE,
                Map.of("dni", "  "));

        assertFalse(r.exito());
        assertEquals("No hay ningún dato que guardar: rellena al menos uno.", r.mensaje());
        assertEquals("datos", r.campoConError());
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-88: un dato demasiado largo se señala por su nombre sin llamar al servidor")
    void guardarDatoLargo() {
        ResultadoOperaciones<OperacionEnCurso> r = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE,
                Map.of("direccion", "x".repeat(2001)));

        assertFalse(r.exito());
        assertEquals("direccion", r.campoConError());
        assertTrue(r.mensaje().startsWith("El dato «Dirección» no es válido"));
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-89: sin usuario ninguna operación llama al servidor")
    void sinUsuario() {
        GestorOperacionesCliente sin = new GestorOperacionesCliente(servicio, "  ");
        GestorOperacionesCliente nulo = new GestorOperacionesCliente(servicio, null);

        for (GestorOperacionesCliente g : List.of(sin, nulo)) {
            for (ResultadoOperaciones<?> r : List.of(g.guardar(null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1")),
                    g.listar(null), g.recuperar(1), g.confirmar(1), g.descartar(1))) {
                assertFalse(r.exito());
                assertEquals("idUsuario", r.campoConError());
                assertEquals("Falta el dato obligatorio «Usuario».", r.mensaje());
            }
        }
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-90: listar sin operaciones avisa; con operaciones no añade mensaje")
    void listar() {
        ResultadoOperaciones<List<ResumenOperacion>> vacia = gestor.listar(null);
        assertTrue(vacia.exito());
        assertEquals(MensajesOperaciones.SIN_OPERACIONES, vacia.mensaje());

        servicio.lista = List.of(operacion(1, EstadoOperacion.EN_CURSO, "").resumen());
        ResultadoOperaciones<List<ResumenOperacion>> con = gestor.listar(TipoOperacion.ALTA_PACIENTE);
        assertEquals(1, con.valor().size());
        assertEquals("", con.mensaje());
        assertEquals(List.of("listar:recepcion1:null", "listar:recepcion1:ALTA_PACIENTE"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-91: recuperar devuelve la operación sin mensaje")
    void recuperar() {
        ResultadoOperaciones<OperacionEnCurso> r = gestor.recuperar(1);

        assertTrue(r.exito());
        assertEquals("", r.mensaje());
        assertEquals(List.of("recuperar:recepcion1:1"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-92: confirmar muestra lo que se hizo; descartar avisa de que se descartó")
    void confirmarYDescartar() {
        servicio.operacion = operacion(1, EstadoOperacion.CONFIRMADA, "Paciente 12345678Z dado de alta");
        assertEquals("Paciente 12345678Z dado de alta", gestor.confirmar(1).mensaje());

        servicio.operacion = operacion(1, EstadoOperacion.DESCARTADA, "");
        assertEquals(MensajesOperaciones.DESCARTADA, gestor.descartar(1).mensaje());
        assertEquals(List.of("confirmar:recepcion1:1", "descartar:recepcion1:1"), servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-93: al confirmar, el error de la operación real se explica y se señala su dato")
    void confirmarConErrorDeLaOperacionReal() {
        servicio.error = new ExcepcionServicioOperaciones(CodigoError.DNI_DUPLICADO, "dni", null);
        ResultadoOperaciones<OperacionEnCurso> duplicado = gestor.confirmar(1);
        assertFalse(duplicado.exito());
        assertEquals("Ya existe un paciente con ese DNI/NIE.", duplicado.mensaje());
        assertEquals("dni", duplicado.campoConError());

        servicio.error = new ExcepcionServicioOperaciones(CodigoError.TARJETA_DUPLICADA, null, null);
        assertEquals("tarjetaSanitaria", gestor.confirmar(1).campoConError());

        servicio.error = new ExcepcionServicioOperaciones(CodigoError.CAMPO_NO_VALIDO, "telefono", null);
        ResultadoOperaciones<OperacionEnCurso> telefono = gestor.confirmar(1);
        assertEquals("telefono", telefono.campoConError());
        assertTrue(telefono.mensaje().startsWith("El dato «Teléfono» no es válido"));
    }

    @Test
    @DisplayName("CP-CU22-94: un error de una línea del lote lleva el número de línea y señala «citas»")
    void errorDeLinea() {
        servicio.error = new ExcepcionServicioOperaciones(CodigoError.SOLAPE_RECURSO, "citas:2", null);

        ResultadoOperaciones<OperacionEnCurso> r = gestor.confirmar(1);

        assertEquals("Línea 2: El recurso ya tiene otra cita a esa hora.", r.mensaje());
        assertEquals("citas", r.campoConError());
    }

    @Test
    @DisplayName("CP-CU22-95: los errores propios de CU22 tienen su mensaje")
    void erroresPropios() {
        servicio.error = new ExcepcionServicioOperaciones(CodigoError.OPERACION_CADUCADA);
        assertEquals("Esa operación ha caducado: llevaba más de 24 horas sin guardarse.", gestor.recuperar(1).mensaje());
        servicio.error = new ExcepcionServicioOperaciones(CodigoError.OPERACION_NO_ENCONTRADA);
        assertEquals("Esa operación guardada no existe o no es tuya.", gestor.recuperar(1).mensaje());
        servicio.error = new ExcepcionServicioOperaciones(CodigoError.OPERACION_NO_EN_CURSO);
        assertEquals("Esa operación ya se ha confirmado o descartado y no se puede cambiar.",
                gestor.descartar(1).mensaje());
        assertEquals(null, gestor.descartar(1).campoConError());
    }

    @Test
    @DisplayName("CP-CU22-96: sin conexión se indica aparte y con su mensaje")
    void sinConexion() {
        servicio.error = new ExcepcionServicioOperaciones(CodigoError.SIN_CONEXION, null, null);

        ResultadoOperaciones<List<ResumenOperacion>> r = gestor.listar(null);

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertEquals("No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.", r.mensaje());
    }
}
