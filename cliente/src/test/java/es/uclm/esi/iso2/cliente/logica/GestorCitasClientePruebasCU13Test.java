package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioCitas;
import es.uclm.esi.iso2.cliente.servicio.ServicioCitas;
import es.uclm.esi.iso2.comun.dominio.Cita;
import es.uclm.esi.iso2.comun.dominio.DatosCita;
import es.uclm.esi.iso2.comun.dominio.EstadoCita;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitas;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Pruebas cruzadas del CU13 en el cliente (DEC-052), diseñadas con la skill {@code pruebas-cu}.
 * Casos {@code CP-CU13-65} a {@code CP-CU13-98}.
 *
 * <p>El servidor se sustituye por {@link ServicioFalso}, un doble propio que guarda lo que recibe
 * y lanza el error que necesite cada caso (sin librerías de objetos simulados). El momento actual
 * está fijado en el miércoles 2026-12-02 a las 10:00.</p>
 */
class GestorCitasClientePruebasCU13Test {

    private static final Clock HOY = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC);

    private static final TipoPrueba T1 = new TipoPrueba(1, "Radiografía de tórax", 15);
    private static final TipoPrueba T2 = new TipoPrueba(2, "Ecografía abdominal", 30);
    private static final Recurso R2 = new Recurso(2, "Ecógrafo 1");
    private static final Recurso R4 = new Recurso(4, "TAC 1");

    private ServicioFalso servicio;
    private GestorCitasCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = new ServicioFalso();
        gestor = new GestorCitasCliente(servicio, HOY);
    }

    @AfterEach
    void tearDown() {
        gestor = null;
        servicio = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    /** Formulario nominal: paciente activo, ecografía en el ecógrafo, 09/12/2026 a las 10:00, duración del tipo. */
    private static EntradaCita nominal() {
        return new EntradaCita("12345678Z", T2, R2, "09/12/2026", "10:00", "");
    }

    /** Cita PROGRAMADA nº 5 del 09/12/2026 a las 10:00 (futura respecto a HOY). */
    private static Cita programada() {
        return new Cita(5, "12345678Z", 2, 2, LocalDateTime.of(2026, 12, 9, 10, 0), 30, EstadoCita.PROGRAMADA, "");
    }

    /** Comprueba un error de validación: mensaje, campos señalados y que no se ha llamado al servidor. */
    private void assertErrorLocal(ResultadoCitas<?> r, String mensaje, List<String> campos) {
        assertFalse(r.exito());
        assertNull(r.valor());
        assertEquals(mensaje, r.mensaje());
        assertEquals(campos, r.camposConError());
        assertFalse(r.sinConexion());
        assertTrue(servicio.llamadas.isEmpty());
    }

    /**
     * Doble de {@link ServicioCitas}: guarda lo que recibe, devuelve una cita construida con esos
     * datos y, si se le indica un código de error, lanza {@link ExcepcionServicioCitas} con él.
     */
    private static final class ServicioFalso implements ServicioCitas {
        private final List<String> llamadas = new ArrayList<>();
        private CodigoError error;
        private String detalleError;
        private List<Cita> resultadoBusqueda = List.of();

        private DatosCita datosAsignar;
        private String reprogramacion;
        private String cancelacion;
        private String busqueda;

        private void fallarCon(CodigoError codigo, String detalle) {
            this.error = codigo;
            this.detalleError = detalle;
        }

        private void registrar(String llamada) {
            llamadas.add(llamada);
            if (error != null) {
                throw new ExcepcionServicioCitas(error, detalleError);
            }
        }

        @Override
        public Cita asignar(DatosCita datos) {
            datosAsignar = datos;
            registrar("asignar");
            int duracion = datos.duracionMinutos() == null ? 30 : datos.duracionMinutos();
            return new Cita(1, datos.dniPaciente(), datos.idTipoPrueba(), datos.idRecurso(), datos.inicio(),
                    duracion, EstadoCita.PROGRAMADA, "");
        }

        @Override
        public List<Cita> buscar(String dni, LocalDate desde, LocalDate hasta, EstadoCita estado) {
            busqueda = dni + "|" + desde + "|" + hasta + "|" + estado;
            registrar("buscar");
            return resultadoBusqueda;
        }

        @Override
        public Cita reprogramar(long id, Integer idRecurso, LocalDateTime inicio, Integer duracionMinutos) {
            reprogramacion = id + "|" + idRecurso + "|" + inicio + "|" + duracionMinutos;
            registrar("reprogramar");
            return new Cita(id, "12345678Z", 2, idRecurso, inicio,
                    duracionMinutos == null ? 30 : duracionMinutos, EstadoCita.PROGRAMADA, "");
        }

        @Override
        public Cita cancelar(long id, String motivo) {
            cancelacion = id + "|" + motivo;
            registrar("cancelar");
            return programada().conEstado(EstadoCita.CANCELADA, motivo);
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            registrar("listarTiposPrueba");
            return List.of(T1, T2);
        }

        @Override
        public List<Recurso> listarRecursos() {
            registrar("listarRecursos");
            return List.of(R2, R4);
        }
    }

    // ============================================================ asignar: casos válidos

    @Test
    @DisplayName("CP-CU13-65: Asignar con datos nominales envía el DNI normalizado, une fecha y hora y deja la duración vacía")
    void cp65AsignarNominal() {
        gestor.cargarCatalogo();
        servicio.llamadas.clear();

        ResultadoCitas<Cita> r = gestor.asignar(new EntradaCita(" 12345678z ", T2, R2, "09/12/2026", "10:00", ""));

        assertTrue(r.exito());
        assertEquals(new DatosCita("12345678Z", 2, 2, LocalDateTime.of(2026, 12, 9, 10, 0), null),
                servicio.datosAsignar);
        assertEquals("Cita nº 1 asignada a 12345678Z el 09/12/2026 a las 10:00 (Ecografía abdominal, Ecógrafo 1).",
                r.mensaje());
        assertEquals(List.of(), r.camposConError());
    }

    @Test
    @DisplayName("CP-CU13-66: Asignar a un NIE a las 08:00 con duración 1 envía la duración indicada")
    void cp66AsignarLimites() {
        ResultadoCitas<Cita> r = gestor.asignar(new EntradaCita("X1234567L", T1, R4, "07/12/2026", "08:00", "1"));

        assertTrue(r.exito());
        assertEquals(new DatosCita("X1234567L", 1, 4, LocalDateTime.of(2026, 12, 7, 8, 0), 1), servicio.datosAsignar);
        assertEquals(1, r.valor().duracionMinutos());
    }

    // ============================================================ asignar: validación en el cliente (FA-01)

    @Test
    @DisplayName("CP-CU13-67: Asignar sin DNI indica que falta «DNI/NIE del paciente» y no llama al servidor")
    void cp67DniVacio() {
        EntradaCita e = new EntradaCita("", T2, R2, "09/12/2026", "10:00", "");

        assertErrorLocal(gestor.asignar(e), "Falta el campo obligatorio «DNI/NIE del paciente».",
                List.of(ProtocoloCitas.CAMPO_DNI));
    }

    @Test
    @DisplayName("CP-CU13-68: Asignar con un DNI de letra incorrecta indica que el DNI no es válido")
    void cp68DniNoValido() {
        ResultadoCitas<Cita> r = gestor.asignar(new EntradaCita("12345678A", T2, R2, "09/12/2026", "10:00", ""));

        assertFalse(r.exito());
        assertTrue(r.mensaje().startsWith("El campo «DNI/NIE del paciente» no es válido"));
        assertEquals(List.of(ProtocoloCitas.CAMPO_DNI), r.camposConError());
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU13-69: Asignar sin tipo de prueba indica que falta «Tipo de prueba»")
    void cp69TipoNulo() {
        EntradaCita e = new EntradaCita("12345678Z", null, R2, "09/12/2026", "10:00", "");

        assertErrorLocal(gestor.asignar(e), "Falta el campo obligatorio «Tipo de prueba».",
                List.of(ProtocoloCitas.CAMPO_TIPO_PRUEBA));
    }

    @Test
    @DisplayName("CP-CU13-70: Asignar sin recurso indica que falta «Recurso»")
    void cp70RecursoNulo() {
        EntradaCita e = new EntradaCita("12345678Z", T2, null, "09/12/2026", "10:00", "");

        assertErrorLocal(gestor.asignar(e), "Falta el campo obligatorio «Recurso».",
                List.of(ProtocoloCitas.CAMPO_RECURSO));
    }

    @Test
    @DisplayName("CP-CU13-71: Asignar sin fecha indica que falta «Fecha»")
    void cp71FechaVacia() {
        EntradaCita e = new EntradaCita("12345678Z", T2, R2, "", "10:00", "");

        assertErrorLocal(gestor.asignar(e), "Falta el campo obligatorio «Fecha».",
                List.of(GestorCitasCliente.CAMPO_FECHA));
    }

    @Test
    @DisplayName("CP-CU13-72: Asignar con la fecha 31/02/2026 (inexistente) indica que la fecha no es válida")
    void cp72FechaInexistente() {
        EntradaCita e = new EntradaCita("12345678Z", T2, R2, "31/02/2026", "10:00", "");

        assertErrorLocal(gestor.asignar(e), "El campo «Fecha» no es válido: debe ser una fecha dd/mm/aaaa.",
                List.of(GestorCitasCliente.CAMPO_FECHA));
    }

    @Test
    @DisplayName("CP-CU13-73: Asignar sin hora indica que falta «Hora»")
    void cp73HoraVacia() {
        EntradaCita e = new EntradaCita("12345678Z", T2, R2, "09/12/2026", "", "");

        assertErrorLocal(gestor.asignar(e), "Falta el campo obligatorio «Hora».",
                List.of(GestorCitasCliente.CAMPO_HORA));
    }

    @Test
    @DisplayName("CP-CU13-74: Asignar con la hora 25:00 indica que la hora no es válida")
    void cp74HoraNoValida() {
        EntradaCita e = new EntradaCita("12345678Z", T2, R2, "09/12/2026", "25:00", "");

        assertErrorLocal(gestor.asignar(e), "El campo «Hora» no es válido: debe ser una hora hh:mm, por ejemplo 09:30.",
                List.of(GestorCitasCliente.CAMPO_HORA));
    }

    @Test
    @DisplayName("CP-CU13-75: Asignar con duración 0 indica que la duración no es válida")
    void cp75DuracionCero() {
        EntradaCita e = new EntradaCita("12345678Z", T2, R2, "09/12/2026", "10:00", "0");

        assertErrorLocal(gestor.asignar(e),
                "El campo «Duración» no es válido: debe ser un número de minutos mayor que 0.",
                List.of(ProtocoloCitas.CAMPO_DURACION));
    }

    @Test
    @DisplayName("CP-CU13-76: Asignar con duración «abc» indica que la duración no es válida")
    void cp76DuracionNoNumerica() {
        EntradaCita e = new EntradaCita("12345678Z", T2, R2, "09/12/2026", "10:00", "abc");

        assertErrorLocal(gestor.asignar(e),
                "El campo «Duración» no es válido: debe ser un número de minutos mayor que 0.",
                List.of(ProtocoloCitas.CAMPO_DURACION));
    }

    @Test
    @DisplayName("CP-CU13-77: Asignar sin DNI ni hora informa del primer campo y señala los dos")
    void cp77VariosErrores() {
        EntradaCita e = new EntradaCita("", T2, R2, "09/12/2026", "", "");

        assertErrorLocal(gestor.asignar(e),
                "Falta el campo obligatorio «DNI/NIE del paciente». Revisa también los demás campos marcados.",
                List.of(ProtocoloCitas.CAMPO_DNI, GestorCitasCliente.CAMPO_HORA));
    }

    // ============================================================ asignar: errores del servidor

    @Test
    @DisplayName("CP-CU13-78: Si el servidor responde SOLAPE_RECURSO, el mensaje indica con qué cita choca (FA-04)")
    void cp78SolapeRecurso() {
        servicio.fallarCon(CodigoError.SOLAPE_RECURSO, "7");

        ResultadoCitas<Cita> r = gestor.asignar(nominal());

        assertFalse(r.exito());
        assertEquals("El recurso ya tiene otra cita a esa hora (choca con la cita nº 7).", r.mensaje());
        assertEquals(List.of(ProtocoloCitas.CAMPO_RECURSO, GestorCitasCliente.CAMPO_FECHA,
                GestorCitasCliente.CAMPO_HORA), r.camposConError());
    }

    @Test
    @DisplayName("CP-CU13-79: Si el servidor responde PACIENTE_DE_BAJA, lo explica y señala el DNI (FA-02)")
    void cp79PacienteDeBaja() {
        servicio.fallarCon(CodigoError.PACIENTE_DE_BAJA, ProtocoloCitas.CAMPO_DNI);

        ResultadoCitas<Cita> r = gestor.asignar(nominal());

        assertFalse(r.exito());
        assertEquals("El paciente está dado de baja: no se le pueden asignar citas.", r.mensaje());
        assertEquals(List.of(ProtocoloCitas.CAMPO_DNI), r.camposConError());
    }

    @Test
    @DisplayName("CP-CU13-80: Si el servidor responde FECHA_PASADA, señala la fecha y la hora (FA-03)")
    void cp80FechaPasada() {
        servicio.fallarCon(CodigoError.FECHA_PASADA, ProtocoloCitas.CAMPO_INICIO);

        ResultadoCitas<Cita> r = gestor.asignar(nominal());

        assertFalse(r.exito());
        assertEquals(List.of(GestorCitasCliente.CAMPO_FECHA, GestorCitasCliente.CAMPO_HORA), r.camposConError());
        assertFalse(r.sinConexion());
    }

    @Test
    @DisplayName("CP-CU13-81: Sin conexión con el servidor se informa y se marca sinConexion (FA-11)")
    void cp81SinConexion() {
        servicio.fallarCon(CodigoError.SIN_CONEXION, null);

        ResultadoCitas<Cita> r = gestor.asignar(nominal());

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertTrue(r.mensaje().startsWith("No hay conexión con el servidor"));
        assertEquals(List.of(), r.camposConError());
    }

    // ============================================================ reprogramar

    @Test
    @DisplayName("CP-CU13-82: Reprogramar una cita futura envía su id, el nuevo recurso y la nueva fecha y hora (CA-08)")
    void cp82ReprogramarNominal() {
        gestor.cargarCatalogo();

        ResultadoCitas<Cita> r = gestor.reprogramar(programada(),
                new EntradaCita(null, null, R4, "10/12/2026", "11:00", ""));

        assertTrue(r.exito());
        assertEquals("5|4|2026-12-10T11:00|null", servicio.reprogramacion);
        assertEquals("Cita nº 5 reprogramada al 10/12/2026 a las 11:00 (TAC 1).", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU13-83: Reprogramar una cita cancelada se rechaza sin llamar al servidor (FA-08)")
    void cp83ReprogramarCancelada() {
        Cita cancelada = programada().conEstado(EstadoCita.CANCELADA, "Anulada");

        assertErrorLocal(gestor.reprogramar(cancelada, new EntradaCita(null, null, R4, "10/12/2026", "11:00", "")),
                MensajesCitas.mensaje(CodigoError.CITA_NO_MODIFICABLE, null), List.of());
    }

    @Test
    @DisplayName("CP-CU13-84: Reprogramar una cita que empieza justo ahora se rechaza sin llamar al servidor (RN-08)")
    void cp84ReprogramarYaEmpezada() {
        Cita ahora = new Cita(5, "12345678Z", 2, 2, LocalDateTime.of(2026, 12, 2, 10, 0), 30,
                EstadoCita.PROGRAMADA, "");

        assertFalse(gestor.puedeModificar(ahora));
        assertErrorLocal(gestor.reprogramar(ahora, new EntradaCita(null, null, R4, "10/12/2026", "11:00", "")),
                MensajesCitas.mensaje(CodigoError.CITA_NO_MODIFICABLE, null), List.of());
    }

    @Test
    @DisplayName("CP-CU13-85: Reprogramar sin hora indica que falta «Hora» y no llama al servidor")
    void cp85ReprogramarSinHora() {
        assertErrorLocal(gestor.reprogramar(programada(), new EntradaCita(null, null, R4, "10/12/2026", "", "")),
                "Falta el campo obligatorio «Hora».", List.of(GestorCitasCliente.CAMPO_HORA));
    }

    @Test
    @DisplayName("CP-CU13-86: Si el servidor responde CAMPO_NO_VALIDO (inicio), se señalan la fecha y la hora")
    void cp86ReprogramarInicioNoValido() {
        servicio.fallarCon(CodigoError.CAMPO_NO_VALIDO, ProtocoloCitas.CAMPO_INICIO);

        ResultadoCitas<Cita> r = gestor.reprogramar(programada(),
                new EntradaCita(null, null, R4, "10/12/2026", "11:00", ""));

        assertFalse(r.exito());
        assertEquals("El campo «Fecha y hora» no es válido: debe ser un valor válido.", r.mensaje());
        assertEquals(List.of(GestorCitasCliente.CAMPO_FECHA, GestorCitasCliente.CAMPO_HORA), r.camposConError());
    }

    // ============================================================ cancelar

    @Test
    @DisplayName("CP-CU13-87: Cancelar con un motivo rodeado de espacios lo envía recortado (CA-10)")
    void cp87CancelarNominal() {
        ResultadoCitas<Cita> r = gestor.cancelar(programada(), "  Viaje  ");

        assertTrue(r.exito());
        assertEquals("5|Viaje", servicio.cancelacion);
        assertEquals("Cita nº 5 cancelada.", r.mensaje());
        assertEquals(EstadoCita.CANCELADA, r.valor().estado());
    }

    @Test
    @DisplayName("CP-CU13-88: Cancelar con un motivo de 255 caracteres se acepta")
    void cp88CancelarMotivo255() {
        String motivo = "m".repeat(255);

        ResultadoCitas<Cita> r = gestor.cancelar(programada(), motivo);

        assertTrue(r.exito());
        assertEquals("5|" + motivo, servicio.cancelacion);
    }

    @Test
    @DisplayName("CP-CU13-89: Cancelar sin motivo indica que falta «Motivo de la cancelación» (FA-09)")
    void cp89CancelarSinMotivo() {
        assertErrorLocal(gestor.cancelar(programada(), ""),
                "Falta el campo obligatorio «Motivo de la cancelación».", List.of(ProtocoloCitas.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU13-90: Cancelar con un motivo de 256 caracteres indica que no es válido")
    void cp90CancelarMotivo256() {
        assertErrorLocal(gestor.cancelar(programada(), "m".repeat(256)),
                "El campo «Motivo de la cancelación» no es válido: debe ser un texto de hasta 255 caracteres.",
                List.of(ProtocoloCitas.CAMPO_MOTIVO));
    }

    @Test
    @DisplayName("CP-CU13-91: Cancelar una cita ya cancelada se rechaza sin llamar al servidor (FA-08)")
    void cp91CancelarYaCancelada() {
        Cita cancelada = programada().conEstado(EstadoCita.CANCELADA, "Anulada");

        assertErrorLocal(gestor.cancelar(cancelada, "Otro motivo"),
                MensajesCitas.mensaje(CodigoError.CITA_NO_MODIFICABLE, null), List.of());
    }

    // ============================================================ buscar (CA-12)

    @Test
    @DisplayName("CP-CU13-92: Buscar sin filtros y sin resultados informa de que no hay citas (FA-06)")
    void cp92BuscarSinResultados() {
        ResultadoCitas<List<Cita>> r = gestor.buscar("", "", "", null);

        assertTrue(r.exito());
        assertEquals("null|null|null|null", servicio.busqueda);
        assertEquals("No hay ninguna cita con esos filtros.", r.mensaje());
        assertTrue(r.valor().isEmpty());
    }

    @Test
    @DisplayName("CP-CU13-93: Buscar por DNI normalizado, un solo día y estado con 1 resultado")
    void cp93BuscarUnResultado() {
        servicio.resultadoBusqueda = List.of(programada());

        ResultadoCitas<List<Cita>> r = gestor.buscar(" 12345678z ", "09/12/2026", "09/12/2026", EstadoCita.PROGRAMADA);

        assertTrue(r.exito());
        assertEquals("12345678Z|2026-12-09|2026-12-09|PROGRAMADA", servicio.busqueda);
        assertEquals("Se ha encontrado 1 cita.", r.mensaje());
        assertEquals(List.of(programada()), r.valor());
    }

    @Test
    @DisplayName("CP-CU13-94: Buscar con 2 resultados indica cuántas citas hay")
    void cp94BuscarVariosResultados() {
        Cita otra = new Cita(6, "X1234567L", 1, 4, LocalDateTime.of(2026, 12, 10, 9, 0), 15,
                EstadoCita.PROGRAMADA, "");
        servicio.resultadoBusqueda = List.of(programada(), otra);

        ResultadoCitas<List<Cita>> r = gestor.buscar("", "", "", null);

        assertEquals("Se han encontrado 2 citas.", r.mensaje());
        assertEquals(2, r.valor().size());
    }

    @Test
    @DisplayName("CP-CU13-95: Buscar con un DNI no válido señala el DNI y no llama al servidor")
    void cp95BuscarDniNoValido() {
        ResultadoCitas<List<Cita>> r = gestor.buscar("12345678A", "", "", null);

        assertFalse(r.exito());
        assertTrue(r.mensaje().startsWith("El campo «DNI/NIE del paciente» no es válido"));
        assertEquals(List.of(ProtocoloCitas.CAMPO_DNI), r.camposConError());
        assertTrue(servicio.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU13-96: Buscar con «Desde» en formato ISO (2026-12-09) indica que no es válido")
    void cp96BuscarDesdeFormatoIncorrecto() {
        assertErrorLocal(gestor.buscar("", "2026-12-09", "", null),
                "El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa.", List.of(ProtocoloCitas.CAMPO_DESDE));
    }

    @Test
    @DisplayName("CP-CU13-97: Buscar con «Hasta» anterior a «Desde» señala «Hasta»")
    void cp97BuscarRangoInvertido() {
        assertErrorLocal(gestor.buscar("", "10/12/2026", "09/12/2026", null),
                "El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                List.of(ProtocoloCitas.CAMPO_HASTA));
    }

    // ============================================================ catálogo

    @Test
    @DisplayName("CP-CU13-98: Cargar el catálogo pide tipos y recursos y lo deja disponible")
    void cp98CargarCatalogo() {
        assertEquals(Catalogo.VACIO, gestor.catalogo());

        ResultadoCitas<Catalogo> r = gestor.cargarCatalogo();

        assertTrue(r.exito());
        assertEquals(List.of("listarTiposPrueba", "listarRecursos"), servicio.llamadas);
        assertEquals(new Catalogo(List.of(T1, T2), List.of(R2, R4)), gestor.catalogo());
        assertEquals("TAC 1", gestor.catalogo().nombreRecurso(4));
    }
}
