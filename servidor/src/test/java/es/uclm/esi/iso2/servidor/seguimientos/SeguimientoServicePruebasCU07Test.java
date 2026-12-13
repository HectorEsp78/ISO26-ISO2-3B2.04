package es.uclm.esi.iso2.servidor.seguimientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FiltroSolicitudes;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSeguimientos;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.solicitudes.ICatalogoPruebas;
import es.uclm.esi.iso2.servidor.solicitudes.ISolicitudService;
import es.uclm.esi.iso2.servidor.solicitudes.SolicitudException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 (DEC-052 / DEC-096) sobre {@link SeguimientoService}: prescripción,
 * revisión automática (RN-07 a RN-09), consulta, detalle y finalización (RN-10). El DAO,
 * CU12, CU06 y el reloj son dobles propios (sin Mockito, DEC-035). «Hoy» es el 14/12/2026 a las 09:30.
 * Casos {@code CP-CU07-49..69}, {@code 73..85} y {@code 134}.
 */
class SeguimientoServicePruebasCU07Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 9, 30);
    private static final LocalDate HOY = AHORA.toLocalDate();
    private static final String DNI = "12345678Z";
    private static final String DNI_BAJA = "87654321X";
    private static final String DNI_NO_EXISTE = "11111111H";
    private static final String MEDICO = "med1";
    private static final int TIPO = 2;
    private static final int TIPO_INACTIVO = 9;

    private RelojMutable reloj;
    private DaoFalso dao;
    private PacientesFalsos pacientes;
    private SolicitudesFalsas solicitudes;
    private SeguimientoService servicio;

    @BeforeEach
    void preparar() {
        reloj = new RelojMutable(AHORA);
        dao = new DaoFalso();
        pacientes = new PacientesFalsos();
        solicitudes = new SolicitudesFalsas();
        servicio = new SeguimientoService(dao, pacientes, new CatalogoFalso(), solicitudes, reloj);
    }

    // ---------------- Utilidades ----------------

    private PrescribirSeguimientoRequestDTO req(LocalDate primera, int intervalo, UnidadPeriodicidad unidad,
            LocalDate fin, Integer max) {
        return new PrescribirSeguimientoRequestDTO(MEDICO, DNI, TIPO, "Control evolutivo",
                "Seguimiento según protocolo", Prioridad.PREFERENTE, intervalo, unidad, primera, fin, max);
    }

    private PrescribirSeguimientoRequestDTO reqMensual(LocalDate primera) {
        return req(primera, 1, UnidadPeriodicidad.MESES, null, null);
    }

    /** Inserta directamente un seguimiento ACTIVO con la próxima revisión indicada. */
    private PrescripcionSeguimiento sembrar(String dni, int tipo, LocalDate proxima, int intervalo,
            UnidadPeriodicidad unidad, LocalDate fin, Integer max) {
        return dao.crear(new PrescripcionSeguimiento(0, dni, MEDICO, tipo, "Indicación", "Justificación",
                Prioridad.URGENTE, intervalo, unidad, proxima, proxima, fin, max, 0, AHORA,
                EstadoSeguimiento.ACTIVO, null, null));
    }

    private PrescripcionSeguimiento sembrarMensual(LocalDate proxima) {
        return sembrar(DNI, TIPO, proxima, 1, UnidadPeriodicidad.MESES, null, null);
    }

    private SeguimientoException fallo(Runnable accion) {
        return assertThrows(SeguimientoException.class, accion::run);
    }

    private void assertError(SeguimientoException e, CodigoError codigo, String detalle) {
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    // ---------------- Prescribir ----------------

    @Test
    @DisplayName("CP-CU07-49: primera revisión = hoy+16 (fuera de la ventana): ACTIVO, sin solicitud ni ciclo (RN-06)")
    void cp49() {
        PrescripcionSeguimiento s = servicio.prescribirSeguimiento(reqMensual(HOY.plusDays(16)));
        assertTrue(s.id() > 0);
        assertEquals(EstadoSeguimiento.ACTIVO, s.estado());
        assertEquals(HOY.plusDays(16), s.fechaProximaRevision());
        assertEquals(HOY.plusDays(16), s.fechaPrimeraRevision());
        assertEquals(0, s.revisionesGeneradas());
        assertEquals(AHORA, s.fechaPrescripcion());
        assertNull(s.motivoFinalizacion());
        assertEquals(0, solicitudes.creadas.size());
        assertEquals(0, dao.listarCiclos(s.id()).size());
    }

    @Test
    @DisplayName("CP-CU07-50: primera revisión = hoy+15 (límite de la ventana): genera la solicitud del ciclo 1 y avanza la próxima revisión")
    void cp50() {
        PrescripcionSeguimiento s = servicio.prescribirSeguimiento(
                req(HOY.plusDays(15), 2, UnidadPeriodicidad.SEMANAS, null, null));
        assertEquals(1, s.revisionesGeneradas());
        assertEquals(HOY.plusDays(15).plusWeeks(2), s.fechaProximaRevision());
        assertEquals(EstadoSeguimiento.ACTIVO, s.estado());
        assertEquals(1, solicitudes.creadas.size());
        DatosSolicitud d = solicitudes.creadas.get(0);
        assertEquals(DNI, d.dniPaciente());
        assertEquals(TIPO, d.idTipoPrueba());
        assertEquals("Control evolutivo", d.indicacionClinica());
        assertEquals("Seguimiento según protocolo", d.justificacion());
        assertEquals(Prioridad.PREFERENTE, d.prioridad());
        assertEquals(MEDICO, solicitudes.medicos.get(0));
        List<CicloSeguimiento> ciclos = dao.listarCiclos(s.id());
        assertEquals(1, ciclos.size());
        assertEquals(1, ciclos.get(0).numeroCiclo());
        assertEquals(HOY.plusDays(15), ciclos.get(0).fechaPrevista());
    }

    @Test
    @DisplayName("CP-CU07-51: primera revisión = hoy: genera el ciclo 1")
    void cp51() {
        PrescripcionSeguimiento s = servicio.prescribirSeguimiento(reqMensual(HOY));
        assertEquals(1, s.revisionesGeneradas());
        assertEquals(HOY.plusMonths(1), s.fechaProximaRevision());
        assertEquals(1, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-52 (RN-09): máximo de 1 revisión con primera en ventana: FINALIZADO «Límite de seguimiento alcanzado»")
    void cp52() {
        PrescripcionSeguimiento s = servicio.prescribirSeguimiento(
                req(HOY, 1, UnidadPeriodicidad.MESES, null, 1));
        assertEquals(EstadoSeguimiento.FINALIZADO, s.estado());
        assertEquals(SeguimientoService.MOTIVO_LIMITE_ALCANZADO, s.motivoFinalizacion());
        assertNull(s.fechaProximaRevision());
        assertEquals(1, s.revisionesGeneradas());
        assertEquals(AHORA, s.fechaFinalizacion());
    }

    @Test
    @DisplayName("CP-CU07-53 (RN-09): la fecha fin es anterior a la siguiente revisión: FINALIZADO tras generar el ciclo 1")
    void cp53() {
        PrescripcionSeguimiento s = servicio.prescribirSeguimiento(
                req(HOY, 10, UnidadPeriodicidad.DIAS, HOY.plusDays(5), null));
        assertEquals(EstadoSeguimiento.FINALIZADO, s.estado());
        assertEquals(1, s.revisionesGeneradas());
        assertEquals(1, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-54: el DNI se normaliza (espacios y minúsculas) y los textos se guardan sin espacios sobrantes")
    void cp54() {
        PrescribirSeguimientoRequestDTO r = new PrescribirSeguimientoRequestDTO(" med1 ", " 12345678z ", TIPO,
                "  Control  ", "  Justificación  ", Prioridad.URGENTE, 1, UnidadPeriodicidad.MESES,
                HOY.plusDays(30), null, null);
        PrescripcionSeguimiento s = servicio.prescribirSeguimiento(r);
        assertEquals(DNI, s.dniPaciente());
        assertEquals("med1", s.idMedico());
        assertEquals("Control", s.indicacionClinica());
        assertEquals("Justificación", s.justificacion());
    }

    @Test
    @DisplayName("CP-CU07-55: paciente inexistente → PACIENTE_NO_ENCONTRADO en dni; no se guarda nada")
    void cp55() {
        PrescribirSeguimientoRequestDTO r = new PrescribirSeguimientoRequestDTO(MEDICO, DNI_NO_EXISTE, TIPO,
                "Control", "Justificación", Prioridad.URGENTE, 1, UnidadPeriodicidad.MESES, HOY, null, null);
        assertError(fallo(() -> servicio.prescribirSeguimiento(r)), CodigoError.PACIENTE_NO_ENCONTRADO,
                ProtocoloSeguimientos.CAMPO_DNI);
        assertEquals(0, dao.datos.size());
        assertEquals(0, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-56: paciente de baja → PACIENTE_DE_BAJA en dni")
    void cp56() {
        PrescribirSeguimientoRequestDTO r = new PrescribirSeguimientoRequestDTO(MEDICO, DNI_BAJA, TIPO,
                "Control", "Justificación", Prioridad.URGENTE, 1, UnidadPeriodicidad.MESES, HOY, null, null);
        assertError(fallo(() -> servicio.prescribirSeguimiento(r)), CodigoError.PACIENTE_DE_BAJA,
                ProtocoloSeguimientos.CAMPO_DNI);
        assertEquals(0, dao.datos.size());
    }

    @Test
    @DisplayName("CP-CU07-57: tipo de prueba inexistente → TIPO_PRUEBA_NO_ENCONTRADO en idTipoPrueba")
    void cp57() {
        PrescribirSeguimientoRequestDTO r = new PrescribirSeguimientoRequestDTO(MEDICO, DNI, 77,
                "Control", "Justificación", Prioridad.URGENTE, 1, UnidadPeriodicidad.MESES, HOY, null, null);
        assertError(fallo(() -> servicio.prescribirSeguimiento(r)), CodigoError.TIPO_PRUEBA_NO_ENCONTRADO,
                ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA);
        assertEquals(0, dao.datos.size());
    }

    @Test
    @DisplayName("CP-CU07-58: tipo de prueba inactivo → TIPO_PRUEBA_INACTIVO en idTipoPrueba")
    void cp58() {
        PrescribirSeguimientoRequestDTO r = new PrescribirSeguimientoRequestDTO(MEDICO, DNI, TIPO_INACTIVO,
                "Control", "Justificación", Prioridad.URGENTE, 1, UnidadPeriodicidad.MESES, HOY, null, null);
        assertError(fallo(() -> servicio.prescribirSeguimiento(r)), CodigoError.TIPO_PRUEBA_INACTIVO,
                ProtocoloSeguimientos.CAMPO_TIPO_PRUEBA);
        assertEquals(0, dao.datos.size());
    }

    @Test
    @DisplayName("CP-CU07-59: datos inválidos (intervalo 0) → PERIODICIDAD_NO_VALIDA sin consultar CU12, guardar ni crear solicitud")
    void cp59() {
        assertError(fallo(() -> servicio.prescribirSeguimiento(req(HOY, 0, UnidadPeriodicidad.DIAS, null, null))),
                CodigoError.PERIODICIDAD_NO_VALIDA, ProtocoloSeguimientos.CAMPO_INTERVALO);
        assertEquals(0, pacientes.consultas);
        assertEquals(0, dao.datos.size());
        assertEquals(0, solicitudes.creadas.size());
    }

    // ---------------- Revisión automática ----------------

    @Test
    @DisplayName("CP-CU07-60: próxima revisión = hoy+16 → no se procesa (0 solicitudes)")
    void cp60() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(16));
        assertEquals(0, servicio.revisarSeguimientos());
        assertEquals(0, solicitudes.creadas.size());
        assertEquals(0, dao.buscarPorId(s.id()).orElseThrow().revisionesGeneradas());
    }

    @Test
    @DisplayName("CP-CU07-61 (RN-08, CA-07): próxima = hoy+15 genera 1 solicitud; una segunda ejecución inmediata no duplica")
    void cp61() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(15));
        assertEquals(1, servicio.revisarSeguimientos());
        assertEquals(0, servicio.revisarSeguimientos());
        assertEquals(1, solicitudes.creadas.size());
        PrescripcionSeguimiento actual = dao.buscarPorId(s.id()).orElseThrow();
        assertEquals(1, actual.revisionesGeneradas());
        assertEquals(HOY.plusDays(15).plusMonths(1), actual.fechaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU07-62: tres revisiones mensuales con el reloj avanzando generan los ciclos 1, 2 y 3 con solicitudes distintas")
    void cp62() {
        PrescripcionSeguimiento s = sembrarMensual(HOY);
        assertEquals(1, servicio.revisarSeguimientos());
        reloj.fijar(LocalDateTime.of(2026, 12, 31, 9, 30));
        assertEquals(1, servicio.revisarSeguimientos());
        reloj.fijar(LocalDateTime.of(2027, 1, 31, 9, 30));
        assertEquals(1, servicio.revisarSeguimientos());
        List<CicloSeguimiento> ciclos = dao.listarCiclos(s.id());
        assertEquals(3, ciclos.size());
        assertEquals(List.of(1, 2, 3), ciclos.stream().map(CicloSeguimiento::numeroCiclo).toList());
        assertEquals(3, ciclos.stream().map(CicloSeguimiento::idSolicitud).distinct().count());
        assertEquals(3, dao.buscarPorId(s.id()).orElseThrow().revisionesGeneradas());
    }

    @Test
    @DisplayName("CP-CU07-63 (CA-08): 31/01/2027 + 1 mes: la próxima revisión pasa a 28/02/2027")
    void cp63() {
        reloj.fijar(LocalDateTime.of(2027, 1, 31, 9, 30));
        PrescripcionSeguimiento s = sembrarMensual(LocalDate.of(2027, 1, 31));
        assertEquals(1, servicio.revisarSeguimientos());
        assertEquals(LocalDate.of(2027, 2, 28), dao.buscarPorId(s.id()).orElseThrow().fechaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU07-64 (FA-08, RN-09): paciente de baja → FINALIZADO con motivo «Baja del paciente» y sin solicitud")
    void cp64() {
        PrescripcionSeguimiento s = sembrar(DNI_BAJA, TIPO, HOY, 1, UnidadPeriodicidad.MESES, null, null);
        assertEquals(0, servicio.revisarSeguimientos());
        PrescripcionSeguimiento actual = dao.buscarPorId(s.id()).orElseThrow();
        assertEquals(EstadoSeguimiento.FINALIZADO, actual.estado());
        assertEquals("Baja del paciente", actual.motivoFinalizacion());
        assertEquals(0, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-65 (FA-08): tipo de prueba inactivo → no genera solicitud y el seguimiento sigue ACTIVO")
    void cp65() {
        PrescripcionSeguimiento s = sembrar(DNI, TIPO_INACTIVO, HOY, 1, UnidadPeriodicidad.MESES, null, null);
        assertEquals(0, servicio.revisarSeguimientos());
        assertEquals(EstadoSeguimiento.ACTIVO, dao.buscarPorId(s.id()).orElseThrow().estado());
        assertEquals(0, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-66: paciente que ya no existe en CU12 → se omite, sigue ACTIVO y no genera solicitud")
    void cp66() {
        PrescripcionSeguimiento s = sembrar(DNI_NO_EXISTE, TIPO, HOY, 1, UnidadPeriodicidad.MESES, null, null);
        assertEquals(0, servicio.revisarSeguimientos());
        assertEquals(EstadoSeguimiento.ACTIVO, dao.buscarPorId(s.id()).orElseThrow().estado());
        assertEquals(0, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-67: un seguimiento FINALIZADO ya no se procesa en revisiones posteriores")
    void cp67() {
        PrescripcionSeguimiento s = sembrarMensual(HOY);
        servicio.finalizarSeguimiento(new FinalizarSeguimientoRequestDTO(MEDICO, s.id(), "Alta"));
        assertEquals(0, servicio.revisarSeguimientos());
        assertEquals(0, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-68 (FA-09, RN-08): el ciclo actual ya está registrado → se omite sin crear solicitud")
    void cp68() {
        PrescripcionSeguimiento s = sembrarMensual(HOY);
        dao.registrarCiclo(new CicloSeguimiento(s.id(), 1, HOY, 999, AHORA));
        assertEquals(0, servicio.revisarSeguimientos());
        assertEquals(0, solicitudes.creadas.size());
        assertEquals(0, dao.buscarPorId(s.id()).orElseThrow().revisionesGeneradas());
    }

    @Test
    @DisplayName("CP-CU07-69: si CU06 falla al crear la solicitud no queda ciclo ni avance registrado y el seguimiento sigue ACTIVO")
    void cp69() {
        PrescripcionSeguimiento s = sembrarMensual(HOY);
        solicitudes.fallar = true;
        try {
            servicio.revisarSeguimientos();
        } catch (RuntimeException esperado) {
            // el contrato de la revisión ante un fallo de CU06 no está definido; se comprueba solo el estado
        }
        assertEquals(0, dao.listarCiclos(s.id()).size());
        PrescripcionSeguimiento actual = dao.buscarPorId(s.id()).orElseThrow();
        assertEquals(0, actual.revisionesGeneradas());
        assertEquals(EstadoSeguimiento.ACTIVO, actual.estado());
        assertEquals(HOY, actual.fechaProximaRevision());
    }

    @Test
    @DisplayName("CP-CU07-134 (spec, «En caso de fallo»): si CU06 falla al prescribir, no se registra el seguimiento")
    void cp134() {
        solicitudes.fallar = true;
        assertThrows(RuntimeException.class, () -> servicio.prescribirSeguimiento(reqMensual(HOY)));
        assertEquals(0, dao.datos.size(),
                "La especificación dice que si falla no se registra ningún seguimiento ni solicitud");
    }

    // ---------------- Consulta y detalle ----------------

    @Test
    @DisplayName("CP-CU07-73 (FA-07): sin coincidencias la consulta devuelve lista vacía y no error")
    void cp73() {
        assertEquals(List.of(), servicio.buscarSeguimientos(MEDICO, FiltroSeguimientosDTO.SIN_FILTROS));
        assertEquals(List.of(), servicio.buscarSeguimientos(MEDICO, null));
    }

    @Test
    @DisplayName("CP-CU07-74: consulta con médico vacío → CAMPO_OBLIGATORIO en idMedico")
    void cp74() {
        assertError(fallo(() -> servicio.buscarSeguimientos("", null)), CodigoError.CAMPO_OBLIGATORIO, "idMedico");
    }

    @Test
    @DisplayName("CP-CU07-75: consulta con médico de 21 caracteres → CAMPO_NO_VALIDO en idMedico")
    void cp75() {
        assertError(fallo(() -> servicio.buscarSeguimientos("m".repeat(21), null)), CodigoError.CAMPO_NO_VALIDO,
                "idMedico");
    }

    @Test
    @DisplayName("CP-CU07-76: el detalle de un seguimiento propio incluye sus datos y sus ciclos en orden")
    void cp76() {
        PrescripcionSeguimiento s = sembrarMensual(HOY);
        servicio.revisarSeguimientos();
        reloj.fijar(LocalDateTime.of(2026, 12, 31, 9, 30));
        servicio.revisarSeguimientos();
        DetalleSeguimientoDTO d = servicio.obtenerDetalle(MEDICO, s.id());
        assertEquals(s.id(), d.prescripcion().id());
        assertEquals(List.of(1, 2), d.ciclos().stream().map(CicloSeguimiento::numeroCiclo).toList());
    }

    @Test
    @DisplayName("CP-CU07-77 (RN-10): detalle de un seguimiento ajeno o inexistente → SEGUIMIENTO_NO_ENCONTRADO en idSeguimiento")
    void cp77() {
        PrescripcionSeguimiento s = sembrarMensual(HOY);
        assertError(fallo(() -> servicio.obtenerDetalle("otro", s.id())), CodigoError.SEGUIMIENTO_NO_ENCONTRADO,
                ProtocoloSeguimientos.CAMPO_ID);
        assertError(fallo(() -> servicio.obtenerDetalle(MEDICO, 999)), CodigoError.SEGUIMIENTO_NO_ENCONTRADO,
                ProtocoloSeguimientos.CAMPO_ID);
    }

    @Test
    @DisplayName("CP-CU07-78: listarSeguimientosPaciente con DNI vacío → CAMPO_OBLIGATORIO; con DNI devuelve los de ese paciente")
    void cp78() {
        assertError(fallo(() -> servicio.listarSeguimientosPaciente(" ")), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloSeguimientos.CAMPO_DNI);
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(40));
        sembrar("X1234567L", TIPO, HOY.plusDays(40), 1, UnidadPeriodicidad.MESES, null, null);
        assertEquals(List.of(s.id()), servicio.listarSeguimientosPaciente(" 12345678z ").stream()
                .map(PrescripcionSeguimiento::id).toList());
    }

    // ---------------- Finalizar ----------------

    private PrescripcionSeguimiento finalizar(PrescripcionSeguimiento s, String motivo) {
        return servicio.finalizarSeguimiento(new FinalizarSeguimientoRequestDTO(MEDICO, s.id(), motivo));
    }

    @Test
    @DisplayName("CP-CU07-79 (RN-10): finalizar con motivo de 1 carácter → FINALIZADO con motivo y fecha; no genera más solicitudes")
    void cp79() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(40));
        PrescripcionSeguimiento f = finalizar(s, "x");
        assertEquals(EstadoSeguimiento.FINALIZADO, f.estado());
        assertEquals("x", f.motivoFinalizacion());
        assertEquals(AHORA, f.fechaFinalizacion());
        reloj.fijar(LocalDateTime.of(2027, 1, 20, 9, 30));
        assertEquals(0, servicio.revisarSeguimientos());
        assertEquals(0, solicitudes.creadas.size());
    }

    @Test
    @DisplayName("CP-CU07-80: finalizar con motivo de 255 caracteres (límite válido)")
    void cp80() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(40));
        assertEquals(EstadoSeguimiento.FINALIZADO, finalizar(s, "m".repeat(255)).estado());
    }

    @Test
    @DisplayName("CP-CU07-81: motivo vacío → CAMPO_OBLIGATORIO en motivo y el estado no cambia")
    void cp81() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(40));
        assertError(fallo(() -> finalizar(s, "  ")), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloSeguimientos.CAMPO_MOTIVO);
        assertEquals(EstadoSeguimiento.ACTIVO, dao.buscarPorId(s.id()).orElseThrow().estado());
    }

    @Test
    @DisplayName("CP-CU07-82: motivo de 256 caracteres → CAMPO_NO_VALIDO en motivo y el estado no cambia")
    void cp82() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(40));
        assertError(fallo(() -> finalizar(s, "m".repeat(256))), CodigoError.CAMPO_NO_VALIDO,
                ProtocoloSeguimientos.CAMPO_MOTIVO);
        assertEquals(EstadoSeguimiento.ACTIVO, dao.buscarPorId(s.id()).orElseThrow().estado());
    }

    @Test
    @DisplayName("CP-CU07-83 (FA-10): finalizar un seguimiento ya FINALIZADO → SEGUIMIENTO_NO_MODIFICABLE en idSeguimiento")
    void cp83() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(40));
        finalizar(s, "Alta");
        assertError(fallo(() -> finalizar(s, "Otra vez")), CodigoError.SEGUIMIENTO_NO_MODIFICABLE,
                ProtocoloSeguimientos.CAMPO_ID);
        assertEquals("Alta", dao.buscarPorId(s.id()).orElseThrow().motivoFinalizacion());
    }

    @Test
    @DisplayName("CP-CU07-84 (FA-10, RN-10): finalizar un seguimiento ajeno o inexistente → SEGUIMIENTO_NO_ENCONTRADO")
    void cp84() {
        PrescripcionSeguimiento s = sembrarMensual(HOY.plusDays(40));
        assertError(fallo(() -> servicio.finalizarSeguimiento(new FinalizarSeguimientoRequestDTO("otro", s.id(), "x"))),
                CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_ID);
        assertError(fallo(() -> servicio.finalizarSeguimiento(new FinalizarSeguimientoRequestDTO(MEDICO, 999, "x"))),
                CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ProtocoloSeguimientos.CAMPO_ID);
        assertEquals(EstadoSeguimiento.ACTIVO, dao.buscarPorId(s.id()).orElseThrow().estado());
    }

    @Test
    @DisplayName("CP-CU07-85: finalizar con petición nula → CAMPO_OBLIGATORIO en idSeguimiento")
    void cp85() {
        assertError(fallo(() -> servicio.finalizarSeguimiento(null)), CodigoError.CAMPO_OBLIGATORIO,
                ProtocoloSeguimientos.CAMPO_ID);
    }

    @Test
    @DisplayName("Constructor: una antelación negativa lanza IllegalArgumentException")
    void antelacionNegativa() {
        assertThrows(IllegalArgumentException.class, () -> new SeguimientoService(dao, pacientes,
                new CatalogoFalso(), solicitudes, new es.uclm.esi.iso2.comun.dominio.ValidadorSeguimiento(),
                reloj, -1));
    }

    // ---------------- Dobles ----------------

    private static final class RelojMutable extends Clock {
        private Instant instante;

        RelojMutable(LocalDateTime inicio) {
            fijar(inicio);
        }

        void fijar(LocalDateTime t) {
            instante = t.atZone(ZONA).toInstant();
        }

        @Override
        public ZoneId getZone() {
            return ZONA;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return instante;
        }
    }

    /** DAO en memoria con la misma semántica que el real: solo se modifica lo que está ACTIVO. */
    private static final class DaoFalso implements ISeguimientoDAO {
        final Map<Long, PrescripcionSeguimiento> datos = new LinkedHashMap<>();
        final List<CicloSeguimiento> ciclos = new ArrayList<>();
        private long siguiente = 1;

        @Override
        public PrescripcionSeguimiento crear(PrescripcionSeguimiento s) {
            PrescripcionSeguimiento g = copiar(s, siguiente++, s.revisionesGeneradas(), s.fechaProximaRevision(),
                    s.estado(), s.motivoFinalizacion(), s.fechaFinalizacion());
            datos.put(g.id(), g);
            return g;
        }

        @Override
        public List<PrescripcionSeguimiento> buscarPorMedico(String idMedico, FiltroSeguimientosDTO filtro) {
            return datos.values().stream().filter(s -> s.idMedico().equals(idMedico)).toList();
        }

        @Override
        public List<PrescripcionSeguimiento> buscarPorPaciente(String dni) {
            return datos.values().stream().filter(s -> s.dniPaciente().equals(dni)).toList();
        }

        @Override
        public Optional<PrescripcionSeguimiento> buscarPorId(long id) {
            return Optional.ofNullable(datos.get(id));
        }

        @Override
        public List<PrescripcionSeguimiento> buscarActivosHasta(LocalDate limite) {
            return datos.values().stream()
                    .filter(s -> s.estado() == EstadoSeguimiento.ACTIVO && s.fechaProximaRevision() != null
                            && !s.fechaProximaRevision().isAfter(limite))
                    .toList();
        }

        @Override
        public boolean existeCiclo(long id, int numero) {
            return ciclos.stream().anyMatch(c -> c.idSeguimiento() == id && c.numeroCiclo() == numero);
        }

        @Override
        public void registrarCiclo(CicloSeguimiento ciclo) {
            ciclos.add(ciclo);
        }

        @Override
        public List<CicloSeguimiento> listarCiclos(long id) {
            return ciclos.stream().filter(c -> c.idSeguimiento() == id)
                    .sorted((a, b) -> Integer.compare(a.numeroCiclo(), b.numeroCiclo())).toList();
        }

        @Override
        public boolean actualizarAvance(long id, int revisiones, LocalDate proxima, EstadoSeguimiento estado,
                String motivo, LocalDateTime fechaFin) {
            PrescripcionSeguimiento s = datos.get(id);
            if (s == null || s.estado() != EstadoSeguimiento.ACTIVO) {
                return false;
            }
            datos.put(id, copiar(s, id, revisiones, proxima, estado, motivo, fechaFin));
            return true;
        }

        @Override
        public boolean eliminar(long id) {
            ciclos.removeIf(c -> c.idSeguimiento() == id);
            return datos.remove(id) != null;
        }

        @Override
        public boolean marcarFinalizado(long id, String motivo, LocalDateTime fechaFin) {
            PrescripcionSeguimiento s = datos.get(id);
            if (s == null || s.estado() != EstadoSeguimiento.ACTIVO) {
                return false;
            }
            datos.put(id, copiar(s, id, s.revisionesGeneradas(), null, EstadoSeguimiento.FINALIZADO, motivo, fechaFin));
            return true;
        }

        private static PrescripcionSeguimiento copiar(PrescripcionSeguimiento s, long id, int revisiones,
                LocalDate proxima, EstadoSeguimiento estado, String motivo, LocalDateTime fechaFin) {
            return new PrescripcionSeguimiento(id, s.dniPaciente(), s.idMedico(), s.idTipoPrueba(),
                    s.indicacionClinica(), s.justificacion(), s.prioridad(), s.intervaloPeriodicidad(),
                    s.unidadPeriodicidad(), s.fechaPrimeraRevision(), proxima, s.fechaFin(), s.maxRevisiones(),
                    revisiones, s.fechaPrescripcion(), estado, motivo, fechaFin);
        }
    }

    private static final class PacientesFalsos implements IPacienteService {
        int consultas;

        @Override
        public EstadoPaciente comprobar(String dni) {
            consultas++;
            if (dni.equals(DNI) || dni.equals("X1234567L")) {
                return EstadoPaciente.ACTIVO;
            }
            if (dni.equals(DNI_BAJA)) {
                return EstadoPaciente.BAJA;
            }
            throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
        }

        @Override
        public Paciente alta(Paciente paciente) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente buscar(String dni) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente modificar(Paciente paciente) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Paciente baja(String dni) {
            throw new UnsupportedOperationException();
        }
    }

    private static final class CatalogoFalso implements ICatalogoPruebas {
        @Override
        public List<TipoPrueba> listarTiposPruebaActivos() {
            return List.of(new TipoPrueba(TIPO, "TAC tórax", 20));
        }

        @Override
        public TipoPrueba obtenerTipoPrueba(int id) {
            if (id == TIPO) {
                return new TipoPrueba(TIPO, "TAC tórax", 20);
            }
            if (id == TIPO_INACTIVO) {
                return new TipoPrueba(TIPO_INACTIVO, "Inactiva", 20, "", false, false, false);
            }
            throw new SolicitudException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);
        }
    }

    private static final class SolicitudesFalsas implements ISolicitudService {
        final List<DatosSolicitud> creadas = new ArrayList<>();
        final List<String> medicos = new ArrayList<>();
        boolean fallar;

        @Override
        public Solicitud crearSolicitud(String idMedico, DatosSolicitud datos) {
            if (fallar) {
                throw new IllegalStateException("CU06 no disponible");
            }
            creadas.add(datos);
            medicos.add(idMedico);
            return new Solicitud(100 + creadas.size(), datos.dniPaciente(), idMedico, datos.idTipoPrueba(),
                    datos.indicacionClinica(), datos.justificacion(), datos.prioridad(),
                    LocalDateTime.of(2026, 12, 14, 9, 30), EstadoSolicitud.PENDIENTE_DE_CITAR, null);
        }

        @Override
        public Solicitud obtenerSolicitud(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Solicitud> buscarSolicitudes(String idMedico, FiltroSolicitudes filtro) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Solicitud> solicitudesConCita(String idMedico, String dni) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud asignarCita(long idSolicitud, long idCita) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud marcarRealizada(long idSolicitud) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Solicitud marcarCancelada(long idSolicitud) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void desasignarCita(long idCita) {
            throw new UnsupportedOperationException();
        }
    }
}
