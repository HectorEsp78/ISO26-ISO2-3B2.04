package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.AltaListaEsperaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.AsignarHuecoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.CambiarPrioridadRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.FiltroListaEsperaDTO;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RetirarEntradaRequestDTO;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU15 sobre {@link ServicioListasEsperaEnMemoria} (modo sin servidor,
 * DEC-059): debe aplicar las mismas reglas que el servidor real. Casos CP-CU15-01, 05, 09..49 con
 * los mismos valores que las pruebas del servicio del servidor. El momento actual está fijado en
 * el miércoles 2026-12-02 a las 10:00.
 */
class ServicioListasEsperaEnMemoriaPruebasCU15Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 2, 10, 0);
    private static final LocalDate JUEVES = LocalDate.of(2026, 12, 3);
    private static final String ACTIVO = "12345678Z";
    private static final String OTRO_ACTIVO = "X1234567L";
    private static final String DE_BAJA = "87654321X";

    private ServicioListasEsperaEnMemoria servicio;

    private static Solicitud solicitud(long id, String dni, int tipo, Prioridad prioridad, EstadoSolicitud estado) {
        return new Solicitud(id, dni, "med1", tipo, "Indicación", "Justificación", prioridad, AHORA.minusDays(1), estado, null);
    }

    @BeforeEach
    void setUp() {
        servicio = new ServicioListasEsperaEnMemoria(
                Map.of(ACTIVO, EstadoPaciente.ACTIVO, OTRO_ACTIVO, EstadoPaciente.ACTIVO, DE_BAJA, EstadoPaciente.BAJA),
                List.of(
                        solicitud(45, ACTIVO, 5, Prioridad.URGENTE, EstadoSolicitud.PENDIENTE_DE_CITAR),
                        solicitud(46, OTRO_ACTIVO, 2, Prioridad.PREFERENTE, EstadoSolicitud.PENDIENTE_DE_CITAR),
                        solicitud(47, ACTIVO, 1, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR),
                        solicitud(48, ACTIVO, 1, Prioridad.ORDINARIO, EstadoSolicitud.CITADA),
                        solicitud(49, DE_BAJA, 1, Prioridad.ORDINARIO, EstadoSolicitud.PENDIENTE_DE_CITAR)),
                HOY);
    }

    private static void assertError(CodigoError codigo, String detalle, Runnable accion) {
        ExcepcionServicioListasEspera e = assertThrows(ExcepcionServicioListasEspera.class, accion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    private EntradaListaEspera registrar(long solicitud) {
        return servicio.registrarEntrada(new AltaListaEsperaRequestDTO(solicitud, null, ""));
    }

    @Test
    @DisplayName("CP-CU15-09/12: registrar crea la entrada EN_ESPERA con la fecha del reloj; sin prioridad usa la de la solicitud")
    void registrar() {
        EntradaListaEspera e = servicio.registrarEntrada(new AltaListaEsperaRequestDTO(46L, null, " obs "));
        assertEquals(Prioridad.PREFERENTE, e.prioridad());
        assertEquals(EstadoListaEspera.EN_ESPERA, e.estado());
        assertEquals(AHORA, e.fechaEntrada());
        assertEquals("obs", e.observaciones());
        assertEquals(OTRO_ACTIVO, e.dniPaciente());
        assertEquals(2, e.idTipoPrueba());
        assertEquals(Prioridad.ORDINARIO,
                servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, Prioridad.ORDINARIO, "")).prioridad());
    }

    @Test
    @DisplayName("CP-CU15-13/19: sin solicitud se rechaza con CAMPO_OBLIGATORIO y 501 caracteres de observaciones con CAMPO_NO_VALIDO (500 es válido)")
    void registrarCamposNoValidos() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idSolicitud", () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(null, null, "")));
        assertError(CodigoError.CAMPO_NO_VALIDO, "observaciones",
                () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, "x".repeat(501))));
        assertEquals("x".repeat(500),
                servicio.registrarEntrada(new AltaListaEsperaRequestDTO(45L, null, "x".repeat(500))).observaciones());
    }

    @Test
    @DisplayName("CP-CU15-14: un identificador de solicitud 0 o negativo se rechaza con CAMPO_NO_VALIDO en idSolicitud, igual que en el servidor")
    void registrarSolicitudNoPositiva() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "idSolicitud", () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(0L, null, "")));
        assertError(CodigoError.CAMPO_NO_VALIDO, "idSolicitud", () -> servicio.registrarEntrada(new AltaListaEsperaRequestDTO(-3L, null, "")));
    }

    @Test
    @DisplayName("CP-CU15-15/16/17/18: solicitud inexistente, no pendiente, paciente de baja o ya en espera se rechazan con su código (FA-02, FA-03)")
    void registrarErroresDeNegocio() {
        assertError(CodigoError.SOLICITUD_NO_ENCONTRADA, null, () -> registrar(999));
        assertError(CodigoError.SOLICITUD_NO_MODIFICABLE, null, () -> registrar(48));
        assertError(CodigoError.PACIENTE_DE_BAJA, "dniPaciente", () -> registrar(49));
        registrar(45);
        assertError(CodigoError.ENTRADA_ESPERA_DUPLICADA, "45", () -> registrar(45));
    }

    @Test
    @DisplayName("CP-CU15-01..06: buscar ordena por prioridad y antigüedad y filtra por tipo, prioridad, estado y DNI")
    void buscar() {
        EntradaListaEspera ordinaria = registrar(47);
        EntradaListaEspera urgente = registrar(45);
        EntradaListaEspera preferente = registrar(46);
        assertEquals(List.of(urgente.id(), preferente.id(), ordinaria.id()),
                servicio.buscarEntradas(null).stream().map(EntradaListaEspera::id).toList());
        assertEquals(List.of(preferente.id()), servicio.buscarEntradas(new FiltroListaEsperaDTO(2, null, null, null))
                .stream().map(EntradaListaEspera::id).toList());
        assertEquals(List.of(ordinaria.id()), servicio.buscarEntradas(new FiltroListaEsperaDTO(null, Prioridad.ORDINARIO, null, null))
                .stream().map(EntradaListaEspera::id).toList());
        assertEquals(List.of(urgente.id(), ordinaria.id()), servicio.buscarEntradas(new FiltroListaEsperaDTO(null, null, null, " 12345678z "))
                .stream().map(EntradaListaEspera::id).toList());
        servicio.retirarEntrada(new RetirarEntradaRequestDTO(ordinaria.id(), "Motivo"));
        assertEquals(List.of(ordinaria.id()), servicio.buscarEntradas(new FiltroListaEsperaDTO(null, null, EstadoListaEspera.RETIRADA, null))
                .stream().map(EntradaListaEspera::id).toList());
        assertEquals(List.of(), servicio.buscarEntradas(new FiltroListaEsperaDTO(3, null, null, null)));
    }

    @Test
    @DisplayName("CP-CU15-20/22/23/24/25: cambiar la prioridad conserva la fecha, exige motivo de 1 a 255 caracteres y una prioridad distinta")
    void cambiarPrioridad() {
        EntradaListaEspera e = registrar(47);
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo", () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, "  ")));
        assertError(CodigoError.CAMPO_NO_VALIDO, "motivo", () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, "m".repeat(256))));
        assertError(CodigoError.PRIORIDAD_SIN_CAMBIO, null, () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.ORDINARIO, "Motivo")));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "prioridad", () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), null, "Motivo")));
        EntradaListaEspera cambiada = servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.URGENTE, "m".repeat(255)));
        assertEquals(Prioridad.URGENTE, cambiada.prioridad());
        assertEquals(e.fechaEntrada(), cambiada.fechaEntrada());
    }

    @Test
    @DisplayName("CP-CU15-26/27: entrada inexistente, asignada o retirada se rechaza igual en cambiar, consultar huecos, asignar y retirar (FA-06, RN-09)")
    void entradaNoModificable() {
        assertError(CodigoError.ENTRADA_ESPERA_NO_ENCONTRADA, null, () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(999, "Motivo")));
        EntradaListaEspera e = registrar(45);
        servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "Motivo"));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "Otra vez")));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.cambiarPrioridad(new CambiarPrioridadRequestDTO(e.id(), Prioridad.PREFERENTE, "Motivo")));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES));
        assertError(CodigoError.ENTRADA_ESPERA_NO_MODIFICABLE, null, () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), null)));
    }

    @Test
    @DisplayName("CP-CU15-28/29/30: huecos de 08:00 a 20:00 en días laborables, sin los ocupados por citas del recurso o del paciente; fin de semana vacío (FA-07)")
    void consultarHuecos() {
        EntradaListaEspera e = registrar(46); // ecografía, 30 min, paciente OTRO_ACTIVO
        servicio.anadirCitaExistente(new Cita(0, ACTIVO, 2, 1, JUEVES.atTime(9, 0), 30, EstadoCita.PROGRAMADA, ""));
        servicio.anadirCitaExistente(new Cita(0, OTRO_ACTIVO, 2, 2, JUEVES.atTime(10, 0), 30, EstadoCita.PROGRAMADA, ""));
        servicio.anadirCitaExistente(new Cita(0, ACTIVO, 2, 2, JUEVES.atTime(11, 0), 30, EstadoCita.PROGRAMADA, ""));
        List<HuecoDisponibleDTO> huecos = servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES);
        assertEquals(22, huecos.size());
        assertFalse(huecos.stream().anyMatch(h -> h.inicio().equals(JUEVES.atTime(9, 0))));
        assertFalse(huecos.stream().anyMatch(h -> h.inicio().equals(JUEVES.atTime(10, 0))));
        assertTrue(huecos.stream().anyMatch(h -> h.inicio().equals(JUEVES.atTime(11, 0))));
        assertEquals(List.of(), servicio.consultarHuecos(e.id(), 1, LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 6)));
    }

    @Test
    @DisplayName("CP-CU15-28: el día de hoy solo se ofrecen huecos posteriores a la hora actual")
    void huecosSoloFuturos() {
        EntradaListaEspera e = registrar(46);
        List<HuecoDisponibleDTO> huecos = servicio.consultarHuecos(e.id(), 1, AHORA.toLocalDate(), AHORA.toLocalDate());
        assertEquals(AHORA.withMinute(30), huecos.get(0).inicio());
        assertEquals(19, huecos.size());
    }

    @Test
    @DisplayName("CP-CU15-31/32/33: recurso inexistente, fechas nulas y hasta anterior a desde se rechazan con su campo")
    void consultarHuecosCamposNoValidos() {
        EntradaListaEspera e = registrar(46);
        assertError(CodigoError.CAMPO_NO_VALIDO, "idRecurso", () -> servicio.consultarHuecos(e.id(), 77, JUEVES, JUEVES));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "desde", () -> servicio.consultarHuecos(e.id(), 1, null, JUEVES));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "hasta", () -> servicio.consultarHuecos(e.id(), 1, JUEVES, null));
        assertError(CodigoError.CAMPO_NO_VALIDO, "hasta", () -> servicio.consultarHuecos(e.id(), 1, JUEVES, JUEVES.minusDays(1)));
    }

    @Test
    @DisplayName("CP-CU15-34: asignar crea la cita, deja la solicitud CITADA (ya no se puede registrar) y la entrada ASIGNADA (RN-07)")
    void asignarHueco() {
        EntradaListaEspera e = registrar(45);
        AsignacionHuecoResponseDTO r = servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 45));
        assertEquals(EstadoListaEspera.ASIGNADA, r.entrada().estado());
        assertEquals(Long.valueOf(r.cita().id()), r.entrada().idCitaAsignada());
        assertEquals(ACTIVO, r.cita().dniPaciente());
        assertEquals(EstadoCita.PROGRAMADA, r.cita().estado());
        assertEquals(45, r.cita().duracionMinutos());
        assertError(CodigoError.SOLICITUD_NO_MODIFICABLE, null, () -> registrar(45));
    }

    @Test
    @DisplayName("CP-CU15-35/36: sin duración usa la del tipo de prueba y una duración 0 o negativa se rechaza con CAMPO_NO_VALIDO")
    void asignarHuecoDuracion() {
        EntradaListaEspera e = registrar(45);
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), 0)));
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), -1)));
        assertEquals(45, servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 0), null)).cita().duracionMinutos());
    }

    @Test
    @DisplayName("CP-CU15-37/38/39/40: fecha pasada, fuera de horario y solape de recurso o de paciente se rechazan y la entrada sigue EN_ESPERA (FA-08)")
    void asignarHuecoErroresDeCita() {
        EntradaListaEspera e = registrar(45);
        assertError(CodigoError.FECHA_PASADA, "inicio", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, AHORA.minusHours(1), null)));
        assertError(CodigoError.FUERA_DE_HORARIO, "inicio", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(21, 0), null)));
        assertError(CodigoError.FUERA_DE_HORARIO, "inicio", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, LocalDate.of(2026, 12, 5).atTime(10, 0), null)));
        servicio.anadirCitaExistente(new Cita(0, OTRO_ACTIVO, 5, 1, JUEVES.atTime(10, 0), 45, EstadoCita.PROGRAMADA, ""));
        ExcepcionServicioListasEspera recurso = assertThrows(ExcepcionServicioListasEspera.class,
                () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, JUEVES.atTime(10, 15), null)));
        assertEquals(CodigoError.SOLAPE_RECURSO, recurso.codigo());
        servicio.anadirCitaExistente(new Cita(0, ACTIVO, 1, 3, JUEVES.atTime(15, 0), 15, EstadoCita.PROGRAMADA, ""));
        ExcepcionServicioListasEspera paciente = assertThrows(ExcepcionServicioListasEspera.class,
                () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 2, JUEVES.atTime(15, 0), null)));
        assertEquals(CodigoError.SOLAPE_PACIENTE, paciente.codigo());
        assertEquals(EstadoListaEspera.EN_ESPERA, servicio.buscarEntradas(null).get(0).estado());
    }

    @Test
    @DisplayName("CP-CU15-34: campos obligatorios al asignar (petición, recurso, inicio) y recurso inexistente")
    void asignarHuecoCamposObligatorios() {
        EntradaListaEspera e = registrar(45);
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idEntrada", () -> servicio.asignarHueco(null));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idRecurso", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), null, JUEVES.atTime(10, 0), null)));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "inicio", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 1, null, null)));
        assertError(CodigoError.CAMPO_NO_VALIDO, "idRecurso", () -> servicio.asignarHueco(new AsignarHuecoRequestDTO(e.id(), 77, JUEVES.atTime(10, 0), null)));
    }

    @Test
    @DisplayName("CP-CU15-43/44: retirar exige motivo de 1 a 255 caracteres, lo guarda recortado y deja la entrada RETIRADA con la fecha del reloj (RN-08)")
    void retirar() {
        EntradaListaEspera e = registrar(45);
        assertError(CodigoError.CAMPO_OBLIGATORIO, "motivo", () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), " ")));
        assertError(CodigoError.CAMPO_NO_VALIDO, "motivo", () -> servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "m".repeat(256))));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idEntrada", () -> servicio.retirarEntrada(null));
        EntradaListaEspera retirada = servicio.retirarEntrada(new RetirarEntradaRequestDTO(e.id(), "  No acude "));
        assertEquals("No acude", retirada.motivoRetirada());
        assertEquals(EstadoListaEspera.RETIRADA, retirada.estado());
        assertEquals(AHORA, retirada.fechaResolucion());
        registrar(45);
    }

    @Test
    @DisplayName("CP-CU15-49: el servicio de ejemplo trae entradas en espera y los catálogos de CU13")
    void datosDeEjemplo() {
        ServicioListasEsperaEnMemoria ejemplo = ServicioListasEsperaEnMemoria.conDatosDeEjemplo();
        assertEquals(3, ejemplo.buscarEntradas(null).size());
        assertEquals(5, ejemplo.listarTiposPrueba().size());
        assertEquals(5, ejemplo.listarRecursos().size());
    }
}
