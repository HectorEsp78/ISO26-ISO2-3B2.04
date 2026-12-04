package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudesEnMemoria;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GestorSolicitudesClienteTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
    private static final String MEDICO = "medico1";
    private static final DatosSolicitud VALIDOS =
            new DatosSolicitud("12345678Z", 1, "Dolor torácico", "Descartar neumonía", Prioridad.URGENTE);

    private ServicioSolicitudesEnMemoria servicio;
    private GestorSolicitudesCliente gestor;
    private TipoPrueba tipo1;

    @BeforeEach
    void preparar() {
        servicio = new ServicioSolicitudesEnMemoria(RELOJ);
        gestor = new GestorSolicitudesCliente(servicio, MEDICO);
        tipo1 = servicio.listarTiposPruebaActivos().get(0);
    }

    private static void assertError(ResultadoSolicitudes<?> r, String campo, String mensajeContiene) {
        assertFalse(r.exito());
        assertEquals(campo, r.campoConError());
        assertTrue(r.mensaje().contains(mensajeContiene), r.mensaje());
        assertFalse(r.sinConexion());
    }

    private static void assertSinConexion(ResultadoSolicitudes<?> r, String mensajeContiene) {
        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertTrue(r.mensaje().contains(mensajeContiene), r.mensaje());
    }

    @Test
    void idMedico() {
        assertEquals(MEDICO, gestor.idMedico());
    }

    @Test
    void cargarTiposPrueba() {
        ResultadoSolicitudes<List<TipoPrueba>> r = gestor.cargarTiposPrueba();
        assertTrue(r.exito());
        assertEquals(5, r.valor().size());
        assertEquals("", r.mensaje());

        ServicioSolicitudes vacio = new ServicioSolicitudesEnMemoria(RELOJ) {
            @Override
            public List<TipoPrueba> listarTiposPruebaActivos() {
                return List.of();
            }
        };
        ResultadoSolicitudes<List<TipoPrueba>> sinTipos =
                new GestorSolicitudesCliente(vacio, MEDICO).cargarTiposPrueba();
        assertTrue(sinTipos.exito());
        assertEquals("No hay tipos de prueba activos en el catálogo.", sinTipos.mensaje());

        assertSinConexion(new GestorSolicitudesCliente(
                new ServicioQueFalla(CodigoError.SIN_CONEXION, null), MEDICO).cargarTiposPrueba(),
                "No hay conexión");
        assertError(new GestorSolicitudesCliente(
                new ServicioQueFalla(CodigoError.ERROR_INTERNO, null), MEDICO).cargarTiposPrueba(),
                null, "error en el servidor");
    }

    @Test
    void crearCorrecto() {
        ResultadoSolicitudes<Solicitud> r = gestor.crear(" 12345678z ", tipo1, " Dolor ",
                " Just ", Prioridad.URGENTE);
        assertTrue(r.exito());
        assertEquals(1, r.valor().id());
        assertEquals("12345678Z", r.valor().dniPaciente());
        assertEquals("Dolor", r.valor().indicacionClinica());
        assertEquals("Just", r.valor().justificacion());
        assertEquals(Prioridad.URGENTE, r.valor().prioridad());
        assertEquals("Solicitud registrada con el identificador 1.", r.mensaje());
        assertTrue(r.campo().isEmpty());
        assertEquals(r.valor(), gestor.obtener(1).valor());
    }

    @Test
    void crearConCadaPrioridad() {
        for (Prioridad prioridad : Prioridad.values()) {
            ResultadoSolicitudes<Solicitud> r = gestor.crear("12345678Z", tipo1, "Dolor", "Just",
                    prioridad);
            assertTrue(r.exito());
            assertEquals(prioridad, r.valor().prioridad());
        }
    }

    @Test
    void crearSinTipo() {
        assertError(gestor.crear("12345678Z", null, "Dolor", "Just", Prioridad.URGENTE),
                "idTipoPrueba", "Tipo de prueba");
    }

    @Test
    void crearConErroresDeValidacion() {
        assertError(gestor.crear("", tipo1, "Dolor", "Just", Prioridad.URGENTE), "dni", "DNI");
        assertError(gestor.crear("12345678A", tipo1, "Dolor", "Just", Prioridad.URGENTE),
                "dni", "DNI");
        assertError(gestor.crear("12345678Z", tipo1, " ", "Just", Prioridad.URGENTE),
                "indicacion", "Indicación");
        assertError(gestor.crear("12345678Z", tipo1, "x".repeat(501), "Just", Prioridad.URGENTE),
                "indicacion", "Indicación");
        assertError(gestor.crear("12345678Z", tipo1, "Dolor", "", Prioridad.URGENTE),
                "justificacion", "Justificación");
        assertError(gestor.crear("12345678Z", tipo1, "Dolor", "x".repeat(501), Prioridad.URGENTE),
                "justificacion", "Justificación");
        assertError(gestor.crear("12345678Z", tipo1, "Dolor", "Just", null), "prioridad", "Prioridad");
        assertError(gestor.crear("12345678Z", new TipoPrueba(-1, "x", 10), "Dolor", "Just",
                Prioridad.URGENTE), "idTipoPrueba", "Tipo de prueba");

        assertError(new GestorSolicitudesCliente(servicio, "").crear("12345678Z", tipo1, "Dolor",
                "Just", Prioridad.URGENTE), "idMedico", "Médico");
        assertError(new GestorSolicitudesCliente(servicio, "m".repeat(21)).crear("12345678Z", tipo1,
                "Dolor", "Just", Prioridad.URGENTE), "idMedico", "Médico");

        assertTrue(servicio.buscar(MEDICO, null).isEmpty());
    }

    @Test
    void crearErroresDelServicioConCampo() {
        assertError(gestor.crear("00000000T", tipo1, "Dolor", "Just", Prioridad.URGENTE),
                "dni", "No existe ningún paciente");
        assertError(gestor.crear("87654321X", tipo1, "Dolor", "Just", Prioridad.URGENTE),
                "dni", "dado de baja");

        servicio.anadirTipo(new TipoPrueba(6, "Inactiva", 10, "", false, false, false));
        assertError(gestor.crear("12345678Z", new TipoPrueba(6, "Inactiva", 10), "Dolor", "Just",
                Prioridad.URGENTE), "idTipoPrueba", "no está disponible");
        assertError(gestor.crear("12345678Z", new TipoPrueba(99, "No", 10), "Dolor", "Just",
                Prioridad.URGENTE), null, "No existe ese tipo de prueba");
    }

    @Test
    void crearErroresDelServicioSinCampo() {
        assertError(new GestorSolicitudesCliente(
                new ServicioQueFalla(CodigoError.SOLICITUD_NO_MODIFICABLE, null), MEDICO)
                .crear("12345678Z", tipo1, "Dolor", "Just", Prioridad.URGENTE),
                null, "ya no se puede modificar");
        assertError(new GestorSolicitudesCliente(
                new ServicioQueFalla(CodigoError.ERROR_INTERNO, null), MEDICO)
                .crear("12345678Z", tipo1, "Dolor", "Just", Prioridad.URGENTE),
                null, "error en el servidor");
    }

    @Test
    void crearSinConexion() {
        assertSinConexion(new GestorSolicitudesCliente(
                new ServicioQueFalla(CodigoError.SIN_CONEXION, null), MEDICO)
                .crear("12345678Z", tipo1, "Dolor", "Just", Prioridad.URGENTE),
                "No hay conexión");
    }

    @Test
    void obtener() {
        ResultadoSolicitudes<Solicitud> creada = gestor.crear("12345678Z", tipo1, "Dolor", "Just",
                Prioridad.URGENTE);
        ResultadoSolicitudes<Solicitud> r = gestor.obtener(creada.valor().id());
        assertTrue(r.exito());
        assertEquals(creada.valor(), r.valor());
        assertEquals("", r.mensaje());

        assertError(gestor.obtener(99), null, "No existe esa solicitud");
    }

    @Test
    void buscar() {
        gestor.crear("12345678Z", tipo1, "Dolor", "Just", Prioridad.URGENTE);
        gestor.crear("X1234567L", tipo1, "Dolor", "Just", Prioridad.PREFERENTE);
        servicio.crear("medico2", VALIDOS);

        ResultadoSolicitudes<List<Solicitud>> todas = gestor.buscar("", null, "", "");
        assertEquals(2, todas.valor().size());
        assertEquals("", todas.mensaje());
        assertEquals(1, gestor.buscar("12345678z", null, "", "").valor().size());
        assertEquals(2, gestor.buscar("", EstadoSolicitud.PENDIENTE_DE_CITAR, "", "")
                .valor().size());
        assertEquals("No hay solicitudes que cumplan los filtros.",
                gestor.buscar("", EstadoSolicitud.CITADA, "", "").mensaje());
        assertEquals(2, gestor.buscar("", null, "01/12/2026", "01/12/2026").valor().size());
        assertEquals(0, gestor.buscar("", null, "02/12/2026", "").valor().size());
        assertEquals(0, gestor.buscar("", null, "", "30/11/2026").valor().size());
    }

    @Test
    void buscarConFiltrosNoValidos() {
        GestorSolicitudesCliente sinServicio = new GestorSolicitudesCliente(new ServicioNuncaLlamado(),
                MEDICO);
        assertError(sinServicio.buscar("123", null, "", ""), "dni", "DNI/NIE no es válido");
        assertError(sinServicio.buscar("", null, "ayer", ""), "desde", "Desde");
        assertError(sinServicio.buscar("", null, "", "mañana"), "hasta", "Hasta");
        assertError(sinServicio.buscar("", null, "02/12/2026", "01/12/2026"), "hasta", "Hasta");
    }

    @Test
    void buscarYObtenerSinConexion() {
        assertSinConexion(new GestorSolicitudesCliente(
                new ServicioQueFalla(CodigoError.SIN_CONEXION, null), MEDICO)
                .buscar("", null, "", ""), "No hay conexión");
        assertSinConexion(new GestorSolicitudesCliente(
                new ServicioQueFalla(CodigoError.SIN_CONEXION, null), MEDICO).obtener(1),
                "No hay conexión");
    }

    @Test
    void resultadoSolicitudes() {
        ResultadoSolicitudes<String> ok = ResultadoSolicitudes.correcto("v", "m");
        assertTrue(ok.exito());
        assertEquals("v", ok.valor());
        assertEquals("m", ok.mensaje());
        assertTrue(ok.campo().isEmpty());
        assertFalse(ok.sinConexion());

        ResultadoSolicitudes<String> error = ResultadoSolicitudes.error("m", "dni");
        assertFalse(error.exito());
        assertNull(error.valor());
        assertEquals("dni", error.campo().orElseThrow());

        ResultadoSolicitudes<String> sin = ResultadoSolicitudes.sinConexion("m");
        assertFalse(sin.exito());
        assertTrue(sin.sinConexion());
        assertTrue(sin.campo().isEmpty());
    }

    private static final class ServicioQueFalla implements ServicioSolicitudes {

        private final CodigoError codigo;
        private final String detalle;

        private ServicioQueFalla(CodigoError codigo, String detalle) {
            this.codigo = codigo;
            this.detalle = detalle;
        }

        private ExcepcionServicioSolicitudes error() {
            return new ExcepcionServicioSolicitudes(codigo, detalle, null);
        }

        @Override
        public List<TipoPrueba> listarTiposPruebaActivos() {
            throw error();
        }

        @Override
        public Solicitud crear(String idMedico, DatosSolicitud datos) {
            throw error();
        }

        @Override
        public Solicitud obtener(String idMedico, long idSolicitud) {
            throw error();
        }

        @Override
        public List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro) {
            throw error();
        }
    }

    private static final class ServicioNuncaLlamado implements ServicioSolicitudes {

        @Override
        public List<TipoPrueba> listarTiposPruebaActivos() {
            throw new AssertionError("no debería llamarse al servicio");
        }

        @Override
        public Solicitud crear(String idMedico, DatosSolicitud datos) {
            throw new AssertionError("no debería llamarse al servicio");
        }

        @Override
        public Solicitud obtener(String idMedico, long idSolicitud) {
            throw new AssertionError("no debería llamarse al servicio");
        }

        @Override
        public List<Solicitud> buscar(String idMedico, FiltroSolicitudes filtro) {
            throw new AssertionError("no debería llamarse al servicio");
        }
    }
}
