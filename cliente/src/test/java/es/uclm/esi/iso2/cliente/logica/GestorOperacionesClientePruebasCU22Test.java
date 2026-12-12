package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioOperaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioOperaciones;
import es.uclm.esi.iso2.cliente.servicio.ServicioOperacionesEnMemoria;
import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU22 (DEC-052) sobre {@link GestorOperacionesCliente}. Usan el servicio en memoria
 * del cliente con un reloj que se adelanta a mano, y un servicio propio que cuenta las llamadas y puede
 * fallar con el código que se le diga (sin Mockito).
 */
class GestorOperacionesClientePruebasCU22Test {

    private static final String USUARIO = "recepcion1";

    private Reloj reloj;
    private ServicioOperacionesEnMemoria memoria;
    private ServicioQueCuenta contador;

    /** Reloj que se adelanta a mano. */
    private static final class Reloj extends Clock {
        private Instant instante = Instant.parse("2026-12-10T10:00:00Z");

        void avanzar(Duration tiempo) {
            instante = instante.plus(tiempo);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zona) {
            return this;
        }

        @Override
        public Instant instant() {
            return instante;
        }
    }

    /** Servicio que cuenta las llamadas y, si se le indica, falla con un error del servidor. */
    private static final class ServicioQueCuenta implements ServicioOperaciones {
        int llamadas;
        ExcepcionServicioOperaciones fallo;

        private OperacionEnCurso responder() {
            llamadas++;
            if (fallo != null) {
                throw fallo;
            }
            throw new UnsupportedOperationException("solo se usa para errores");
        }

        @Override
        public OperacionEnCurso guardar(String idUsuario, Long id, TipoOperacion tipo, Map<String, String> datos) {
            return responder();
        }

        @Override
        public OperacionEnCurso recuperar(String idUsuario, long id) {
            return responder();
        }

        @Override
        public List<ResumenOperacion> listar(String idUsuario, TipoOperacion tipo) {
            responder();
            return List.of();
        }

        @Override
        public OperacionEnCurso confirmar(String idUsuario, long id) {
            return responder();
        }

        @Override
        public OperacionEnCurso descartar(String idUsuario, long id) {
            return responder();
        }
    }

    @BeforeEach
    void preparar() {
        reloj = new Reloj();
        memoria = new ServicioOperacionesEnMemoria(reloj);
        contador = new ServicioQueCuenta();
    }

    private static Map<String, String> datos(String... pares) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put(pares[i], pares[i + 1]);
        }
        return m;
    }

    /** Alta con todos los datos que el modo en memoria exige al confirmar. */
    private static Map<String, String> altaCompleta() {
        return datos("dni", "12345678Z", "tarjetaSanitaria", "ABCD123456789012", "nombre", "Ana",
                "apellidos", "López", "telefono", "600123456");
    }

    private static void esError(ResultadoOperaciones<?> r, String mensaje, String campo) {
        assertFalse(r.exito());
        assertFalse(r.sinConexion());
        assertNull(r.valor());
        assertEquals(mensaje, r.mensaje());
        assertEquals(campo, r.campoConError());
    }

    // ---- Válidos ----

    @Test
    @DisplayName("CP-CU22-161: guardar recorta el usuario, quita los datos vacíos y avisa de la caducidad (CEV-28, CEV-29)")
    void guardar() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(memoria, " recepcion1 ");
        ResultadoOperaciones<OperacionEnCurso> r = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE,
                datos("dni", " 12345678Z ", "nombre", ""));
        assertEquals(USUARIO, gestor.idUsuario());
        assertTrue(r.exito());
        assertEquals(MensajesOperaciones.GUARDADA, r.mensaje());
        assertEquals(EstadoOperacion.EN_CURSO, r.valor().estado());
        assertEquals(USUARIO, r.valor().idUsuario());
        assertEquals(Map.of("dni", "12345678Z"), r.valor().datos());
    }

    @Test
    @DisplayName("CP-CU22-162: listar sin operaciones avisa de que no hay; con operaciones no da mensaje (CEV-25)")
    void listar() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(memoria, USUARIO);
        ResultadoOperaciones<List<ResumenOperacion>> vacia = gestor.listar(null);
        assertTrue(vacia.exito());
        assertTrue(vacia.valor().isEmpty());
        assertEquals(MensajesOperaciones.SIN_OPERACIONES, vacia.mensaje());

        gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, datos("dni", "12345678Z"));
        gestor.guardar(null, TipoOperacion.PROGRAMAR_CITA, datos("dni", "12345678Z"));
        ResultadoOperaciones<List<ResumenOperacion>> llena = gestor.listar(null);
        assertTrue(llena.exito());
        assertEquals(2, llena.valor().size());
        assertEquals("", llena.mensaje());
        assertEquals(1, gestor.listar(TipoOperacion.PROGRAMAR_CITA).valor().size());
    }

    @Test
    @DisplayName("CP-CU22-163: recuperar, confirmar y descartar dan éxito con su mensaje (CA-03, CA-05, CA-10)")
    void recuperarConfirmarDescartar() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(memoria, USUARIO);
        long id = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, altaCompleta()).valor().id();
        ResultadoOperaciones<OperacionEnCurso> recuperada = gestor.recuperar(id);
        assertTrue(recuperada.exito());
        assertEquals("", recuperada.mensaje());
        assertEquals(altaCompleta(), recuperada.valor().datos());

        ResultadoOperaciones<OperacionEnCurso> confirmada = gestor.confirmar(id);
        assertTrue(confirmada.exito());
        assertEquals(EstadoOperacion.CONFIRMADA, confirmada.valor().estado());
        assertEquals(confirmada.valor().resultado(), confirmada.mensaje());

        long otra = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, datos("dni", "1")).valor().id();
        ResultadoOperaciones<OperacionEnCurso> descartada = gestor.descartar(otra);
        assertTrue(descartada.exito());
        assertEquals(MensajesOperaciones.DESCARTADA, descartada.mensaje());
        assertEquals(EstadoOperacion.DESCARTADA, descartada.valor().estado());
    }

    // ---- Inválidos: no se llama al servidor ----

    @Test
    @DisplayName("CP-CU22-166: sin usuario ninguna operación llama al servidor y se señala «idUsuario» (CEI-28)")
    void sinUsuario() {
        for (String usuario : new String[] {null, "   "}) {
            GestorOperacionesCliente gestor = new GestorOperacionesCliente(contador, usuario);
            List<Function<GestorOperacionesCliente, ResultadoOperaciones<?>>> operaciones = List.of(
                    g -> g.guardar(null, TipoOperacion.ALTA_PACIENTE, datos("dni", "1")),
                    g -> g.listar(null), g -> g.recuperar(1), g -> g.confirmar(1), g -> g.descartar(1));
            for (Function<GestorOperacionesCliente, ResultadoOperaciones<?>> operacion : operaciones) {
                esError(operacion.apply(gestor), "Falta el dato obligatorio «Usuario».", "idUsuario");
            }
        }
        assertEquals(0, contador.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-167: usuario de 21 caracteres → error en «Usuario» sin llamar al servidor (AVL-I1)")
    void usuarioLargo() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(contador, "r".repeat(21));
        esError(gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, datos("dni", "1")),
                "El dato «Usuario» no es válido: debe ser de hasta 20 caracteres.", "idUsuario");
        assertEquals(0, contador.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-168: guardar sin datos → aviso y se señala «datos» sin llamar al servidor (CEI-29, FA-01)")
    void guardarSinDatos() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(contador, USUARIO);
        esError(gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, Map.of()),
                "No hay ningún dato que guardar: rellena al menos uno.", "datos");
        assertEquals(0, contador.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-169: un dato de 2001 caracteres se señala por su nombre sin llamar al servidor (CEI-30, AVL-I3)")
    void datoDemasiadoLargo() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(contador, USUARIO);
        esError(gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, datos("direccion", "a".repeat(2001))),
                "El dato «Dirección» no es válido: debe ser de hasta 2000 caracteres para guardarse; "
                        + "el formato se comprueba al confirmar.", "direccion");
        assertEquals(0, contador.llamadas);
    }

    // ---- Inválidos: errores que devuelve el servidor ----

    @Test
    @DisplayName("CP-CU22-170: recuperar la operación de otro usuario → «no existe o no es tuya» (CEI-31, FA-02)")
    void recuperarAjena() {
        long ajena = memoria.guardar("recepcion2", null, TipoOperacion.ALTA_PACIENTE, datos("dni", "1")).id();
        esError(new GestorOperacionesCliente(memoria, USUARIO).recuperar(ajena),
                "Esa operación guardada no existe o no es tuya.", null);
    }

    @Test
    @DisplayName("CP-CU22-171: confirmar a las 24 h → «ha caducado» (CEI-31, FA-03)")
    void confirmarCaducada() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(memoria, USUARIO);
        long id = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, altaCompleta()).valor().id();
        reloj.avanzar(Duration.ofHours(24));
        esError(gestor.confirmar(id), "Esa operación ha caducado: llevaba más de 24 horas sin guardarse.", null);
    }

    @Test
    @DisplayName("CP-CU22-172: descartar una ya confirmada → «ya se ha confirmado o descartado» (CEI-31, FA-04)")
    void descartarConfirmada() {
        GestorOperacionesCliente gestor = new GestorOperacionesCliente(memoria, USUARIO);
        long id = gestor.guardar(null, TipoOperacion.ALTA_PACIENTE, altaCompleta()).valor().id();
        gestor.confirmar(id);
        esError(gestor.descartar(id), "Esa operación ya se ha confirmado o descartado y no se puede cambiar.", null);
    }

    @Test
    @DisplayName("CP-CU22-173: si CU12 rechaza el alta (DNI_DUPLICADO;dni) se explica y se señala el DNI (CEI-32, FA-05)")
    void confirmarDniDuplicado() {
        contador.fallo = new ExcepcionServicioOperaciones(CodigoError.DNI_DUPLICADO, "dni", null);
        esError(new GestorOperacionesCliente(contador, USUARIO).confirmar(4),
                "Ya existe un paciente con ese DNI/NIE.", "dni");
        assertEquals(1, contador.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-174: si CU13 rechaza la 2.ª cita del lote (SOLAPE_RECURSO;citas:2) el mensaje dice la línea (CEI-32, RN-07)")
    void confirmarLoteConLinea() {
        contador.fallo = new ExcepcionServicioOperaciones(CodigoError.SOLAPE_RECURSO, "citas:2", null);
        esError(new GestorOperacionesCliente(contador, USUARIO).confirmar(4),
                "Línea 2: El recurso ya tiene otra cita a esa hora.", "citas");
    }
}
