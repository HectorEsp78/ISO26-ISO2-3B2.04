package es.uclm.esi.iso2.servidor.pruebas;

import static es.uclm.esi.iso2.servidor.pruebas.EntornoPruebas.AHORA;
import static es.uclm.esi.iso2.servidor.pruebas.EntornoPruebas.DNI;
import static es.uclm.esi.iso2.servidor.pruebas.EntornoPruebas.MEDICO;
import static es.uclm.esi.iso2.servidor.pruebas.EntornoPruebas.OTRO_MEDICO;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoPrueba;
import es.uclm.esi.iso2.comun.dominio.FiltroPruebas;
import es.uclm.esi.iso2.comun.dominio.Incidencia;
import es.uclm.esi.iso2.comun.dominio.NuevaIncidencia;
import es.uclm.esi.iso2.comun.dominio.Prueba;
import es.uclm.esi.iso2.comun.dominio.ResumenPrueba;
import es.uclm.esi.iso2.comun.dominio.SolicitudPendiente;
import es.uclm.esi.iso2.comun.dominio.TipoIncidencia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PruebaServicePruebasCU10Test {

    private static final LocalDateTime REALIZADA_EN = LocalDateTime.of(2026, 11, 26, 9, 30);
    private static final NuevaIncidencia INCIDENCIA = new NuevaIncidencia(TipoIncidencia.TECNICA, "Fallo del equipo");

    private EntornoPruebas entorno;
    private PruebaService servicio;

    @BeforeEach
    void preparar() {
        entorno = new EntornoPruebas();
        servicio = entorno.servicio;
    }

    private static void assertCodigo(CodigoError codigo, String detalle, Runnable accion) {
        PruebaException e = assertThrows(PruebaException.class, accion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    private EstadoCita estadoCita(SolicitudDePrueba s) {
        return entorno.citas.obtenerCita(s.idCita()).estado();
    }

    // ---- Flujo 6.2: realizacion ----

    @Test
    @DisplayName("CP-CU10-01: Registrar realizacion guarda prueba y cambia cita y solicitud")
    void registrarRealizacionGuardaPruebaYCambiaEstados() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);

        Prueba prueba = servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN,
                "  Sin novedad ", List.of(INCIDENCIA));

        assertTrue(prueba.id() > 0);
        assertEquals(EstadoPrueba.REALIZADA, prueba.estado());
        assertEquals(DNI, prueba.dniPaciente());
        assertEquals("Sin novedad", prueba.observaciones());
        assertEquals(REALIZADA_EN, prueba.fechaHoraRealizacion());
        assertEquals(AHORA, prueba.fechaRegistro());
        assertEquals(1, prueba.incidencias().size());
        assertEquals(prueba.id(), prueba.incidencias().get(0).idPrueba());
        assertEquals(EstadoCita.REALIZADA, estadoCita(s));
        assertEquals("REALIZADA", entorno.solicitudes.estados.get(s.idSolicitud()));
        assertEquals(prueba, servicio.consultarPrueba(MEDICO, prueba.id()));
    }

    @Test
    @DisplayName("CP-CU10-10: Medico vacio -> CAMPO_OBLIGATORIO")
    void realizarRechazaMedicoVacio() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.registrarRealizacion("", s.idSolicitud(), REALIZADA_EN, "", List.of()));
        assertEquals(EstadoCita.PROGRAMADA, estadoCita(s));
    }

    @Test
    @DisplayName("CP-CU10-11: Medico de 21 caracteres -> CAMPO_NO_VALIDO")
    void realizarRechazaMedicoDemasiadoLargo() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "idMedico",
                () -> servicio.registrarRealizacion("x".repeat(21), s.idSolicitud(), REALIZADA_EN, "", List.of()));
    }

    @Test
    @DisplayName("CP-CU10-16: Fecha futura -> FECHA_FUTURA")
    void realizarRechazaFechaFutura() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.FECHA_FUTURA, "fechaHora",
                () -> servicio.registrarRealizacion(MEDICO, s.idSolicitud(),
                        AHORA.plusMinutes(1), "", List.of()));
    }

    @Test
    @DisplayName("CP-CU10-17: Fecha nula -> CAMPO_OBLIGATORIO")
    void realizarRechazaFechaNula() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "fechaHora",
                () -> servicio.registrarRealizacion(MEDICO, s.idSolicitud(), null, "", List.of()));
    }

    @Test
    @DisplayName("CP-CU10-18: Observaciones de 1001 caracteres -> CAMPO_NO_VALIDO")
    void realizarRechazaObservacionesDemasiadoLargas() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "observaciones",
                () -> servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN,
                        "x".repeat(1001), List.of()));
    }

    @Test
    @DisplayName("CP-CU10-12: Solicitud inexistente -> SOLICITUD_NO_ENCONTRADA")
    void realizarRechazaSolicitudInexistente() {
        assertCodigo(CodigoError.SOLICITUD_NO_ENCONTRADA, null,
                () -> servicio.registrarRealizacion(MEDICO, 777, REALIZADA_EN, "", List.of()));
    }

    @Test
    @DisplayName("CP-CU10-13: Paciente no del medico -> SOLICITUD_NO_PERMITIDA")
    void realizarRechazaPacienteNoDelMedico() {
        SolicitudDePrueba ajena = entorno.solicitudConCita(OTRO_MEDICO, 9);
        assertCodigo(CodigoError.SOLICITUD_NO_PERMITIDA, null,
                () -> servicio.registrarRealizacion(MEDICO, ajena.idSolicitud(), REALIZADA_EN, "", List.of()));
    }

    @Test
    @DisplayName("CP-CU10-14: Solicitud ya tiene prueba -> PRUEBA_YA_EXISTE")
    void realizarRechazaSolicitudConPruebaPrevia() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        Prueba primera = servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN, "", List.of());
        assertCodigo(CodigoError.PRUEBA_YA_EXISTE, String.valueOf(primera.id()),
                () -> servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN, "", List.of()));
        assertCodigo(CodigoError.PRUEBA_YA_EXISTE, String.valueOf(primera.id()),
                () -> servicio.registrarCancelacion(MEDICO, s.idSolicitud(), "Motivo"));
    }

    @Test
    @DisplayName("CP-CU10-15: Cita no programada -> SOLICITUD_SIN_CITA")
    void realizarRechazaSinCitaProgramada() {
        SolicitudDePrueba sinCita = entorno.solicitudes.anadir(MEDICO, DNI, null);
        SolicitudDePrueba citaCancelada = entorno.solicitudConCita(MEDICO, 10);
        entorno.citas.cancelarCita(citaCancelada.idCita(), "Cambio de planes");

        assertCodigo(CodigoError.SOLICITUD_SIN_CITA, null,
                () -> servicio.registrarRealizacion(MEDICO, sinCita.idSolicitud(), REALIZADA_EN, "", List.of()));
        assertCodigo(CodigoError.SOLICITUD_SIN_CITA, null,
                () -> servicio.registrarRealizacion(MEDICO, citaCancelada.idSolicitud(), REALIZADA_EN, "", List.of()));
    }

    @Test
    @DisplayName("CP-CU10-04: Registrar cancelacion cancela cita y solicitud")
    void registrarCancelacionCancelaEstados() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);

        Prueba prueba = servicio.registrarCancelacion(MEDICO, s.idSolicitud(), " Paciente ausente ");

        assertEquals(EstadoPrueba.CANCELADA, prueba.estado());
        assertEquals("Paciente ausente", prueba.motivoCancelacion());
        assertEquals(null, prueba.fechaHoraRealizacion());
        assertEquals(EstadoCita.CANCELADA, estadoCita(s));
        assertEquals("Paciente ausente", entorno.citas.obtenerCita(s.idCita()).motivoCancelacion());
        assertEquals("CANCELADA", entorno.solicitudes.estados.get(s.idSolicitud()));
    }

    @Test
    @DisplayName("CP-CU10-22: Medico vacio en cancelacion -> CAMPO_OBLIGATORIO")
    void cancelarRechazaMedicoVacio() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.registrarCancelacion("", s.idSolicitud(), "Motivo"));
    }

    @Test
    @DisplayName("CP-CU10-23: Solicitud inexistente en cancelacion -> SOLICITUD_NO_ENCONTRADA")
    void cancelarRechazaSolicitudInexistente() {
        assertCodigo(CodigoError.SOLICITUD_NO_ENCONTRADA, null,
                () -> servicio.registrarCancelacion(MEDICO, 777, "Motivo"));
    }

    @Test
    @DisplayName("CP-CU10-24: Motivo vacio en cancelacion -> CAMPO_OBLIGATORIO")
    void cancelarRechazaMotivoVacio() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "motivo",
                () -> servicio.registrarCancelacion(MEDICO, s.idSolicitud(), "  "));
    }

    @Test
    @DisplayName("CP-CU10-25: Motivo de 256 caracteres en cancelacion -> CAMPO_NO_VALIDO")
    void cancelarRechazaMotivoDemasiadoLargo() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "motivo",
                () -> servicio.registrarCancelacion(MEDICO, s.idSolicitud(), "x".repeat(256)));
    }

    // ---- DEC-076: compensacion ----

    @Test
    @DisplayName("CP-CU10-01b: Si falla la solicitud se borra la prueba (compensacion)")
    void siFallaSolicitudSeBorraPrueba() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        entorno.solicitudes.fallaAlMarcar = true;

        assertCodigo(CodigoError.ERROR_INTERNO, null,
                () -> servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN, "", List.of(INCIDENCIA)));

        assertTrue(entorno.dao.buscarPorSolicitud(s.idSolicitud()).isEmpty());
        assertTrue(servicio.buscarPruebas(MEDICO, FiltroPruebas.SIN_FILTROS).isEmpty());
        // Riesgo conocido del DEC-076: la cita ya cambia y CU13 no permite deshacerlo.
        assertEquals(EstadoCita.REALIZADA, estadoCita(s));
        entorno.solicitudes.fallaAlMarcar = false;
    }

    // ---- Flujo 6.5: incidencias ----

    @Test
    @DisplayName("CP-CU10-06: Anadir incidencia a una prueba del medico")
    void anadirIncidenciaAPruebaDelMedico() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        Prueba prueba = servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN, "", List.of());

        Incidencia incidencia = servicio.anadirIncidencia(MEDICO, prueba.id(),
                new NuevaIncidencia(TipoIncidencia.PACIENTE, " Se movio "));

        assertTrue(incidencia.id() > 0);
        assertEquals("Se movio", incidencia.descripcion());
        assertEquals(AHORA, incidencia.fechaHora());
        assertEquals(List.of(incidencia), servicio.consultarPrueba(MEDICO, prueba.id()).incidencias());
    }

    @Test
    @DisplayName("CP-CU10-26: Medico vacio en incidencia -> CAMPO_OBLIGATORIO")
    void incidenciaRechazaMedicoVacio() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        Prueba prueba = servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN, "", List.of());
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.anadirIncidencia("", prueba.id(), INCIDENCIA));
    }

    @Test
    @DisplayName("CP-CU10-27: Prueba no encontrada en incidencia -> PRUEBA_NO_ENCONTRADA")
    void incidenciaRechazaPruebaNoEncontrada() {
        assertCodigo(CodigoError.PRUEBA_NO_ENCONTRADA, null,
                () -> servicio.anadirIncidencia(MEDICO, 999, INCIDENCIA));
    }

    @Test
    @DisplayName("CP-CU10-28: Tipo de incidencia nulo -> CAMPO_OBLIGATORIO")
    void incidenciaRechazaTipoNulo() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        Prueba prueba = servicio.registrarRealizacion(MEDICO, s.idSolicitud(), REALIZADA_EN, "", List.of());
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "tipo",
                () -> servicio.anadirIncidencia(MEDICO, prueba.id(), new NuevaIncidencia(null, "x")));
    }

    // ---- Flujo 6.1: solicitudes pendientes ----

    @Test
    @DisplayName("CP-CU10-08: Pendientes del medico ordenadas por cita")
    void pendientesDelMedicoOrdenadasPorCita() {
        SolicitudDePrueba tarde = entorno.solicitudConCita(MEDICO, 12);
        SolicitudDePrueba pronto = entorno.solicitudConCita(MEDICO, 9);
        entorno.solicitudConCita(OTRO_MEDICO, 11);
        entorno.solicitudes.anadir(MEDICO, DNI, null);

        List<SolicitudPendiente> pendientes = servicio.buscarSolicitudesPendientes(MEDICO, "");

        assertEquals(List.of(pronto.idSolicitud(), tarde.idSolicitud()),
                pendientes.stream().map(SolicitudPendiente::idSolicitud).toList());
        assertEquals("Lucía García Martín", pendientes.get(0).nombrePaciente());
        assertEquals(LocalDateTime.of(2026, 12, 1, 9, 0), pendientes.get(0).inicioCita());
    }

    @Test
    @DisplayName("CP-CU10-31: Medico vacio en pendientes -> CAMPO_OBLIGATORIO")
    void pendientesExigeMedico() {
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.buscarSolicitudesPendientes(" ", null));
    }

    // ---- Flujos 6.4 y 6.6: consultas ----

    @Test
    @DisplayName("CP-CU10-09: Buscar pruebas con filtros")
    void buscarPruebasConFiltros() {
        SolicitudDePrueba a = entorno.solicitudConCita(MEDICO, 9);
        SolicitudDePrueba b = entorno.solicitudConCita(MEDICO, 10);
        SolicitudDePrueba ajena = entorno.solicitudConCita(OTRO_MEDICO, 11);
        Prueba pa = servicio.registrarRealizacion(MEDICO, a.idSolicitud(), REALIZADA_EN, "", List.of(INCIDENCIA));
        Prueba pb = servicio.registrarCancelacion(MEDICO, b.idSolicitud(), "Motivo");
        servicio.registrarCancelacion(OTRO_MEDICO, ajena.idSolicitud(), "Motivo");
        LocalDate hoy = AHORA.toLocalDate();

        List<ResumenPrueba> todas = servicio.buscarPruebas(MEDICO, null);
        assertEquals(List.of(pb.id(), pa.id()), todas.stream().map(ResumenPrueba::id).toList());
        assertEquals(1, todas.get(1).numIncidencias());
        assertEquals(List.of(pb.id()), ids(servicio.buscarPruebas(MEDICO,
                new FiltroPruebas(null, null, null, null, EstadoPrueba.CANCELADA))));
        assertEquals(List.of(pa.id()), ids(servicio.buscarPruebas(MEDICO,
                new FiltroPruebas(null, a.idSolicitud(), null, null, null))));
        assertEquals(2, servicio.buscarPruebas(MEDICO, new FiltroPruebas(DNI.toLowerCase(), null, hoy, hoy, null))
                .size());
        assertTrue(servicio.buscarPruebas(MEDICO, new FiltroPruebas("X1234567L", null, null, null, null)).isEmpty());
    }

    @Test
    @DisplayName("CP-CU10-33: Filtro hasta antes que desde -> CAMPO_NO_VALIDO")
    void buscarPruebasConFiltroNoValido() {
        LocalDate hoy = AHORA.toLocalDate();
        assertCodigo(CodigoError.CAMPO_NO_VALIDO, "hasta", () -> servicio.buscarPruebas(MEDICO,
                new FiltroPruebas(null, null, hoy, hoy.minusDays(1), null)));
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.buscarPruebas(null, FiltroPruebas.SIN_FILTROS));
    }

    @Test
    @DisplayName("CP-CU10-27b: Consultar prueba no encontrada -> PRUEBA_NO_ENCONTRADA")
    void consultarPruebaNoEncontrada() {
        assertCodigo(CodigoError.PRUEBA_NO_ENCONTRADA, null, () -> servicio.consultarPrueba(MEDICO, 999));
    }

    @Test
    @DisplayName("CP-CU10-27c: Consultar prueba de otro medico -> PRUEBA_NO_PERMITIDA")
    void consultarPruebaNoPermitida() {
        SolicitudDePrueba s = entorno.solicitudConCita(MEDICO, 9);
        Prueba prueba = servicio.registrarCancelacion(MEDICO, s.idSolicitud(), "Motivo");
        assertCodigo(CodigoError.PRUEBA_NO_PERMITIDA, null,
                () -> servicio.consultarPrueba(OTRO_MEDICO, prueba.id()));
    }

    @Test
    @DisplayName("CP-CU10-10b: Consultar prueba con medico vacio -> CAMPO_OBLIGATORIO")
    void consultarPruebaMedicoVacio() {
        assertCodigo(CodigoError.CAMPO_OBLIGATORIO, "idMedico",
                () -> servicio.consultarPrueba(" ", 1));
    }

    private static List<Long> ids(List<ResumenPrueba> resumenes) {
        return resumenes.stream().map(ResumenPrueba::id).toList();
    }
}
