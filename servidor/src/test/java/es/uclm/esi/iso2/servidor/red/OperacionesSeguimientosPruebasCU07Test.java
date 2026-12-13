package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.seguimientos.ISeguimientoService;
import es.uclm.esi.iso2.servidor.seguimientos.SeguimientoException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 (DEC-084) sobre {@link OperacionesSeguimientos}: de la línea recibida a
 * la línea de respuesta, con un servicio doble que registra lo que recibe. Comprueban el número de
 * argumentos, la conversión de cada campo y la traducción de errores de negocio.
 * Casos {@code CP-CU07-90..99}.
 */
class OperacionesSeguimientosPruebasCU07Test {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 9, 30);
    private static final PrescripcionSeguimiento SEG = new PrescripcionSeguimiento(7, "12345678Z", "med1", 2,
            "Indicación", "Justificación", Prioridad.URGENTE, 3, UnidadPeriodicidad.MESES,
            LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 15), null, null, 0, T0, EstadoSeguimiento.ACTIVO,
            null, null);
    private static final String RESP_SEG = "OK;7;12345678Z;med1;2;Indicación;Justificación;URGENTE;3;MESES;"
            + "2027-01-15;2027-01-15;;;0;2026-12-14T09:30;ACTIVO;;";

    private ManejadorPeticiones manejador;
    private ServicioDoble servicio;

    @BeforeEach
    void preparar() {
        servicio = new ServicioDoble();
        manejador = new ManejadorPeticiones();
        OperacionesSeguimientos.registrar(manejador, servicio);
    }

    private static final String PRESCRIBIR_OK =
            "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;Indicación;Justificación;URGENTE;3;MESES;2027-01-15;;";

    @Test
    @DisplayName("CP-CU07-90: PRESCRIBIR_SEGUIMIENTO válido (sin fecha fin ni máximo) devuelve OK con los 18 campos y pasa los datos al servicio")
    void cp90() {
        assertEquals(RESP_SEG, manejador.atender(PRESCRIBIR_OK));
        PrescribirSeguimientoRequestDTO r = servicio.prescripcion;
        assertEquals("med1", r.idMedico());
        assertEquals(2, r.idTipoPrueba());
        assertEquals(Prioridad.URGENTE, r.prioridad());
        assertEquals(3, r.intervaloPeriodicidad());
        assertEquals(UnidadPeriodicidad.MESES, r.unidadPeriodicidad());
        assertEquals(LocalDate.of(2027, 1, 15), r.fechaPrimeraRevision());
        assertNull(r.fechaFin());
        assertNull(r.maxRevisiones());

        manejador.atender("PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;URGENTE;3;MESES;2027-01-15;2027-12-31;4");
        assertEquals(LocalDate.of(2027, 12, 31), servicio.prescripcion.fechaFin());
        assertEquals(Integer.valueOf(4), servicio.prescripcion.maxRevisiones());

        assertTrue(manejador.atender("OBTENER_SEGUIMIENTO;med1;7").startsWith(RESP_SEG.substring(0, 20)));
        assertEquals("OBTENER_SEGUIMIENTO", servicio.ultima);
        assertEquals(7L, servicio.idObtenido);
    }

    @Test
    @DisplayName("CP-CU07-91: BUSCAR_SEGUIMIENTOS y FINALIZAR_SEGUIMIENTO válidos devuelven OK y pasan los filtros y el motivo")
    void cp91() {
        assertEquals("OK;1;" + RESP_SEG.substring(3), manejador.atender("BUSCAR_SEGUIMIENTOS;med1;12345678Z;2;ACTIVO"));
        assertEquals("12345678Z", servicio.filtro.dniPaciente());
        assertEquals(Integer.valueOf(2), servicio.filtro.idTipoPrueba());
        assertEquals(EstadoSeguimiento.ACTIVO, servicio.filtro.estado());

        manejador.atender("BUSCAR_SEGUIMIENTOS;med1;;;");
        assertNull(servicio.filtro.dniPaciente());
        assertNull(servicio.filtro.idTipoPrueba());
        assertNull(servicio.filtro.estado());

        assertEquals(RESP_SEG, manejador.atender("FINALIZAR_SEGUIMIENTO;med1;7;Alta del paciente"));
        assertEquals("Alta del paciente", servicio.finalizacion.motivo());
        assertEquals(7L, servicio.finalizacion.idSeguimiento());
    }

    @Test
    @DisplayName("CP-CU07-92: número de argumentos incorrecto en cualquier operación → ERROR;PETICION_NO_VALIDA y el servicio no se llama")
    void cp92() {
        String error = "ERROR;PETICION_NO_VALIDA";
        assertEquals(error, manejador.atender("PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;URGENTE;3;MESES;2027-01-15;"));
        assertEquals(error, manejador.atender(PRESCRIBIR_OK + ";sobra"));
        assertEquals(error, manejador.atender("BUSCAR_SEGUIMIENTOS;med1;;"));
        assertEquals(error, manejador.atender("BUSCAR_SEGUIMIENTOS;med1;;;;sobra"));
        assertEquals(error, manejador.atender("OBTENER_SEGUIMIENTO;med1"));
        assertEquals(error, manejador.atender("FINALIZAR_SEGUIMIENTO;med1;7"));
        assertNull(servicio.ultima);
    }

    @Test
    @DisplayName("CP-CU07-93: primera revisión con formato dd/MM/aaaa → CAMPO_NO_VALIDO en fechaPrimeraRevision")
    void cp93() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;fechaPrimeraRevision", manejador.atender(
                "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;URGENTE;3;MESES;15/01/2027;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;fechaFin", manejador.atender(
                "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;URGENTE;3;MESES;2027-01-15;31/12/2027;"));
        assertNull(servicio.ultima);
    }

    @Test
    @DisplayName("CP-CU07-94: tipo de prueba, intervalo o máximo de revisiones no numéricos → CAMPO_NO_VALIDO en su campo")
    void cp94() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba", manejador.atender(
                "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;abc;I;J;URGENTE;3;MESES;2027-01-15;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;intervaloPeriodicidad", manejador.atender(
                "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;URGENTE;1.5;MESES;2027-01-15;;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;maxRevisiones", manejador.atender(
                "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;URGENTE;3;MESES;2027-01-15;;x"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba", manejador.atender("BUSCAR_SEGUIMIENTOS;med1;;x;"));
    }

    @Test
    @DisplayName("CP-CU07-95: prioridad desconocida → CAMPO_NO_VALIDO en prioridad")
    void cp95() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;prioridad", manejador.atender(
                "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;MUY_URGENTE;3;MESES;2027-01-15;;"));
    }

    @Test
    @DisplayName("CP-CU07-96: unidad de periodicidad desconocida → PERIODICIDAD_NO_VALIDA en unidadPeriodicidad")
    void cp96() {
        assertEquals("ERROR;PERIODICIDAD_NO_VALIDA;unidadPeriodicidad", manejador.atender(
                "PRESCRIBIR_SEGUIMIENTO;med1;12345678Z;2;I;J;URGENTE;3;DECADAS;2027-01-15;;"));
    }

    @Test
    @DisplayName("CP-CU07-97: estado de filtro desconocido → CAMPO_NO_VALIDO en estado")
    void cp97() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;estado", manejador.atender("BUSCAR_SEGUIMIENTOS;med1;;;PAUSADO"));
    }

    @Test
    @DisplayName("CP-CU07-98: identificador vacío → CAMPO_OBLIGATORIO y no numérico → CAMPO_NO_VALIDO, ambos en idSeguimiento")
    void cp98() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idSeguimiento", manejador.atender("OBTENER_SEGUIMIENTO;med1;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSeguimiento", manejador.atender("OBTENER_SEGUIMIENTO;med1;abc"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idSeguimiento", manejador.atender("FINALIZAR_SEGUIMIENTO;med1; ;x"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSeguimiento", manejador.atender("FINALIZAR_SEGUIMIENTO;med1;1.5;x"));
    }

    @Test
    @DisplayName("CP-CU07-99: los errores de negocio del servicio llegan como ERROR;código;campo (con y sin detalle)")
    void cp99() {
        servicio.error = new SeguimientoException(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, "idSeguimiento");
        assertEquals("ERROR;SEGUIMIENTO_NO_ENCONTRADO;idSeguimiento", manejador.atender("OBTENER_SEGUIMIENTO;med1;7"));
        servicio.error = new SeguimientoException(CodigoError.SEGUIMIENTO_NO_MODIFICABLE, null);
        assertEquals("ERROR;SEGUIMIENTO_NO_MODIFICABLE", manejador.atender("FINALIZAR_SEGUIMIENTO;med1;7;x"));
        servicio.error = new SeguimientoException(CodigoError.PERIODICIDAD_NO_VALIDA, "intervaloPeriodicidad");
        assertEquals("ERROR;PERIODICIDAD_NO_VALIDA;intervaloPeriodicidad", manejador.atender(PRESCRIBIR_OK));
        assertEquals("ERROR;PERIODICIDAD_NO_VALIDA;intervaloPeriodicidad", manejador.atender("BUSCAR_SEGUIMIENTOS;med1;;;"));
    }

    private static final class ServicioDoble implements ISeguimientoService {
        String ultima;
        PrescribirSeguimientoRequestDTO prescripcion;
        FiltroSeguimientosDTO filtro;
        FinalizarSeguimientoRequestDTO finalizacion;
        long idObtenido;
        SeguimientoException error;

        private void registrar(String operacion) {
            ultima = operacion;
            if (error != null) {
                throw error;
            }
        }

        @Override
        public PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req) {
            registrar("PRESCRIBIR_SEGUIMIENTO");
            prescripcion = req;
            return SEG;
        }

        @Override
        public List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO f) {
            registrar("BUSCAR_SEGUIMIENTOS");
            filtro = f;
            return List.of(SEG);
        }

        @Override
        public DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento) {
            registrar("OBTENER_SEGUIMIENTO");
            idObtenido = idSeguimiento;
            return new DetalleSeguimientoDTO(SEG,
                    List.of(new CicloSeguimiento(7, 1, LocalDate.of(2027, 1, 15), 11, T0)));
        }

        @Override
        public PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req) {
            registrar("FINALIZAR_SEGUIMIENTO");
            finalizacion = req;
            return SEG;
        }

        @Override
        public int revisarSeguimientos() {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<PrescripcionSeguimiento> listarSeguimientosPaciente(String dniPaciente) {
            throw new UnsupportedOperationException();
        }
    }
}
