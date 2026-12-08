package es.uclm.esi.iso2.servidor.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.dominio.ValidadorOperacionEnCurso;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias del autor de CU22 sobre {@link OperacionEnCursoService}, con un DAO en memoria,
 * ejecutores simulados y un reloj que se puede adelantar. Cada prueba lleva el identificador del
 * caso de diseño (CP-CU22-nn). Las pruebas cruzadas del caso de uso las hace otra persona.
 */
class OperacionEnCursoServiceTest {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final String USUARIO = "recepcion1";
    private static final String OTRO = "recepcion2";

    private DaoEnMemoria dao;
    private RelojAjustable reloj;
    private EjecutorFalso altaPaciente;
    private EjecutorFalso programarCita;
    private OperacionEnCursoService servicio;

    /** Reloj que empieza en {@link #INICIO} y se adelanta a mano. */
    static final class RelojAjustable extends Clock {
        private Instant instante = INICIO.toInstant(ZoneOffset.UTC);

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

    /** Ejecutor que guarda lo que recibe y puede fallar. */
    static final class EjecutorFalso implements EjecutorOperacion {
        private final TipoOperacion tipo;
        Map<String, String> recibido;
        int llamadas;
        OperacionEnCursoException fallo;

        EjecutorFalso(TipoOperacion tipo) {
            this.tipo = tipo;
        }

        @Override
        public TipoOperacion tipo() {
            return tipo;
        }

        @Override
        public String ejecutar(Map<String, String> datos) {
            llamadas++;
            recibido = datos;
            if (fallo != null) {
                throw fallo;
            }
            return "Hecho " + tipo;
        }
    }

    @BeforeEach
    void preparar() {
        dao = new DaoEnMemoria();
        reloj = new RelojAjustable();
        altaPaciente = new EjecutorFalso(TipoOperacion.ALTA_PACIENTE);
        programarCita = new EjecutorFalso(TipoOperacion.PROGRAMAR_CITA);
        servicio = new OperacionEnCursoService(dao, List.of(altaPaciente, programarCita), reloj);
    }

    private static Map<String, String> datos(String... paresCampoValor) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < paresCampoValor.length; i += 2) {
            m.put(paresCampoValor[i], paresCampoValor[i + 1]);
        }
        return m;
    }

    private OperacionEnCurso guardarAlta(String usuario) {
        return servicio.guardar(usuario, null, "ALTA_PACIENTE", datos("dni", "12345678Z", "nombre", "Ana"));
    }

    private static CodigoError codigoDe(OperacionEnCursoException e) {
        return e.codigo();
    }

    // ---- Guardar ----

    @Test
    @DisplayName("CP-CU22-01 Guardar una operación nueva con datos incompletos la deja EN_CURSO")
    void guardarNueva() {
        OperacionEnCurso o = guardarAlta(USUARIO);

        assertEquals(1L, o.id());
        assertEquals(USUARIO, o.idUsuario());
        assertEquals(TipoOperacion.ALTA_PACIENTE, o.tipo());
        assertEquals(EstadoOperacion.EN_CURSO, o.estado());
        assertEquals("Ana", o.valor("nombre"));
        assertEquals(INICIO, o.creada());
        assertEquals(INICIO.plus(OperacionEnCursoService.CADUCIDAD), o.caduca());
        assertEquals(0, altaPaciente.llamadas, "guardar no ejecuta la operación real");
    }

    @Test
    @DisplayName("CP-CU22-02 Guardar con un id sustituye los datos y renueva la caducidad")
    void guardarActualizaYRenueva() {
        OperacionEnCurso primera = guardarAlta(USUARIO);
        reloj.avanzar(Duration.ofHours(5));

        OperacionEnCurso segunda = servicio.guardar(USUARIO, primera.id(), "ALTA_PACIENTE",
                datos("dni", "12345678Z", "telefono", "600123456"));

        assertEquals(primera.id(), segunda.id());
        assertEquals(INICIO, segunda.creada());
        assertEquals(INICIO.plusHours(5), segunda.actualizada());
        assertEquals(INICIO.plusHours(5).plus(OperacionEnCursoService.CADUCIDAD), segunda.caduca());
        assertEquals("", segunda.valor("nombre"), "lo que ya no se envía se quita");
        assertEquals("600123456", segunda.valor("telefono"));
        assertEquals(1, dao.filas.size());
    }

    @Test
    @DisplayName("CP-CU22-03 Los datos vacíos no se guardan y se quitan los espacios")
    void guardarNormaliza() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, "ALTA_PACIENTE",
                datos("dni", "  12345678Z ", "nombre", "   ", "apellidos", ""));

        assertEquals(Map.of("dni", "12345678Z"), o.datos());
    }

    @Test
    @DisplayName("CP-CU22-04 No se guarda sin usuario, con tipo desconocido, sin datos o con un dato que no es del tipo")
    void guardarRechazaFormaIncorrecta() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(" ", null, "ALTA_PACIENTE", datos("dni", "1"))).codigo());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar("u".repeat(21), null, "ALTA_PACIENTE", datos("dni", "1"))).codigo());
        OperacionEnCursoException tipo = assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, null, "OTRA", datos("dni", "1")));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, tipo.codigo());
        assertEquals("tipo", tipo.detalle());
        OperacionEnCursoException vacio = assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, null, "ALTA_PACIENTE", datos("dni", "  ")));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, vacio.codigo());
        assertEquals("datos", vacio.detalle());
        OperacionEnCursoException ajeno = assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, null, "ALTA_PACIENTE", datos("inicio", "2026-12-10T09:30")));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, ajeno.codigo());
        assertEquals("inicio", ajeno.detalle());
        assertTrue(dao.filas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-05 Un dato demasiado largo no se guarda")
    void guardarRechazaDatoLargo() {
        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, null, "ALTA_PACIENTE",
                        datos("direccion", "x".repeat(ValidadorOperacionEnCurso.MAX_VALOR + 1))));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("direccion", e.detalle());
    }

    @Test
    @DisplayName("CP-CU22-06 No se puede cambiar el tipo de una operación ya guardada")
    void guardarNoCambiaTipo() {
        OperacionEnCurso o = guardarAlta(USUARIO);

        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, o.id(), "PROGRAMAR_CITA", datos("dni", "12345678Z")));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("tipo", e.detalle());
    }

    // ---- Recuperar y listar ----

    @Test
    @DisplayName("CP-CU22-07 Recuperar devuelve los datos tal como se guardaron")
    void recuperar() {
        OperacionEnCurso guardada = guardarAlta(USUARIO);

        assertEquals(guardada, servicio.recuperar(USUARIO, guardada.id()));
    }

    @Test
    @DisplayName("CP-CU22-08 Un usuario no ve las operaciones de otro (no se dice si existe)")
    void recuperarDeOtroUsuario() {
        OperacionEnCurso ajena = guardarAlta(OTRO);

        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.recuperar(USUARIO, ajena.id())).codigo());
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.recuperar(USUARIO, 999)).codigo());
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, ajena.id(), "ALTA_PACIENTE", datos("dni", "1"))).codigo());
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.confirmar(USUARIO, ajena.id())).codigo());
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.descartar(USUARIO, ajena.id())).codigo());
        assertEquals(EstadoOperacion.EN_CURSO, dao.filas.get(ajena.id()).estado());
    }

    @Test
    @DisplayName("CP-CU22-09 Listar da solo las operaciones del usuario en curso, de la más reciente a la más antigua")
    void listar() {
        OperacionEnCurso primera = guardarAlta(USUARIO);
        reloj.avanzar(Duration.ofMinutes(10));
        OperacionEnCurso segunda = servicio.guardar(USUARIO, null, "PROGRAMAR_CITA",
                datos("dni", "12345678Z", "inicio", "2026-12-11T09:30"));
        guardarAlta(OTRO);
        OperacionEnCurso descartada = guardarAlta(USUARIO);
        servicio.descartar(USUARIO, descartada.id());

        List<ResumenOperacion> todas = servicio.listar(USUARIO, null);

        assertEquals(2, todas.size());
        assertEquals(segunda.id(), todas.get(0).id());
        assertEquals("12345678Z 2026-12-11T09:30", todas.get(0).descripcion());
        assertEquals(primera.id(), todas.get(1).id());
        assertEquals(1, servicio.listar(USUARIO, "ALTA_PACIENTE").size());
        assertEquals(2, servicio.listar(USUARIO, "").size());
        assertTrue(servicio.listar("nadie", null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-10 Listar con un tipo desconocido es un error de campo")
    void listarTipoDesconocido() {
        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> servicio.listar(USUARIO, "OTRA"));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("tipo", e.detalle());
    }

    // ---- Caducidad ----

    @Test
    @DisplayName("CP-CU22-11 A las 24 horas sin actividad la operación caduca y deja de listarse")
    void caduca() {
        OperacionEnCurso o = guardarAlta(USUARIO);

        reloj.avanzar(Duration.ofHours(24).minusSeconds(1));
        assertEquals(1, servicio.listar(USUARIO, null).size());
        assertEquals(o.id(), servicio.recuperar(USUARIO, o.id()).id());

        reloj.avanzar(Duration.ofSeconds(1));
        assertTrue(servicio.listar(USUARIO, null).isEmpty());
        assertEquals(CodigoError.OPERACION_CADUCADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.recuperar(USUARIO, o.id())).codigo());
        assertEquals(CodigoError.OPERACION_CADUCADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, o.id(), "ALTA_PACIENTE", datos("dni", "1"))).codigo());
        assertEquals(CodigoError.OPERACION_CADUCADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.confirmar(USUARIO, o.id())).codigo());
        assertEquals(CodigoError.OPERACION_CADUCADA, assertThrows(OperacionEnCursoException.class,
                () -> servicio.descartar(USUARIO, o.id())).codigo());
        assertEquals(0, altaPaciente.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-12 Guardar de nuevo antes de caducar evita la caducidad")
    void guardarEvitaCaducidad() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        reloj.avanzar(Duration.ofHours(20));
        servicio.guardar(USUARIO, o.id(), "ALTA_PACIENTE", datos("dni", "12345678Z"));

        reloj.avanzar(Duration.ofHours(20));

        assertEquals(o.id(), servicio.recuperar(USUARIO, o.id()).id());
    }

    // ---- Confirmar ----

    @Test
    @DisplayName("CP-CU22-13 Confirmar ejecuta la operación real con los datos guardados y queda CONFIRMADA")
    void confirmar() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        reloj.avanzar(Duration.ofMinutes(3));

        OperacionEnCurso confirmada = servicio.confirmar(USUARIO, o.id());

        assertEquals(1, altaPaciente.llamadas);
        assertEquals(o.datos(), altaPaciente.recibido);
        assertEquals(EstadoOperacion.CONFIRMADA, confirmada.estado());
        assertEquals("Hecho ALTA_PACIENTE", confirmada.resultado());
        assertEquals(INICIO.plusMinutes(3), confirmada.actualizada());
        assertEquals(EstadoOperacion.CONFIRMADA, dao.filas.get(o.id()).estado());
        assertTrue(servicio.listar(USUARIO, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-14 Si la operación real falla, el error se devuelve y la operación sigue EN_CURSO")
    void confirmarFalla() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        altaPaciente.fallo = new OperacionEnCursoException(CodigoError.CAMPO_NO_VALIDO, "telefono");

        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class,
                () -> servicio.confirmar(USUARIO, o.id()));

        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("telefono", e.detalle());
        assertEquals(EstadoOperacion.EN_CURSO, dao.filas.get(o.id()).estado());
        assertEquals(o.datos(), dao.filas.get(o.id()).datos());

        altaPaciente.fallo = null;
        assertEquals(EstadoOperacion.CONFIRMADA, servicio.confirmar(USUARIO, o.id()).estado());
        assertEquals(2, altaPaciente.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-15 Una operación confirmada o descartada no se puede cambiar, confirmar ni descartar")
    void noEnCurso() {
        OperacionEnCurso confirmada = guardarAlta(USUARIO);
        servicio.confirmar(USUARIO, confirmada.id());
        OperacionEnCurso descartada = guardarAlta(USUARIO);
        servicio.descartar(USUARIO, descartada.id());

        for (long id : new long[] {confirmada.id(), descartada.id()}) {
            assertEquals(CodigoError.OPERACION_NO_EN_CURSO, assertThrows(OperacionEnCursoException.class,
                    () -> servicio.guardar(USUARIO, id, "ALTA_PACIENTE", datos("dni", "1"))).codigo());
            assertEquals(CodigoError.OPERACION_NO_EN_CURSO, assertThrows(OperacionEnCursoException.class,
                    () -> servicio.confirmar(USUARIO, id)).codigo());
            assertEquals(CodigoError.OPERACION_NO_EN_CURSO, assertThrows(OperacionEnCursoException.class,
                    () -> servicio.descartar(USUARIO, id)).codigo());
        }
        assertEquals(1, altaPaciente.llamadas, "no se ejecuta dos veces");
    }

    @Test
    @DisplayName("CP-CU22-16 Una operación confirmada se puede seguir recuperando para ver su resultado, aunque pase el plazo")
    void recuperarConfirmada() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        servicio.confirmar(USUARIO, o.id());
        reloj.avanzar(Duration.ofDays(3));

        OperacionEnCurso recuperada = servicio.recuperar(USUARIO, o.id());

        assertEquals(EstadoOperacion.CONFIRMADA, recuperada.estado());
        assertEquals("Hecho ALTA_PACIENTE", recuperada.resultado());
    }

    @Test
    @DisplayName("CP-CU22-17 El resultado largo se recorta a 255 caracteres")
    void resultadoLargo() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, "PROGRAMAR_CITA", datos("dni", "12345678Z"));
        OperacionEnCursoService otro = new OperacionEnCursoService(dao, List.of(new EjecutorOperacion() {
            @Override
            public TipoOperacion tipo() {
                return TipoOperacion.PROGRAMAR_CITA;
            }

            @Override
            public String ejecutar(Map<String, String> datos) {
                return "r".repeat(400);
            }
        }), reloj);

        assertEquals(ValidadorOperacionEnCurso.MAX_RESULTADO, otro.confirmar(USUARIO, o.id()).resultado().length());
    }

    @Test
    @DisplayName("CP-CU22-18 Si otro cambio se adelantó, se responde OPERACION_NO_EN_CURSO y no se pisa")
    void cambioSimultaneo() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        dao.actualizacionPerdida = true;

        assertEquals(CodigoError.OPERACION_NO_EN_CURSO, assertThrows(OperacionEnCursoException.class,
                () -> servicio.guardar(USUARIO, o.id(), "ALTA_PACIENTE", datos("dni", "1"))).codigo());
        assertEquals(CodigoError.OPERACION_NO_EN_CURSO, assertThrows(OperacionEnCursoException.class,
                () -> servicio.descartar(USUARIO, o.id())).codigo());
    }

    // ---- Descartar ----

    @Test
    @DisplayName("CP-CU22-19 Descartar deja la operación DESCARTADA sin ejecutar nada")
    void descartar() {
        OperacionEnCurso o = guardarAlta(USUARIO);

        OperacionEnCurso descartada = servicio.descartar(USUARIO, o.id());

        assertEquals(EstadoOperacion.DESCARTADA, descartada.estado());
        assertEquals("", descartada.resultado());
        assertEquals(0, altaPaciente.llamadas);
        assertTrue(servicio.listar(USUARIO, null).isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-20 Los datos guardados se conservan sin cambios entre guardar y recuperar, con saltos de línea")
    void datosMultilinea() {
        String citas = "15,2,2026-12-10T09:30,20\n16,,2026-12-10T10:00,";
        OperacionEnCurso o = servicio.guardar(USUARIO, null, "REPROGRAMAR_CITAS", datos("citas", citas));

        assertEquals(citas, servicio.recuperar(USUARIO, o.id()).valor("citas"));
        assertFalse(servicio.listar(USUARIO, "REPROGRAMAR_CITAS").isEmpty());
        assertNull(dao.filas.get(o.id()).datos().get("dni"));
    }

    @Test
    @DisplayName("CP-CU22-21 Falta el ejecutor de un tipo: se lanza un error de programación, no un código")
    void sinEjecutor() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, "REPROGRAMAR_CITAS", datos("citas", "15,2,,"));

        assertThrows(IllegalStateException.class, () -> servicio.confirmar(USUARIO, o.id()));
    }
}
