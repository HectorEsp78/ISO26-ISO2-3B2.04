package es.uclm.esi.iso2.servidor.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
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
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas cruzadas de CU22 «Guardar estado de operaciones en curso» (DEC-052) sobre
 * {@link OperacionEnCursoService}. Hechas por Álvaro sobre el código de Alberto, con la skill
 * pruebas-cu. Usan el DAO en memoria de las pruebas del autor ({@link DaoEnMemoria}), un reloj que se
 * adelanta a mano y ejecutores propios que cuentan las llamadas (sin Mockito).
 */
class OperacionEnCursoServicePruebasCU22Test {

    private static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final String USUARIO = "recepcion1";
    private static final String OTRO = "recepcion2";
    private static final String ALTA = "ALTA_PACIENTE";
    private static final String CITA = "PROGRAMAR_CITA";
    private static final String LOTE = "REPROGRAMAR_CITAS";

    private DaoEnMemoria dao;
    private Reloj reloj;
    private Ejecutor alta;
    private Ejecutor cita;
    private Ejecutor lote;
    private OperacionEnCursoService servicio;

    /** Reloj que empieza en {@link #INICIO} y se adelanta a mano. */
    private static final class Reloj extends Clock {
        private Instant instante = INICIO.toInstant(ZoneOffset.UTC);

        void avanzar(Duration tiempo) {
            instante = instante.plus(tiempo);
        }

        LocalDateTime ahora() {
            return LocalDateTime.ofInstant(instante, ZoneOffset.UTC);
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

    /** Ejecutor que cuenta las llamadas, guarda lo que recibe y puede fallar o devolver otro texto. */
    private static final class Ejecutor implements EjecutorOperacion {
        private final TipoOperacion tipo;
        int llamadas;
        Map<String, String> recibido;
        String resultado;
        OperacionEnCursoException fallo;

        Ejecutor(TipoOperacion tipo) {
            this.tipo = tipo;
            this.resultado = "Hecho " + tipo;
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
            return resultado;
        }
    }

    @BeforeEach
    void preparar() {
        dao = new DaoEnMemoria();
        reloj = new Reloj();
        alta = new Ejecutor(TipoOperacion.ALTA_PACIENTE);
        cita = new Ejecutor(TipoOperacion.PROGRAMAR_CITA);
        lote = new Ejecutor(TipoOperacion.REPROGRAMAR_CITAS);
        servicio = new OperacionEnCursoService(dao, List.of(alta, cita, lote), reloj);
    }

    // ---- Auxiliares ----

    private static Map<String, String> datos(String... pares) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put(pares[i], pares[i + 1]);
        }
        return m;
    }

    private OperacionEnCurso guardarAlta(String usuario) {
        return servicio.guardar(usuario, null, ALTA, datos("dni", "12345678Z"));
    }

    private static void esperaError(Executable accion, CodigoError codigo, String detalle) {
        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class, accion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    private void esperaErrorSinGuardar(Executable accion, CodigoError codigo, String detalle) {
        esperaError(accion, codigo, detalle);
        assertTrue(dao.filas.isEmpty(), "no debe guardarse nada");
    }

    private static List<Long> ids(List<ResumenOperacion> lista) {
        return lista.stream().map(ResumenOperacion::id).toList();
    }

    // ---- 2.1 Casos válidos ----

    @Test
    @DisplayName("CP-CU22-101: guardar una operación nueva a medias la deja EN_CURSO 24 h y no ejecuta nada (RN-01)")
    void guardarNueva() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        assertTrue(o.id() > 0);
        assertEquals(USUARIO, o.idUsuario());
        assertEquals(TipoOperacion.ALTA_PACIENTE, o.tipo());
        assertEquals(EstadoOperacion.EN_CURSO, o.estado());
        assertEquals(Map.of("dni", "12345678Z"), o.datos());
        assertEquals(INICIO, o.creada());
        assertEquals(INICIO, o.actualizada());
        assertEquals(INICIO.plusHours(24), o.caduca());
        assertEquals(0, alta.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-102: usuario de 20 caracteres y los 5 datos de PROGRAMAR_CITA (AVL-V2, CEV-6, CEV-9)")
    void usuarioLimiteYTodosLosDatos() {
        Map<String, String> d = datos("dni", "12345678Z", "idTipoPrueba", "1", "idRecurso", "2",
                "inicio", "2026-12-11T09:30", "duracion", "20");
        OperacionEnCurso o = servicio.guardar("r".repeat(20), null, CITA, d);
        assertEquals(EstadoOperacion.EN_CURSO, o.estado());
        assertEquals(d, o.datos());
    }

    @Test
    @DisplayName("CP-CU22-103: usuario con espacios alrededor se guarda recortado (CEV-2, CEV-7)")
    void usuarioRecortado() {
        OperacionEnCurso o = servicio.guardar(" recepcion1 ", null, LOTE,
                datos("citas", "15,2,2026-12-11T09:30,20\n16,,2026-12-11T10:00,"));
        assertEquals(USUARIO, o.idUsuario());
        assertEquals(List.of(o.id()), ids(servicio.listar(USUARIO, null)));
    }

    @Test
    @DisplayName("CP-CU22-104: usuario de 1 carácter y datos con contenido incorrecto se guardan (AVL-V1, RN-03)")
    void contenidoNoSeValida() {
        OperacionEnCurso o = servicio.guardar("r", null, ALTA, datos("dni", "1234", "fechaNacimiento", "1800-01-01"));
        assertEquals("1234", o.valor("dni"));
        assertEquals("1800-01-01", o.valor("fechaNacimiento"));
    }

    @Test
    @DisplayName("CP-CU22-105: un dato vacío no se guarda (CEV-11)")
    void datoVacioNoSeGuarda() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, ALTA, datos("dni", "12345678Z", "nombre", "  "));
        assertEquals(Map.of("dni", "12345678Z"), o.datos());
    }

    @Test
    @DisplayName("CP-CU22-106: un dato de 2000 caracteres se guarda (AVL-V4)")
    void datoDe2000() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, ALTA, datos("direccion", "a".repeat(2000)));
        assertEquals(2000, o.valor("direccion").length());
    }

    @Test
    @DisplayName("CP-CU22-107: 4000 caracteres en total se guardan (AVL-V5)")
    void total4000() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, ALTA,
                datos("nombre", "a".repeat(2000), "apellidos", "b".repeat(2000)));
        assertEquals(2, o.datos().size());
    }

    @Test
    @DisplayName("CP-CU22-108: actualizar a las 23 h 59 min sustituye los datos y renueva la caducidad (RN-04, CA-02)")
    void actualizarRenuevaCaducidad() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, ALTA, datos("dni", "12345678Z", "telefono", "600123456"));
        reloj.avanzar(Duration.ofHours(23).plusMinutes(59));
        OperacionEnCurso nueva = servicio.guardar(USUARIO, o.id(), ALTA, datos("dni", "87654321X"));
        assertEquals(o.id(), nueva.id());
        assertEquals(Map.of("dni", "87654321X"), nueva.datos());
        assertEquals(reloj.ahora().plusHours(24), nueva.caduca());
        assertEquals(INICIO, nueva.creada());
        assertEquals(1, dao.filas.size());
        assertEquals(nueva, servicio.recuperar(USUARIO, o.id()));
    }

    @Test
    @DisplayName("CP-CU22-109: recuperar una operación propia en curso devuelve todos sus datos (CA-03)")
    void recuperarPropia() {
        Map<String, String> d = datos("dni", "12345678Z", "nombre", "Ana", "telefono", "600123456");
        OperacionEnCurso o = servicio.guardar(USUARIO, null, ALTA, d);
        assertEquals(d, servicio.recuperar(USUARIO, o.id()).datos());
    }

    @Test
    @DisplayName("CP-CU22-110: una operación CONFIRMADA hace más de 24 h se puede ver con su resultado (RN-09)")
    void recuperarConfirmadaAntigua() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        servicio.confirmar(USUARIO, o.id());
        reloj.avanzar(Duration.ofHours(25));
        OperacionEnCurso vista = servicio.recuperar(USUARIO, o.id());
        assertEquals(EstadoOperacion.CONFIRMADA, vista.estado());
        assertEquals("Hecho ALTA_PACIENTE", vista.resultado());
    }

    /** 3 propias en curso (a, b, c, de más antigua a más reciente) y 4 que no deben salir. */
    private long[] prepararLista() {
        guardarAlta(USUARIO); // caducará
        reloj.avanzar(Duration.ofHours(24));
        long a = guardarAlta(USUARIO).id();
        reloj.avanzar(Duration.ofMinutes(1));
        long b = servicio.guardar(USUARIO, null, CITA, datos("dni", "12345678Z")).id();
        reloj.avanzar(Duration.ofMinutes(1));
        long c = servicio.guardar(USUARIO, null, LOTE, datos("citas", "15,2,,")).id();
        reloj.avanzar(Duration.ofMinutes(1));
        servicio.confirmar(USUARIO, guardarAlta(USUARIO).id());
        servicio.descartar(USUARIO, servicio.guardar(USUARIO, null, CITA, datos("dni", "1")).id());
        servicio.guardar(OTRO, null, CITA, datos("dni", "2"));
        return new long[] {a, b, c};
    }

    @Test
    @DisplayName("CP-CU22-111: listar sin tipo da solo las propias en curso y sin caducar, de la más reciente a la más antigua")
    void listarTodas() {
        long[] p = prepararLista();
        assertEquals(List.of(p[2], p[1], p[0]), ids(servicio.listar(USUARIO, null)));
        assertEquals(List.of(p[2], p[1], p[0]), ids(servicio.listar(USUARIO, "")));
    }

    @Test
    @DisplayName("CP-CU22-112: listar con un tipo da solo las de ese tipo (CEV-16)")
    void listarPorTipo() {
        long[] p = prepararLista();
        assertEquals(List.of(p[1]), ids(servicio.listar(USUARIO, CITA)));
    }

    @Test
    @DisplayName("CP-CU22-113: confirmar llama 1 vez al ejecutor con los datos guardados y guarda su resultado (CA-05)")
    void confirmar() {
        OperacionEnCurso o = servicio.guardar(USUARIO, null, ALTA, datos("dni", "12345678Z", "nombre", "Ana"));
        OperacionEnCurso confirmada = servicio.confirmar(USUARIO, o.id());
        assertEquals(EstadoOperacion.CONFIRMADA, confirmada.estado());
        assertEquals("Hecho ALTA_PACIENTE", confirmada.resultado());
        assertEquals(1, alta.llamadas);
        assertEquals(o.datos(), alta.recibido);
        assertEquals(confirmada, servicio.recuperar(USUARIO, o.id()));
    }

    @Test
    @DisplayName("CP-CU22-114: el resultado se guarda hasta 255 caracteres; uno de 256 se recorta (AVL-V6, AVL-I6)")
    void resultadoRecortado() {
        alta.resultado = "x".repeat(255);
        assertEquals(255, servicio.confirmar(USUARIO, guardarAlta(USUARIO).id()).resultado().length());
        String largo = "y".repeat(255) + "z";
        alta.resultado = largo;
        assertEquals(largo.substring(0, 255), servicio.confirmar(USUARIO, guardarAlta(USUARIO).id()).resultado());
    }

    @Test
    @DisplayName("CP-CU22-115: descartar la deja DESCARTADA y ya no sale en la lista (CA-10)")
    void descartar() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        assertEquals(EstadoOperacion.DESCARTADA, servicio.descartar(USUARIO, o.id()).estado());
        assertTrue(servicio.listar(USUARIO, null).isEmpty());
        assertEquals(0, alta.llamadas);
    }

    // ---- 2.2 Casos inválidos (guardar) ----

    @Test
    @DisplayName("CP-CU22-123: usuario nulo → CAMPO_OBLIGATORIO en idUsuario (CEI-1)")
    void usuarioNulo() {
        esperaErrorSinGuardar(() -> guardarAlta(null), CodigoError.CAMPO_OBLIGATORIO, "idUsuario");
    }

    @Test
    @DisplayName("CP-CU22-124: usuario solo con espacios → CAMPO_OBLIGATORIO en idUsuario (CEI-2)")
    void usuarioEnBlanco() {
        esperaErrorSinGuardar(() -> guardarAlta("   "), CodigoError.CAMPO_OBLIGATORIO, "idUsuario");
    }

    @Test
    @DisplayName("CP-CU22-125: usuario de 21 caracteres → CAMPO_NO_VALIDO en idUsuario (AVL-I1)")
    void usuarioLargo() {
        esperaErrorSinGuardar(() -> guardarAlta("r".repeat(21)), CodigoError.CAMPO_NO_VALIDO, "idUsuario");
    }

    @Test
    @DisplayName("CP-CU22-126: tipo vacío → CAMPO_OBLIGATORIO en tipo (CEI-7)")
    void tipoVacio() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, "", datos("dni", "1")),
                CodigoError.CAMPO_OBLIGATORIO, "tipo");
    }

    @Test
    @DisplayName("CP-CU22-127: tipo que no existe (ALTA) → CAMPO_NO_VALIDO en tipo (CEI-8)")
    void tipoInexistente() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, "ALTA", datos("dni", "1")),
                CodigoError.CAMPO_NO_VALIDO, "tipo");
    }

    @Test
    @DisplayName("CP-CU22-128: tipo en minúsculas → CAMPO_NO_VALIDO en tipo (CEI-9)")
    void tipoMinusculas() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, "alta_paciente", datos("dni", "1")),
                CodigoError.CAMPO_NO_VALIDO, "tipo");
    }

    @Test
    @DisplayName("CP-CU22-129: sin datos → CAMPO_OBLIGATORIO en datos (CEI-11, FA-01)")
    void sinDatos() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, ALTA, Map.of()),
                CodigoError.CAMPO_OBLIGATORIO, "datos");
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, ALTA, null),
                CodigoError.CAMPO_OBLIGATORIO, "datos");
    }

    @Test
    @DisplayName("CP-CU22-130: todos los datos vacíos → CAMPO_OBLIGATORIO en datos (CEI-12, FA-01)")
    void datosTodosVacios() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, ALTA, datos("dni", "", "nombre", "  ")),
                CodigoError.CAMPO_OBLIGATORIO, "datos");
    }

    @Test
    @DisplayName("CP-CU22-131: un dato que no es del tipo → CAMPO_NO_VALIDO con su nombre (CEI-13, FA-01)")
    void datoDeOtroTipo() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, ALTA, datos("dni", "1", "citas", "15,2,,")),
                CodigoError.CAMPO_NO_VALIDO, "citas");
    }

    @Test
    @DisplayName("CP-CU22-132: un dato de 2001 caracteres → CAMPO_NO_VALIDO con su nombre (AVL-I3)")
    void datoDe2001() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, ALTA, datos("direccion", "a".repeat(2001))),
                CodigoError.CAMPO_NO_VALIDO, "direccion");
    }

    @Test
    @DisplayName("CP-CU22-133: 4001 caracteres en total → CAMPO_NO_VALIDO en datos (AVL-I4)")
    void total4001() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, null, ALTA,
                datos("nombre", "a".repeat(2000), "apellidos", "b".repeat(2000), "dni", "1")),
                CodigoError.CAMPO_NO_VALIDO, "datos");
    }

    // ---- 2.2 Casos inválidos (actualizar, recuperar, listar) ----

    @Test
    @DisplayName("CP-CU22-135: actualizar una operación que no existe → OPERACION_NO_ENCONTRADA (CEI-3, FA-02)")
    void actualizarInexistente() {
        esperaErrorSinGuardar(() -> servicio.guardar(USUARIO, 999L, ALTA, datos("dni", "1")),
                CodigoError.OPERACION_NO_ENCONTRADA, null);
    }

    @Test
    @DisplayName("CP-CU22-136: actualizar la de otro usuario → OPERACION_NO_ENCONTRADA y no cambia nada (RN-02)")
    void actualizarAjena() {
        OperacionEnCurso ajena = guardarAlta(OTRO);
        esperaError(() -> servicio.guardar(USUARIO, ajena.id(), ALTA, datos("dni", "87654321X")),
                CodigoError.OPERACION_NO_ENCONTRADA, null);
        assertEquals(ajena, servicio.recuperar(OTRO, ajena.id()));
    }

    @Test
    @DisplayName("CP-CU22-137: actualizar a las 24 h justas → OPERACION_CADUCADA (AVL-I2, FA-03)")
    void actualizarCaducada() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        reloj.avanzar(Duration.ofHours(24));
        esperaError(() -> servicio.guardar(USUARIO, o.id(), ALTA, datos("dni", "1")),
                CodigoError.OPERACION_CADUCADA, null);
    }

    @Test
    @DisplayName("CP-CU22-138: actualizar una CONFIRMADA → OPERACION_NO_EN_CURSO (CEI-5, FA-04)")
    void actualizarConfirmada() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        servicio.confirmar(USUARIO, o.id());
        esperaError(() -> servicio.guardar(USUARIO, o.id(), ALTA, datos("dni", "1")),
                CodigoError.OPERACION_NO_EN_CURSO, null);
    }

    @Test
    @DisplayName("CP-CU22-139: actualizar cambiando el tipo → CAMPO_NO_VALIDO en tipo (CEI-10, RN-08)")
    void actualizarCambiandoTipo() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        esperaError(() -> servicio.guardar(USUARIO, o.id(), CITA, datos("dni", "12345678Z")),
                CodigoError.CAMPO_NO_VALIDO, "tipo");
        assertEquals(TipoOperacion.ALTA_PACIENTE, servicio.recuperar(USUARIO, o.id()).tipo());
    }

    @Test
    @DisplayName("CP-CU22-140: recuperar a las 24 h justas → OPERACION_CADUCADA (AVL-I2, RN-04)")
    void recuperarCaducada() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        reloj.avanzar(Duration.ofHours(24));
        esperaError(() -> servicio.recuperar(USUARIO, o.id()), CodigoError.OPERACION_CADUCADA, null);
    }

    @Test
    @DisplayName("CP-CU22-141: recuperar la de otro usuario o una que no existe da el mismo error (RN-02)")
    void recuperarAjenaOInexistente() {
        OperacionEnCurso ajena = guardarAlta(OTRO);
        esperaError(() -> servicio.recuperar(USUARIO, ajena.id()), CodigoError.OPERACION_NO_ENCONTRADA, null);
        esperaError(() -> servicio.recuperar(USUARIO, 999), CodigoError.OPERACION_NO_ENCONTRADA, null);
    }

    @Test
    @DisplayName("CP-CU22-142: listar con un tipo que no existe → CAMPO_NO_VALIDO en tipo (CEI-8)")
    void listarTipoInexistente() {
        esperaError(() -> servicio.listar(USUARIO, "ALTA"), CodigoError.CAMPO_NO_VALIDO, "tipo");
    }

    // ---- 2.2 Casos inválidos (confirmar y descartar) ----

    @Test
    @DisplayName("CP-CU22-143: si la operación real falla, se devuelve su error y sigue EN_CURSO igual (FA-05, RN-06)")
    void confirmarFalla() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        alta.fallo = new OperacionEnCursoException(CodigoError.DNI_DUPLICADO, "dni");
        reloj.avanzar(Duration.ofHours(1));
        esperaError(() -> servicio.confirmar(USUARIO, o.id()), CodigoError.DNI_DUPLICADO, "dni");
        assertEquals(o, servicio.recuperar(USUARIO, o.id()));
    }

    @Test
    @DisplayName("CP-CU22-144: confirmar dos veces → la segunda OPERACION_NO_EN_CURSO y el ejecutor solo se llamó 1 vez (CA-07)")
    void confirmarDosVeces() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        servicio.confirmar(USUARIO, o.id());
        esperaError(() -> servicio.confirmar(USUARIO, o.id()), CodigoError.OPERACION_NO_EN_CURSO, null);
        assertEquals(1, alta.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-145: confirmar a las 24 h justas → OPERACION_CADUCADA y no se ejecuta (CA-08)")
    void confirmarCaducada() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        reloj.avanzar(Duration.ofHours(24));
        esperaError(() -> servicio.confirmar(USUARIO, o.id()), CodigoError.OPERACION_CADUCADA, null);
        assertEquals(0, alta.llamadas);
    }

    @Test
    @DisplayName("CP-CU22-146: confirmar la de otro usuario → OPERACION_NO_ENCONTRADA y no se ejecuta (CA-09)")
    void confirmarAjena() {
        OperacionEnCurso ajena = guardarAlta(OTRO);
        esperaError(() -> servicio.confirmar(USUARIO, ajena.id()), CodigoError.OPERACION_NO_ENCONTRADA, null);
        assertEquals(0, alta.llamadas);
        assertEquals(EstadoOperacion.EN_CURSO, servicio.recuperar(OTRO, ajena.id()).estado());
    }

    @Test
    @DisplayName("CP-CU22-147: si otra petición se adelanta al guardar el cambio → OPERACION_NO_EN_CURSO (FA-08)")
    void confirmarConCambioSimultaneo() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        dao.actualizacionPerdida = true;
        esperaError(() -> servicio.confirmar(USUARIO, o.id()), CodigoError.OPERACION_NO_EN_CURSO, null);
        esperaError(() -> servicio.descartar(USUARIO, o.id()), CodigoError.OPERACION_NO_EN_CURSO, null);
    }

    @Test
    @DisplayName("CP-CU22-148: descartar una ya DESCARTADA → OPERACION_NO_EN_CURSO (CEI-6, RN-05)")
    void descartarDosVeces() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        servicio.descartar(USUARIO, o.id());
        esperaError(() -> servicio.descartar(USUARIO, o.id()), CodigoError.OPERACION_NO_EN_CURSO, null);
    }

    @Test
    @DisplayName("CP-CU22-149: confirmar una DESCARTADA → OPERACION_NO_EN_CURSO y no se ejecuta (CA-10)")
    void confirmarDescartada() {
        OperacionEnCurso o = guardarAlta(USUARIO);
        servicio.descartar(USUARIO, o.id());
        esperaError(() -> servicio.confirmar(USUARIO, o.id()), CodigoError.OPERACION_NO_EN_CURSO, null);
        assertEquals(0, alta.llamadas);
        assertNull(alta.recibido);
    }
}
