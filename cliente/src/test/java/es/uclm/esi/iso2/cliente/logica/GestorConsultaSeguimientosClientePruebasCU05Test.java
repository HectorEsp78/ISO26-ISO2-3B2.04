package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioConsultaSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.IServicioConsultaSeguimientos;
import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.EstadoRevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.EstadoSolicitud;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.RevisionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.SeguimientoPaciente;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConsultaSeguimientos;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Pruebas cruzadas del CU05 en la lógica del cliente ({@link GestorConsultaSeguimientosCliente}) y en
 * los formatos de la pantalla ({@link FormatosConsultaSeguimientos}).
 *
 * <p>Casos {@code CP-CU05-137} a {@code CP-CU05-157}. El servidor se sustituye por un doble hecho a
 * mano que anota cuántas veces se le llama y con qué datos, y que puede responder con un error.</p>
 */
class GestorConsultaSeguimientosClientePruebasCU05Test {

    private ServicioFalso servicio;
    private GestorConsultaSeguimientosCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = new ServicioFalso();
        gestor = new GestorConsultaSeguimientosCliente(servicio);
    }

    @AfterEach
    void tearDown() {
        gestor = null;
        servicio = null;
    }

    // ------------------------------------------------------------------ datos de prueba

    private static SeguimientoPaciente seguimiento(long id) {
        PrescripcionSeguimiento p = new PrescripcionSeguimiento(id, "12345678Z", "medico1", 1, "Control",
                "Lesión", Prioridad.PREFERENTE, 6, UnidadPeriodicidad.MESES, LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 20), null, null, 1, LocalDateTime.of(2026, 1, 1, 10, 0),
                EstadoSeguimiento.ACTIVO, null, null);
        return new SeguimientoPaciente(p, "TAC craneal", LocalDate.of(2026, 12, 20), null,
                EstadoRevisionSeguimiento.SIN_CITA, null);
    }

    private static RevisionSeguimiento revision() {
        return new RevisionSeguimiento(new CicloSeguimiento(1, 1, LocalDate.of(2026, 12, 20), 10,
                LocalDateTime.of(2026, 1, 1, 10, 0)), EstadoSolicitud.PENDIENTE_DE_CITAR, null, "");
    }

    // ============================================================ listar

    @Test
    @DisplayName("CP-CU05-137: Listar con DNI válido devuelve la lista del servidor sin mensaje (CA-01)")
    void cp137ListarCorrecto() {
        servicio.lista = List.of(seguimiento(1), seguimiento(2));

        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("12345678Z");

        assertTrue(r.exito());
        assertEquals(2, r.valor().size());
        assertEquals("", r.mensaje());
        assertTrue(r.campo().isEmpty());
        assertEquals("12345678Z", servicio.dniRecibido);
    }

    @Test
    @DisplayName("CP-CU05-138: Un NIE con espacios y en minúsculas llega normalizado al servidor")
    void cp138NieNormalizado() {
        gestor.listar(" x1234567l ");

        assertEquals("X1234567L", servicio.dniRecibido);
    }

    @Test
    @DisplayName("CP-CU05-139: Sin seguimientos: resultado correcto con el aviso informativo (FA-04, CA-05)")
    void cp139SinSeguimientos() {
        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("12345678Z");

        assertTrue(r.exito());
        assertTrue(r.valor().isEmpty());
        assertEquals("No tienes seguimientos de pruebas.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU05-140: DNI vacío: falta el campo DNI/NIE y no se llama al servidor (FA-01)")
    void cp140DniVacio() {
        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("");

        assertFalse(r.exito());
        assertEquals("Falta el campo obligatorio «DNI/NIE».", r.mensaje());
        assertEquals(ProtocoloConsultaSeguimientos.CAMPO_DNI, r.campoConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU05-141: DNI con la letra incorrecta: DNI/NIE no válido y no se llama al servidor (CA-07)")
    void cp141DniNoValido() {
        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("12345678A");

        assertFalse(r.exito());
        assertEquals("El campo «DNI/NIE» no es válido: debe ser un DNI (8 números y letra) o NIE "
                + "(X, Y o Z, 7 números y letra).", r.mensaje());
        assertEquals(ProtocoloConsultaSeguimientos.CAMPO_DNI, r.campoConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU05-142: El servidor responde PACIENTE_NO_ENCONTRADO: mensaje sin campo marcado (FA-02)")
    void cp142PacienteNoEncontrado() {
        servicio.fallarCon = new ExcepcionServicioConsultaSeguimientos(CodigoError.PACIENTE_NO_ENCONTRADO);

        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("11111111H");

        assertFalse(r.exito());
        assertEquals("No hay ningún paciente registrado con ese DNI/NIE.", r.mensaje());
        assertTrue(r.campo().isEmpty());
        assertFalse(r.sinConexion());
    }

    @Test
    @DisplayName("CP-CU05-143: El servidor responde PACIENTE_DE_BAJA: mensaje de paciente de baja (FA-03)")
    void cp143PacienteDeBaja() {
        servicio.fallarCon = new ExcepcionServicioConsultaSeguimientos(CodigoError.PACIENTE_DE_BAJA);

        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("87654321X");

        assertFalse(r.exito());
        assertEquals("Ese paciente está dado de baja y no puede consultar sus seguimientos.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU05-144: Sin conexión con el servidor al listar: resultado sinConexion (FA-06)")
    void cp144ListarSinConexion() {
        servicio.fallarCon = new ExcepcionServicioConsultaSeguimientos(CodigoError.SIN_CONEXION);

        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("12345678Z");

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertEquals("No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.",
                r.mensaje());
    }

    @Test
    @DisplayName("CP-CU05-145: Error interno del servidor: mensaje genérico y sin datos (FA-11)")
    void cp145ErrorInterno() {
        servicio.fallarCon = new ExcepcionServicioConsultaSeguimientos(CodigoError.ERROR_INTERNO);

        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("12345678Z");

        assertFalse(r.exito());
        assertNull(r.valor());
        assertEquals("Se ha producido un error en el servidor. Inténtalo de nuevo más tarde.", r.mensaje());
        assertFalse(r.sinConexion());
    }

    @Test
    @DisplayName("CP-CU05-146: El servidor rechaza el campo dni: el cliente marca ese campo")
    void cp146ErrorDeCampoDelServidor() {
        servicio.fallarCon = new ExcepcionServicioConsultaSeguimientos(CodigoError.CAMPO_NO_VALIDO,
                ProtocoloConsultaSeguimientos.CAMPO_DNI, null);

        ResultadoConsultaSeguimientos<List<SeguimientoPaciente>> r = gestor.listar("12345678Z");

        assertFalse(r.exito());
        assertEquals(ProtocoloConsultaSeguimientos.CAMPO_DNI, r.campoConError());
    }

    // ============================================================ obtener

    @Test
    @DisplayName("CP-CU05-147: Detalle del seguimiento 1 con revisiones: resultado correcto sin mensaje")
    void cp147DetalleCorrecto() {
        servicio.detalle = new DetalleSeguimientoPaciente(seguimiento(1), List.of(revision()));

        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> r = gestor.obtener("12345678Z", 1);

        assertTrue(r.exito());
        assertEquals(1, r.valor().seguimiento().id());
        assertEquals("", r.mensaje());
        assertEquals(1, servicio.idRecibido);
    }

    @Test
    @DisplayName("CP-CU05-148: Detalle sin revisiones: aviso de que aún no hay revisiones generadas")
    void cp148DetalleSinRevisiones() {
        servicio.detalle = new DetalleSeguimientoPaciente(seguimiento(1), List.of());

        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> r = gestor.obtener("12345678Z", 1);

        assertTrue(r.exito());
        assertEquals("Este seguimiento todavía no tiene revisiones generadas.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU05-149: Detalle con id 0: el campo Seguimiento no es válido y no se llama al servidor")
    void cp149IdCero() {
        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> r = gestor.obtener("12345678Z", 0);

        assertFalse(r.exito());
        assertEquals("El campo «Seguimiento» no es válido: debe ser un número positivo.", r.mensaje());
        assertEquals(ProtocoloConsultaSeguimientos.CAMPO_ID_SEGUIMIENTO, r.campoConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU05-150: Detalle con el DNI vacío: error en dni y no se llama al servidor")
    void cp150DetalleDniVacio() {
        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> r = gestor.obtener("", 1);

        assertFalse(r.exito());
        assertEquals(ProtocoloConsultaSeguimientos.CAMPO_DNI, r.campoConError());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU05-151: El servidor responde SEGUIMIENTO_NO_ENCONTRADO: no está entre los tuyos (FA-05)")
    void cp151SeguimientoNoEncontrado() {
        servicio.fallarCon = new ExcepcionServicioConsultaSeguimientos(CodigoError.SEGUIMIENTO_NO_ENCONTRADO);

        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> r = gestor.obtener("12345678Z", 99);

        assertFalse(r.exito());
        assertEquals("Ese seguimiento no está entre los tuyos.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU05-152: Sin conexión con el servidor al pedir el detalle: resultado sinConexion (FA-06)")
    void cp152DetalleSinConexion() {
        servicio.fallarCon = new ExcepcionServicioConsultaSeguimientos(CodigoError.SIN_CONEXION);

        ResultadoConsultaSeguimientos<DetalleSeguimientoPaciente> r = gestor.obtener("12345678Z", 1);

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
    }

    // ============================================================ formatos

    @Test
    @DisplayName("CP-CU05-153: Fecha y fecha-hora nulas se muestran como «—» (RN-08)")
    void cp153FechasNulas() {
        assertEquals("—", FormatosConsultaSeguimientos.fecha(null));
        assertEquals("—", FormatosConsultaSeguimientos.fechaHora(null));
    }

    @Test
    @DisplayName("CP-CU05-154: Las fechas se muestran como dd/MM/aaaa y dd/MM/aaaa HH:mm")
    void cp154FormatoFechas() {
        assertEquals("20/12/2026", FormatosConsultaSeguimientos.fecha(LocalDate.of(2026, 12, 20)));
        assertEquals("20/12/2026 09:05",
                FormatosConsultaSeguimientos.fechaHora(LocalDateTime.of(2026, 12, 20, 9, 5)));
    }

    @Test
    @DisplayName("CP-CU05-155: Periodicidad de 1 mes en singular")
    void cp155PeriodicidadSingular() {
        assertEquals("Cada 1 mes", FormatosConsultaSeguimientos.periodicidad(1, UnidadPeriodicidad.MESES));
    }

    @Test
    @DisplayName("CP-CU05-156: Periodicidad de 2 años en plural")
    void cp156PeriodicidadPlural() {
        assertEquals("Cada 2 años", FormatosConsultaSeguimientos.periodicidad(2, UnidadPeriodicidad.ANOS));
    }

    @Test
    @DisplayName("CP-CU05-157: Los estados «Pendiente de cita» y «Finalizado» se muestran tal cual (CA-06, CA-04)")
    void cp157EstadosRevision() {
        assertEquals("Pendiente de cita",
                FormatosConsultaSeguimientos.estadoRevision(EstadoRevisionSeguimiento.PENDIENTE_DE_CITA));
        assertEquals("Finalizado",
                FormatosConsultaSeguimientos.estadoRevision(EstadoRevisionSeguimiento.FINALIZADO));
    }

    // ------------------------------------------------------------------ doble de prueba

    /** Servidor falso: devuelve los datos preparados o lanza el error indicado, y anota lo que recibe. */
    private static final class ServicioFalso implements IServicioConsultaSeguimientos {

        private List<SeguimientoPaciente> lista = List.of();
        private DetalleSeguimientoPaciente detalle;
        private ExcepcionServicioConsultaSeguimientos fallarCon;
        private int llamadas;
        private String dniRecibido;
        private long idRecibido;

        @Override
        public List<SeguimientoPaciente> listar(String dni) {
            llamadas++;
            dniRecibido = dni;
            if (fallarCon != null) {
                throw fallarCon;
            }
            return lista;
        }

        @Override
        public DetalleSeguimientoPaciente obtener(String dni, long idSeguimiento) {
            llamadas++;
            dniRecibido = dni;
            idRecibido = idSeguimiento;
            if (fallarCon != null) {
                throw fallarCon;
            }
            return detalle;
        }
    }
}
