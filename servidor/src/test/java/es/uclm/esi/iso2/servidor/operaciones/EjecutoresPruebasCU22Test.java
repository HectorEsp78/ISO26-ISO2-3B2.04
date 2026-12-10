package es.uclm.esi.iso2.servidor.operaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CampoPaciente;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.CitaException;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.pacientes.IPacienteService;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas cruzadas de CU22 (DEC-052) sobre los ejecutores que hacen la operación real al confirmar.
 * CU12 y CU13 se simulan con clases propias que apuntan cada llamada (sin Mockito).
 */
class EjecutoresPruebasCU22Test {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 11, 9, 0);

    private CitasSimuladas citas;
    private PacientesSimulados pacientes;

    /** CU13 simulado: citas en memoria; apunta las llamadas y puede fallar. */
    private static final class CitasSimuladas implements ICitaService {
        final Map<Long, Cita> citas = new LinkedHashMap<>();
        final List<String> llamadas = new ArrayList<>();
        long idQueFalla = -1;
        CitaException falloAlAsignar;
        DatosCita asignada;

        void anadir(long id, int recurso, LocalDateTime inicio, int duracion) {
            citas.put(id, new Cita(id, "12345678Z", 1, recurso, inicio, duracion, EstadoCita.PROGRAMADA, ""));
        }

        @Override
        public Cita asignarCita(DatosCita datos) {
            llamadas.add("asignar");
            asignada = datos;
            if (falloAlAsignar != null) {
                throw falloAlAsignar;
            }
            return new Cita(15, datos.dniPaciente(), datos.idTipoPrueba(), datos.idRecurso(), datos.inicio(), 30,
                    EstadoCita.PROGRAMADA, "");
        }

        @Override
        public Cita obtenerCita(long id) {
            Cita c = citas.get(id);
            if (c == null) {
                throw new CitaException(CodigoError.CITA_NO_ENCONTRADA);
            }
            return c;
        }

        @Override
        public Cita reprogramarCita(long id, Integer idRecurso, LocalDateTime inicio, Integer duracionMinutos) {
            llamadas.add("reprogramar " + id + " " + idRecurso + " " + inicio + " " + duracionMinutos);
            if (id == idQueFalla) {
                throw new CitaException(CodigoError.SOLAPE_RECURSO, "idRecurso");
            }
            Cita c = citas.get(id);
            Cita nueva = new Cita(id, c.dniPaciente(), c.idTipoPrueba(), idRecurso == null ? c.idRecurso() : idRecurso,
                    inicio == null ? c.inicio() : inicio, duracionMinutos == null ? c.duracionMinutos() : duracionMinutos,
                    c.estado(), c.motivoCancelacion());
            citas.put(id, nueva);
            return nueva;
        }

        @Override
        public List<Cita> buscarCitas(String dni, LocalDate desde, LocalDate hasta, EstadoCita estado) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita cancelarCita(long id, String motivo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Recurso> listarRecursos() {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita marcarRealizada(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Cita marcarCancelada(long id, String motivo) {
            throw new UnsupportedOperationException();
        }

        @Override
        public int cancelarCitasPendientes(String dni, String motivo) {
            throw new UnsupportedOperationException();
        }
    }

    /** CU12 simulado: guarda el paciente recibido y puede fallar. */
    private static final class PacientesSimulados implements IPacienteService {
        Paciente recibido;
        PacienteException fallo;

        @Override
        public Paciente alta(Paciente paciente) {
            recibido = paciente;
            if (fallo != null) {
                throw fallo;
            }
            return paciente.normalizado();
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

        @Override
        public EstadoPaciente comprobar(String dni) {
            throw new UnsupportedOperationException();
        }
    }

    @BeforeEach
    void preparar() {
        citas = new CitasSimuladas();
        pacientes = new PacientesSimulados();
    }

    private String reprogramar(String lote) {
        return new EjecutorReprogramarCitas(citas).ejecutar(Map.of("citas", lote));
    }

    private static void esperaError(Executable accion, CodigoError codigo, String detalle) {
        OperacionEnCursoException e = assertThrows(OperacionEnCursoException.class, accion);
        assertEquals(codigo, e.codigo());
        assertEquals(detalle, e.detalle());
    }

    private static Map<String, String> datosCita(String idRecurso, String inicio) {
        Map<String, String> d = new LinkedHashMap<>();
        d.put("dni", "12345678Z");
        d.put("idTipoPrueba", "1");
        d.put("idRecurso", idRecurso);
        d.put("inicio", inicio);
        return d;
    }

    // ---- Válidos ----

    @Test
    @DisplayName("CP-CU22-116: lote de 3 citas con huecos vacíos y una línea en blanco: lo vacío no cambia (CEV-18..20)")
    void loteCorrecto() {
        citas.anadir(15, 1, T, 20);
        citas.anadir(16, 1, T.plusHours(1), 20);
        citas.anadir(17, 1, T.plusHours(2), 20);
        String resultado = reprogramar("15,3,2026-12-12T09:00,30\n\n16,,2026-12-12T10:00,\n17,4,,");
        assertEquals("3 citas reprogramadas", resultado);
        assertEquals(List.of("reprogramar 15 3 2026-12-12T09:00 30", "reprogramar 16 null 2026-12-12T10:00 null",
                "reprogramar 17 4 null null"), citas.llamadas);
        assertEquals(1, citas.citas.get(16L).idRecurso());
        assertEquals(20, citas.citas.get(16L).duracionMinutos());
        assertEquals(T.plusHours(2), citas.citas.get(17L).inicio());
    }

    @Test
    @DisplayName("CP-CU22-117: lote de una sola línea → «1 cita reprogramada» (AVL-V7)")
    void loteDeUnaLinea() {
        citas.anadir(15, 1, T, 20);
        assertEquals("1 cita reprogramada", reprogramar("15,2,,"));
    }

    @Test
    @DisplayName("CP-CU22-118: programar una cita sin duración pasa la duración nula a CU13 (CEV-21)")
    void programarCita() {
        String resultado = new EjecutorProgramarCita(citas).ejecutar(datosCita("2", "2026-12-11T09:30"));
        assertEquals("Cita 15 programada", resultado);
        assertEquals("12345678Z", citas.asignada.dniPaciente());
        assertEquals(1, citas.asignada.idTipoPrueba());
        assertEquals(2, citas.asignada.idRecurso());
        assertEquals(LocalDateTime.of(2026, 12, 11, 9, 30), citas.asignada.inicio());
        assertNull(citas.asignada.duracionMinutos());
    }

    @Test
    @DisplayName("CP-CU22-119: el alta pasa los 9 datos a CU12 → «Paciente 12345678Z dado de alta» (CEV-22)")
    void altaPaciente() {
        Map<String, String> d = new LinkedHashMap<>();
        d.put("dni", "12345678z");
        d.put("tarjetaSanitaria", "ABCD123456789012");
        d.put("nombre", "Ana");
        d.put("apellidos", "López Gómez");
        d.put("fechaNacimiento", "1990-05-01");
        d.put("sexo", "MUJER");
        d.put("telefono", "600123456");
        d.put("correo", "ana@correo.es");
        d.put("direccion", "C/ Mayor 3");
        assertEquals("Paciente 12345678Z dado de alta", new EjecutorAltaPaciente(pacientes).ejecutar(d));
        Paciente p = pacientes.recibido;
        assertEquals(List.of("12345678z", "ABCD123456789012", "Ana", "López Gómez", "1990-05-01", "MUJER",
                "600123456", "ana@correo.es", "C/ Mayor 3"),
                List.of(p.dni(), p.tarjetaSanitaria(), p.nombre(), p.apellidos(), p.fechaNacimiento(), p.sexo(),
                        p.telefono(), p.correo(), p.direccion()));
    }

    // ---- Inválidos ----

    @Test
    @DisplayName("CP-CU22-150: si CU13 rechaza la 2.ª cita, error en citas:2 y la 1.ª vuelve a como estaba (RN-07, CA-06)")
    void loteSeDeshace() {
        citas.anadir(15, 1, T, 20);
        citas.anadir(16, 1, T.plusHours(1), 20);
        citas.anadir(17, 1, T.plusHours(2), 20);
        citas.idQueFalla = 16;
        esperaError(() -> reprogramar("15,3,2026-12-12T09:00,30\n16,3,2026-12-12T10:00,\n17,3,,"),
                CodigoError.SOLAPE_RECURSO, "citas:2");
        assertEquals(List.of("reprogramar 15 3 2026-12-12T09:00 30", "reprogramar 16 3 2026-12-12T10:00 null",
                "reprogramar 15 1 " + T + " 20"), citas.llamadas);
        Cita primera = citas.citas.get(15L);
        assertEquals(List.of(1, T, 20), List.of(primera.idRecurso(), primera.inicio(), primera.duracionMinutos()));
    }

    @Test
    @DisplayName("CP-CU22-151: una línea con 3 partes → CAMPO_NO_VALIDO en citas:2 y no se toca ninguna cita (CEI-17)")
    void lineaConTresPartes() {
        citas.anadir(15, 1, T, 20);
        citas.anadir(16, 1, T, 20);
        esperaError(() -> reprogramar("15,2,2026-12-12T09:00,20\n16,2,2026-12-12T09:00"),
                CodigoError.CAMPO_NO_VALIDO, "citas:2");
        assertTrue(citas.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-152: una línea con solo el id → CAMPO_OBLIGATORIO en citas:1 (CEI-18)")
    void lineaSoloId() {
        esperaError(() -> reprogramar("15,,,"), CodigoError.CAMPO_OBLIGATORIO, "citas:1");
    }

    @Test
    @DisplayName("CP-CU22-153: id no numérico o fecha mal escrita → CAMPO_NO_VALIDO en citas:1 (CEI-19)")
    void lineaMalEscrita() {
        esperaError(() -> reprogramar("x,2,2026-12-10T09:30,20"), CodigoError.CAMPO_NO_VALIDO, "citas:1");
        esperaError(() -> reprogramar("15,2,10/12/2026,20"), CodigoError.CAMPO_NO_VALIDO, "citas:1");
    }

    @Test
    @DisplayName("CP-CU22-154: una cita que no existe → CITA_NO_ENCONTRADA en citas:1 (CEI-20)")
    void citaInexistente() {
        esperaError(() -> reprogramar("99,2,,"), CodigoError.CITA_NO_ENCONTRADA, "citas:1");
        assertTrue(citas.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-155: lote vacío o solo con líneas en blanco → CAMPO_OBLIGATORIO en citas (AVL-I7)")
    void loteVacio() {
        esperaError(() -> reprogramar(""), CodigoError.CAMPO_OBLIGATORIO, "citas");
        esperaError(() -> reprogramar("\n   \n"), CodigoError.CAMPO_OBLIGATORIO, "citas");
        esperaError(() -> new EjecutorReprogramarCitas(citas).ejecutar(Map.of()), CodigoError.CAMPO_OBLIGATORIO,
                "citas");
    }

    @Test
    @DisplayName("CP-CU22-156: idRecurso no numérico o inicio mal escrito → CAMPO_NO_VALIDO y CU13 no se llama (CEI-21, CEI-22)")
    void programarDatosMalEscritos() {
        EjecutorProgramarCita ejecutor = new EjecutorProgramarCita(citas);
        esperaError(() -> ejecutor.ejecutar(datosCita("dos", "2026-12-11T09:30")), CodigoError.CAMPO_NO_VALIDO,
                "idRecurso");
        esperaError(() -> ejecutor.ejecutar(datosCita("2", "10/12/2026 9:30")), CodigoError.CAMPO_NO_VALIDO,
                "inicio");
        assertTrue(citas.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU22-157: si CU13 rechaza la cita se devuelve su código y detalle (CEI-23)")
    void programarRechazada() {
        citas.falloAlAsignar = new CitaException(CodigoError.SOLAPE_RECURSO, "idRecurso");
        esperaError(() -> new EjecutorProgramarCita(citas).ejecutar(datosCita("2", "2026-12-11T09:30")),
                CodigoError.SOLAPE_RECURSO, "idRecurso");
    }

    @Test
    @DisplayName("CP-CU22-158: si CU12 rechaza el alta → DNI_DUPLICADO en dni (CEI-24)")
    void altaRechazada() {
        pacientes.fallo = new PacienteException(CodigoError.DNI_DUPLICADO, CampoPaciente.DNI);
        esperaError(() -> new EjecutorAltaPaciente(pacientes).ejecutar(Map.of("dni", "12345678Z")),
                CodigoError.DNI_DUPLICADO, "dni");
    }
}
