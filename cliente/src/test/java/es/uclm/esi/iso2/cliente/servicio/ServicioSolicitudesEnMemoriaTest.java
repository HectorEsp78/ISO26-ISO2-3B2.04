package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServicioSolicitudesEnMemoriaTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final Clock RELOJ = Clock.fixed(AHORA.atZone(ZONA).toInstant(), ZONA);
    private static final String MEDICO = "medico1";
    private static final DatosSolicitud VALIDOS =
            new DatosSolicitud("12345678Z", 1, "Dolor torácico", "Descartar neumonía", Prioridad.URGENTE);

    private ServicioSolicitudesEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = new ServicioSolicitudesEnMemoria(RELOJ);
    }

    private static void assertCodigo(CodigoError codigo, String detalle, Runnable accion) {
        ExcepcionServicioSolicitudes e = assertThrows(ExcepcionServicioSolicitudes.class, accion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    private static List<Integer> ids(List<TipoPrueba> tipos) {
        return tipos.stream().map(TipoPrueba::id).toList();
    }

    @Test
    void listarTiposActivosOrdenadosYExcluyeInactivos() {
        servicio.anadirTipo(new TipoPrueba(7, "Nueva", 10));
        servicio.anadirTipo(new TipoPrueba(6, "Inactiva", 10, "", false, false, false));
        assertEquals(List.of(1, 2, 3, 4, 5, 7), ids(servicio.listarTiposPruebaActivos()));
    }

    @Test
    void crearValidoNormalizaYAsignaDatosDelServidor() {
        Solicitud s = servicio.crear(MEDICO,
                new DatosSolicitud(" 12345678z ", 1, " Dolor torácico ", " Justificación ",
                        Prioridad.URGENTE));
        assertEquals(1, s.id());
        assertEquals("12345678Z", s.dniPaciente());
        assertEquals(MEDICO, s.idMedico());
        assertEquals(1, s.idTipoPrueba());
        assertEquals("Dolor torácico", s.indicacionClinica());
        assertEquals("Justificación", s.justificacion());
        assertEquals(Prioridad.URGENTE, s.prioridad());
        assertEquals(AHORA, s.fechaSolicitud());
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, s.estado());
        assertNull(s.idCita());
        assertEquals(s, servicio.obtener(MEDICO, 1));
        assertEquals(2, servicio.crear(MEDICO, VALIDOS).id());
    }

    @Test
    void crearConCadaPrioridad() {
        for (Prioridad prioridad : Prioridad.values()) {
            Solicitud s = servicio.crear(MEDICO,
                    new DatosSolicitud("12345678Z", 1, "Dolor", "Just", prioridad));
            assertEquals(prioridad, s.prioridad());
        }
    }

    @Test
    void crearConErroresDeValidacion() {
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "dni",
                () -> servicio.crear(MEDICO, new DatosSolicitud("", 1, "x", "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "dni",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678A", 1, "x", "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.crear(" ", VALIDOS));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "idMedico",
                () -> servicio.crear("m".repeat(21), VALIDOS));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 0, "x", "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "idTipoPrueba",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", -1, "x", "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "indicacion",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 1, " ", "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "indicacion",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 1, "x".repeat(501), "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "justificacion",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 1, "x", "", Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "justificacion",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 1, "x", "y".repeat(501), Prioridad.URGENTE)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "prioridad",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 1, "x", "y", null)));
        assertTrue(servicio.buscar(MEDICO, null).isEmpty());
    }

    @Test
    void crearCompruebaPacienteYTipo() {
        assertCodigo(CodigoError.PACIENTE_NO_ENCONTRADO, "dni",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("00000000T", 1, "x", "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.PACIENTE_DE_BAJA, "dni",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("87654321X", 1, "x", "y", Prioridad.URGENTE)));
        assertCodigo(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null,
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 99, "x", "y", Prioridad.URGENTE)));
        servicio.anadirTipo(new TipoPrueba(6, "Inactiva", 10, "", false, false, false));
        assertCodigo(CodigoError.TIPO_PRUEBA_INACTIVO, "idTipoPrueba",
                () -> servicio.crear(MEDICO,
                        new DatosSolicitud("12345678Z", 6, "x", "y", Prioridad.URGENTE)));
    }

    @Test
    void obtenerInexistente() {
        assertCodigo(CodigoError.SOLICITUD_NO_ENCONTRADA, null, () -> servicio.obtener(MEDICO, 99));
    }

    @Test
    void buscarPorMedicoDniEstadoYFechas() {
        Solicitud a = servicio.crear(MEDICO, VALIDOS);
        Solicitud b = servicio.crear("medico2",
                new DatosSolicitud("X1234567L", 2, "Dolor", "Just", Prioridad.PREFERENTE));
        LocalDate hoy = AHORA.toLocalDate();

        assertEquals(List.of(a), servicio.buscar(MEDICO, null));
        assertEquals(List.of(b), servicio.buscar("medico2", null));
        assertEquals(1, servicio.buscar(MEDICO,
                new FiltroSolicitudes("12345678z", null, null, null)).size());
        assertEquals(1, servicio.buscar(MEDICO,
                new FiltroSolicitudes(null, EstadoSolicitud.PENDIENTE_DE_CITAR, null, null)).size());
        assertTrue(servicio.buscar(MEDICO,
                new FiltroSolicitudes(null, EstadoSolicitud.CITADA, null, null)).isEmpty());
        assertEquals(1, servicio.buscar(MEDICO, new FiltroSolicitudes(null, null, hoy, hoy)).size());
        assertTrue(servicio.buscar(MEDICO,
                new FiltroSolicitudes(null, null, hoy.plusDays(1), null)).isEmpty());
        assertTrue(servicio.buscar(MEDICO,
                new FiltroSolicitudes(null, null, null, hoy.minusDays(1))).isEmpty());

        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico", () -> servicio.buscar(" ", null));
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "hasta",
                () -> servicio.buscar(MEDICO,
                        new FiltroSolicitudes(null, null, hoy, hoy.minusDays(1))));
    }

    @Test
    void conDatosDeEjemploTieneDosSolicitudesDelMedico() {
        ServicioSolicitudesEnMemoria ejemplo = ServicioSolicitudesEnMemoria.conDatosDeEjemplo(MEDICO);
        assertEquals(5, ejemplo.listarTiposPruebaActivos().size());
        assertEquals(List.of(1L, 2L),
                ejemplo.buscar(MEDICO, null).stream().map(Solicitud::id).toList());
        assertTrue(ejemplo.buscar("otro", null).isEmpty());
    }

    @Test
    void anadirPacienteYPermiteCrear() {
        servicio.anadirPaciente(" 00000000t ", EstadoPaciente.ACTIVO);
        assertTrue(servicio.crear(MEDICO,
                new DatosSolicitud("00000000T", 1, "x", "y", Prioridad.URGENTE)).id() > 0);
    }
}
