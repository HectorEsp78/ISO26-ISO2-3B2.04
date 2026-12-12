package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del servicio simulado de CU22: aplica las mismas reglas de forma, usuario y caducidad (CP-CU22-nn). */
class ServicioOperacionesEnMemoriaTest {

    private static final String U = "recepcion1";

    /** Reloj que se adelanta a mano. */
    private static final class RelojAjustable extends Clock {
        private Instant instante = Instant.parse("2026-12-10T10:00:00Z");

        void avanzar(Duration d) {
            instante = instante.plus(d);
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

    private RelojAjustable reloj;
    private ServicioOperacionesEnMemoria servicio;

    @BeforeEach
    void preparar() {
        reloj = new RelojAjustable();
        servicio = new ServicioOperacionesEnMemoria(reloj);
    }

    private static CodigoError codigo(Runnable accion) {
        return assertThrows(ExcepcionServicioOperaciones.class, accion::run).codigo();
    }

    @Test
    @DisplayName("CP-CU22-67: guardar crea y volver a guardar actualiza y renueva la caducidad")
    void guardarYActualizar() {
        OperacionEnCurso a = servicio.guardar(U, null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", " 1 "));
        reloj.avanzar(Duration.ofHours(10));
        OperacionEnCurso b = servicio.guardar(U, a.id(), TipoOperacion.ALTA_PACIENTE, Map.of("nombre", "Ana"));

        assertEquals(Map.of("dni", "1"), a.datos());
        assertEquals(a.id(), b.id());
        assertEquals(Map.of("nombre", "Ana"), b.datos());
        assertEquals(b.actualizada().plusHours(24), b.caduca());
        assertEquals(1, servicio.listar(U, null).size());
    }

    @Test
    @DisplayName("CP-CU22-68: rechaza usuario vacío, datos vacíos, dato ajeno y cambio de tipo")
    void rechazaForma() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO,
                codigo(() -> servicio.guardar(" ", null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"))));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO,
                codigo(() -> servicio.guardar(U, null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", " "))));
        assertEquals(CodigoError.CAMPO_NO_VALIDO,
                codigo(() -> servicio.guardar(U, null, TipoOperacion.ALTA_PACIENTE, Map.of("inicio", "x"))));
        OperacionEnCurso a = servicio.guardar(U, null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"));
        assertEquals(CodigoError.CAMPO_NO_VALIDO,
                codigo(() -> servicio.guardar(U, a.id(), TipoOperacion.PROGRAMAR_CITA, Map.of("dni", "1"))));
    }

    @Test
    @DisplayName("CP-CU22-69: cada usuario ve solo lo suyo; lo ajeno es OPERACION_NO_ENCONTRADA")
    void usuarioPropio() {
        OperacionEnCurso a = servicio.guardar("otro", null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"));

        assertTrue(servicio.listar(U, null).isEmpty());
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, codigo(() -> servicio.recuperar(U, a.id())));
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, codigo(() -> servicio.confirmar(U, a.id())));
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, codigo(() -> servicio.descartar(U, a.id())));
        assertEquals(CodigoError.OPERACION_NO_ENCONTRADA, codigo(() -> servicio.recuperar(U, 99)));
    }

    @Test
    @DisplayName("CP-CU22-70: a las 24 horas caduca; antes de eso sigue disponible")
    void caduca() {
        OperacionEnCurso a = servicio.guardar(U, null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"));

        reloj.avanzar(Duration.ofHours(24).minusSeconds(1));
        assertEquals(1, servicio.listar(U, null).size());
        reloj.avanzar(Duration.ofSeconds(1));
        assertTrue(servicio.listar(U, null).isEmpty());
        assertEquals(CodigoError.OPERACION_CADUCADA, codigo(() -> servicio.recuperar(U, a.id())));
        assertEquals(CodigoError.OPERACION_CADUCADA, codigo(() -> servicio.confirmar(U, a.id())));
        assertEquals(CodigoError.OPERACION_CADUCADA, codigo(() -> servicio.descartar(U, a.id())));
        assertEquals(CodigoError.OPERACION_CADUCADA,
                codigo(() -> servicio.guardar(U, a.id(), TipoOperacion.ALTA_PACIENTE, Map.of("dni", "2"))));
    }

    @Test
    @DisplayName("CP-CU22-71: confirmar sin los datos imprescindibles da CAMPO_OBLIGATORIO y deja la operación en curso")
    void confirmarIncompleta() {
        OperacionEnCurso a = servicio.guardar(U, null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "12345678Z"));

        ExcepcionServicioOperaciones e = assertThrows(ExcepcionServicioOperaciones.class,
                () -> servicio.confirmar(U, a.id()));

        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals("tarjetaSanitaria", e.detalle());
        assertEquals(EstadoOperacion.EN_CURSO, servicio.recuperar(U, a.id()).estado());
    }

    @Test
    @DisplayName("CP-CU22-72: confirmar completa deja CONFIRMADA y ya no se puede cambiar ni descartar")
    void confirmarCompleta() {
        OperacionEnCurso a = servicio.guardar(U, null, TipoOperacion.PROGRAMAR_CITA, Map.of("dni", "12345678Z",
                "idTipoPrueba", "1", "idRecurso", "1", "inicio", "2026-12-11T09:00"));

        OperacionEnCurso c = servicio.confirmar(U, a.id());

        assertEquals(EstadoOperacion.CONFIRMADA, c.estado());
        assertFalse(c.resultado().isEmpty());
        assertTrue(servicio.listar(U, null).isEmpty());
        assertEquals(CodigoError.OPERACION_NO_EN_CURSO, codigo(() -> servicio.descartar(U, a.id())));
        assertEquals(CodigoError.OPERACION_NO_EN_CURSO, codigo(() -> servicio.confirmar(U, a.id())));
        assertEquals(EstadoOperacion.CONFIRMADA, servicio.recuperar(U, a.id()).estado());
    }

    @Test
    @DisplayName("CP-CU22-73: descartar deja DESCARTADA y filtra el listado por tipo")
    void descartarYFiltrar() {
        OperacionEnCurso alta = servicio.guardar(U, null, TipoOperacion.ALTA_PACIENTE, Map.of("dni", "1"));
        servicio.guardar(U, null, TipoOperacion.REPROGRAMAR_CITAS, Map.of("citas", "15,2,,"));

        assertEquals(1, servicio.listar(U, TipoOperacion.ALTA_PACIENTE).size());
        assertEquals(EstadoOperacion.DESCARTADA, servicio.descartar(U, alta.id()).estado());
        assertEquals(0, servicio.listar(U, TipoOperacion.ALTA_PACIENTE).size());
        assertEquals(1, servicio.listar(U, null).size());
    }

    @Test
    @DisplayName("CP-CU22-74: los datos de ejemplo traen dos operaciones del usuario de ejemplo")
    void datosDeEjemplo() {
        ServicioOperacionesEnMemoria ejemplo = ServicioOperacionesEnMemoria.conDatosDeEjemplo();

        assertEquals(2, ejemplo.listar(ServicioOperacionesEnMemoria.USUARIO_EJEMPLO, null).size());
        assertTrue(ejemplo.listar("nadie", null).isEmpty());
    }
}
