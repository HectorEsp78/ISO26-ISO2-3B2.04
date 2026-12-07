package es.uclm.esi.iso2.servidor.solicitudes;

import static es.uclm.esi.iso2.servidor.solicitudes.PacientesSolicitudes.ACTIVO;
import static es.uclm.esi.iso2.servidor.solicitudes.PacientesSolicitudes.DE_BAJA;
import static es.uclm.esi.iso2.servidor.solicitudes.PacientesSolicitudes.NO_EXISTE;
import static es.uclm.esi.iso2.servidor.solicitudes.PacientesSolicitudes.OTRO_ACTIVO;
import static es.uclm.esi.iso2.servidor.solicitudes.PacientesSolicitudes.RECHAZADO;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas de {@link SolicitudService} sobre H2 y con el paciente simulado. «Ahora» es el
 * 26/11/2026 a las 10:00.
 */
class SolicitudServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 26, 10, 0);
    private static final String MEDICO = "dr.garcia";

    private FabricaConexiones conexiones;
    private SolicitudDAO dao;
    private CatalogoPruebas catalogo;
    private SolicitudService servicio;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosSolicitudes.nueva();
        dao = new SolicitudDAO(conexiones);
        catalogo = new CatalogoPruebas(new CatalogoPruebasDAO(conexiones));
        servicio = servicioEn(AHORA);
    }

    private SolicitudService servicioEn(LocalDateTime momento) {
        Clock reloj = Clock.fixed(momento.atZone(ZONA).toInstant(), ZONA);
        return new SolicitudService(dao, new PacientesSolicitudes(), catalogo, reloj);
    }

    private Solicitud crear(String dni, int tipo, String indicacion, String justificacion,
            Prioridad prioridad) {
        return servicio.crearSolicitud(MEDICO,
                new DatosSolicitud(dni, tipo, indicacion, justificacion, prioridad));
    }

    private Solicitud crearEn(LocalDateTime momento, String dni, int tipo, String indicacion,
            String justificacion, Prioridad prioridad) {
        return servicioEn(momento).crearSolicitud(MEDICO,
                new DatosSolicitud(dni, tipo, indicacion, justificacion, prioridad));
    }

    private static void error(CodigoError codigo, String detalle, Executable operacion) {
        SolicitudException e = assertThrows(SolicitudException.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    @Test
    void crearNormalizaYAsignaFechaYEstado() {
        Solicitud s = servicio.crearSolicitud("  " + MEDICO + "  ",
                new DatosSolicitud(" 12345678z ", 1, "  Dolor torácico  ",
                        "  Descartar neumonía  ", Prioridad.URGENTE));

        assertAll(
                () -> assertTrue(s.id() > 0),
                () -> assertEquals(ACTIVO, s.dniPaciente()),
                () -> assertEquals(MEDICO, s.idMedico()),
                () -> assertEquals("Dolor torácico", s.indicacionClinica()),
                () -> assertEquals("Descartar neumonía", s.justificacion()),
                () -> assertEquals(Prioridad.URGENTE, s.prioridad()),
                () -> assertEquals(AHORA, s.fechaSolicitud()),
                () -> assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, s.estado()),
                () -> assertNull(s.idCita()));
    }

    @Test
    void crearValidaLosCampos() {
        assertAll(
                () -> error(CodigoError.CAMPO_OBLIGATORIO, "dni",
                        () -> crear("", 1, "Indicación", "Justificación", Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_NO_VALIDO, "dni",
                        () -> crear("12345678A", 1, "Indicación", "Justificación", Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                        () -> servicio.crearSolicitud(" ", new DatosSolicitud(ACTIVO, 1, "Indicación",
                                "Justificación", Prioridad.URGENTE))),
                () -> error(CodigoError.CAMPO_NO_VALIDO, "idMedico",
                        () -> servicio.crearSolicitud("m".repeat(21), new DatosSolicitud(ACTIVO, 1,
                                "Indicación", "Justificación", Prioridad.URGENTE))),
                () -> error(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba",
                        () -> crear(ACTIVO, 0, "Indicación", "Justificación", Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_NO_VALIDO, "idTipoPrueba",
                        () -> crear(ACTIVO, -1, "Indicación", "Justificación", Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_OBLIGATORIO, "indicacion",
                        () -> crear(ACTIVO, 1, "", "Justificación", Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_NO_VALIDO, "indicacion",
                        () -> crear(ACTIVO, 1, "x".repeat(501), "Justificación", Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_OBLIGATORIO, "justificacion",
                        () -> crear(ACTIVO, 1, "Indicación", "", Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_NO_VALIDO, "justificacion",
                        () -> crear(ACTIVO, 1, "Indicación", "x".repeat(501), Prioridad.URGENTE)),
                () -> error(CodigoError.CAMPO_OBLIGATORIO, "prioridad",
                        () -> crear(ACTIVO, 1, "Indicación", "Justificación", null)));
    }

    @Test
    void crearPacienteNoEncontrado() {
        error(CodigoError.PACIENTE_NO_ENCONTRADO, null,
                () -> crear(NO_EXISTE, 1, "Indicación", "Justificación", Prioridad.URGENTE));
    }

    @Test
    void crearPacienteDeBaja() {
        error(CodigoError.PACIENTE_DE_BAJA, "dni",
                () -> crear(DE_BAJA, 1, "Indicación", "Justificación", Prioridad.URGENTE));
    }

    @Test
    void crearPacienteRechazadoPorElServicioDePacientes() {
        error(CodigoError.CAMPO_NO_VALIDO, "dni",
                () -> crear(RECHAZADO, 1, "Indicación", "Justificación", Prioridad.URGENTE));
    }

    @Test
    void crearTipoNoEncontrado() {
        error(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null,
                () -> crear(ACTIVO, 999, "Indicación", "Justificación", Prioridad.URGENTE));
    }

    @Test
    void crearTipoInactivo() throws SQLException {
        desactivar(5);

        error(CodigoError.TIPO_PRUEBA_INACTIVO, "idTipoPrueba",
                () -> crear(ACTIVO, 5, "Indicación", "Justificación", Prioridad.URGENTE));
    }

    @Test
    void obtenerSolicitudInexistente() {
        error(CodigoError.SOLICITUD_NO_ENCONTRADA, null, () -> servicio.obtenerSolicitud(999));
    }

    @Test
    void buscarValidaElMedico() {
        assertAll(
                () -> error(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                        () -> servicio.buscarSolicitudes(" ", FiltroSolicitudes.SIN_FILTROS)),
                () -> error(CodigoError.CAMPO_NO_VALIDO, "idMedico",
                        () -> servicio.buscarSolicitudes("m".repeat(21), FiltroSolicitudes.SIN_FILTROS)));
    }

    @Test
    void buscarConRangoInvertido() {
        FiltroSolicitudes filtro = new FiltroSolicitudes(null, null, LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 1));

        error(CodigoError.CAMPO_NO_VALIDO, "hasta", () -> servicio.buscarSolicitudes(MEDICO, filtro));
    }

    @Test
    void buscarFiltraYOrdena() {
        Solicitud s1 = crearEn(AHORA, ACTIVO, 1, "Indicación", "Justificación", Prioridad.URGENTE);
        Solicitud s2 = crearEn(AHORA.plusHours(1), OTRO_ACTIVO, 2, "Indicación", "Justificación",
                Prioridad.PREFERENTE);
        Solicitud s3 = crearEn(AHORA.plusHours(2), ACTIVO, 3, "Indicación", "Justificación",
                Prioridad.ORDINARIO);
        Solicitud s2Citada = servicio.asignarCita(s2.id(), 10);

        assertEquals(List.of(s1, s2Citada, s3), servicio.buscarSolicitudes(MEDICO, null));
        assertEquals(List.of(s1, s3), servicio.buscarSolicitudes(MEDICO,
                new FiltroSolicitudes(ACTIVO, null, null, null)));
        assertEquals(List.of(s1, s3), servicio.buscarSolicitudes(MEDICO,
                new FiltroSolicitudes("", EstadoSolicitud.PENDIENTE_DE_CITAR, null, null)));
        assertEquals(List.of(s2Citada), servicio.buscarSolicitudes(MEDICO,
                new FiltroSolicitudes(null, EstadoSolicitud.CITADA, null, null)));
        assertEquals(List.of(s1, s2Citada, s3), servicio.buscarSolicitudes(MEDICO,
                new FiltroSolicitudes(null, null, AHORA.toLocalDate(), AHORA.toLocalDate())));
        assertTrue(servicio.buscarSolicitudes(MEDICO, new FiltroSolicitudes(null, null,
                AHORA.toLocalDate().plusDays(1), null)).isEmpty());
        assertTrue(servicio.buscarSolicitudes(MEDICO, new FiltroSolicitudes(null, null, null,
                AHORA.toLocalDate().minusDays(1))).isEmpty());
        assertTrue(servicio.buscarSolicitudes("dr.lopez", null).isEmpty());
    }

    @Test
    void solicitudesConCitaFiltraPorDni() {
        Solicitud s1 = crear(ACTIVO, 1, "Indicación", "Justificación", Prioridad.URGENTE);
        crear(OTRO_ACTIVO, 2, "Indicación", "Justificación", Prioridad.PREFERENTE);
        Solicitud citada = servicio.asignarCita(s1.id(), 20);

        assertEquals(List.of(citada), servicio.solicitudesConCita(MEDICO, ""));
        assertEquals(List.of(citada), servicio.solicitudesConCita(MEDICO, null));
        assertTrue(servicio.solicitudesConCita(MEDICO, OTRO_ACTIVO).isEmpty());
        error(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.solicitudesConCita(" ", null));
    }

    @Test
    void asignarCitaSoloSiEstaPendiente() {
        Solicitud s = crear(ACTIVO, 1, "Indicación", "Justificación", Prioridad.URGENTE);

        Solicitud citada = servicio.asignarCita(s.id(), 30);
        assertEquals(EstadoSolicitud.CITADA, citada.estado());
        assertEquals(30L, citada.idCita());
        error(CodigoError.SOLICITUD_NO_MODIFICABLE, null, () -> servicio.asignarCita(s.id(), 31));
        error(CodigoError.SOLICITUD_NO_ENCONTRADA, null, () -> servicio.asignarCita(999, 32));
    }

    @Test
    void marcarRealizadaSoloSiEstaCitada() {
        Solicitud s = crear(ACTIVO, 1, "Indicación", "Justificación", Prioridad.URGENTE);
        error(CodigoError.SOLICITUD_NO_MODIFICABLE, null, () -> servicio.marcarRealizada(s.id()));

        servicio.asignarCita(s.id(), 40);
        assertEquals(EstadoSolicitud.REALIZADA, servicio.marcarRealizada(s.id()).estado());
        error(CodigoError.SOLICITUD_NO_MODIFICABLE, null, () -> servicio.marcarRealizada(s.id()));
        error(CodigoError.SOLICITUD_NO_ENCONTRADA, null, () -> servicio.marcarRealizada(999));
    }

    @Test
    void marcarCanceladaDesdePendienteYCitada() {
        Solicitud pendiente = crear(ACTIVO, 1, "Indicación", "Justificación", Prioridad.URGENTE);
        assertEquals(EstadoSolicitud.CANCELADA, servicio.marcarCancelada(pendiente.id()).estado());

        Solicitud citada = crear(OTRO_ACTIVO, 2, "Indicación", "Justificación", Prioridad.PREFERENTE);
        servicio.asignarCita(citada.id(), 50);
        assertEquals(EstadoSolicitud.CANCELADA, servicio.marcarCancelada(citada.id()).estado());
        error(CodigoError.SOLICITUD_NO_MODIFICABLE, null, () -> servicio.marcarCancelada(citada.id()));
        error(CodigoError.SOLICITUD_NO_ENCONTRADA, null, () -> servicio.marcarCancelada(999));
    }

    @Test
    void desasignarCitaDevuelveLaSolicitudAPendiente() {
        Solicitud s = crear(ACTIVO, 1, "Indicación", "Justificación", Prioridad.URGENTE);
        servicio.asignarCita(s.id(), 60);

        servicio.desasignarCita(60);

        Solicitud liberada = servicio.obtenerSolicitud(s.id());
        assertEquals(EstadoSolicitud.PENDIENTE_DE_CITAR, liberada.estado());
        assertNull(liberada.idCita());
        servicio.desasignarCita(999);
    }

    @Test
    void desasignarCitaNoTocaUnaSolicitudNoCitada() {
        Solicitud rara = dao.insertar(new Solicitud(0, ACTIVO, MEDICO, 1, "Indicación",
                "Justificación", Prioridad.URGENTE, AHORA, EstadoSolicitud.REALIZADA, 70L));

        servicio.desasignarCita(70);

        assertEquals(EstadoSolicitud.REALIZADA, servicio.obtenerSolicitud(rara.id()).estado());
    }

    private void desactivar(int idTipoPrueba) throws SQLException {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE tipo_prueba SET activo = FALSE WHERE id = ?")) {
            ps.setInt(1, idTipoPrueba);
            ps.executeUpdate();
        }
    }
}
