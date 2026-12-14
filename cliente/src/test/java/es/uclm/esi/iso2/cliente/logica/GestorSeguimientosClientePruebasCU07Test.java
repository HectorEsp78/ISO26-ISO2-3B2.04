package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioSeguimientos;
import es.uclm.esi.iso2.cliente.servicio.IServicioSeguimientos;
import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;
import es.uclm.esi.iso2.comun.dominio.ValidadorSeguimiento;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 sobre {@link GestorSeguimientosCliente}: validación previa a la llamada
 * (RN-01 a RN-05, RN-10), conversión de los textos del formulario, mensajes y traducción de los
 * errores del servicio (FA-01, FA-07, FA-11). «Hoy» es el 14/12/2026. Casos {@code CP-CU07-103..119}.
 */
class GestorSeguimientosClientePruebasCU07Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 9, 30);
    private static final PrescripcionSeguimiento SEG = new PrescripcionSeguimiento(7, "12345678Z", "med1", 2,
            "Indicación", "Justificación", Prioridad.URGENTE, 3, UnidadPeriodicidad.MESES,
            LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 15), null, null, 0, T0, EstadoSeguimiento.ACTIVO,
            null, null);

    private ServicioDoble servicio;
    private GestorSeguimientosCliente gestor;

    @BeforeEach
    void preparar() {
        servicio = new ServicioDoble();
        gestor = new GestorSeguimientosCliente(servicio, new ValidadorSeguimiento(),
                Clock.fixed(T0.atZone(ZONA).toInstant(), ZONA));
    }

    private ResultadoSeguimiento<PrescripcionSeguimiento> formulario(String medico, Integer tipo,
            String intervalo, UnidadPeriodicidad unidad, String primera, String fin, String max) {
        return gestor.prescribirDesdeFormulario(medico, "12345678Z", tipo, "Indicación", "Justificación",
                Prioridad.URGENTE, intervalo, unidad, primera, fin, max);
    }

    private ResultadoSeguimiento<PrescripcionSeguimiento> formularioValido() {
        return formulario("med1", 2, "3", UnidadPeriodicidad.MESES, "15/01/2027", "", "");
    }

    private void assertFallo(ResultadoSeguimiento<?> r, CodigoError codigo, String campo) {
        assertFalse(r.exito());
        assertEquals(MensajesSeguimientos.mensaje(codigo, campo), r.mensaje());
        assertEquals(campo, r.campoConError());
        assertNull(r.valor());
        assertEquals(0, servicio.llamadas, "No debe llamar al servicio si la validación falla");
    }

    @Test
    @DisplayName("CP-CU07-103: buscar con médico vacío falla con CAMPO_OBLIGATORIO en idMedico sin llamar al servicio")
    void cp103() {
        assertFallo(gestor.buscar("  ", FiltroSeguimientosDTO.SIN_FILTROS), CodigoError.CAMPO_OBLIGATORIO, "idMedico");
    }

    @Test
    @DisplayName("CP-CU07-104 (FA-07): buscar sin resultados es correcto, con lista vacía y el mensaje de sin resultados")
    void cp104() {
        servicio.lista = List.of();
        ResultadoSeguimiento<List<PrescripcionSeguimiento>> r = gestor.buscar("med1", null);
        assertTrue(r.exito());
        assertEquals(List.of(), r.valor());
        assertEquals(MensajesSeguimientos.SIN_RESULTADOS, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU07-105: buscar con resultados devuelve la lista y pasa al servicio el médico sin espacios")
    void cp105() {
        servicio.lista = List.of(SEG);
        ResultadoSeguimiento<List<PrescripcionSeguimiento>> r = gestor.buscar(" med1 ", FiltroSeguimientosDTO.SIN_FILTROS);
        assertTrue(r.exito());
        assertEquals(List.of(SEG), r.valor());
        assertEquals("med1", servicio.medico);
    }

    @Test
    @DisplayName("CP-CU07-106: un error del servicio con campo se traduce al mensaje del código y marca el campo")
    void cp106() {
        servicio.error = new ExcepcionServicioSeguimientos(CodigoError.PACIENTE_NO_ENCONTRADO, "dni");
        ResultadoSeguimiento<PrescripcionSeguimiento> r = formularioValido();
        assertFalse(r.exito());
        assertEquals(MensajesSeguimientos.mensaje(CodigoError.PACIENTE_NO_ENCONTRADO, "dni"), r.mensaje());
        assertEquals("dni", r.campoConError());
    }

    @Test
    @DisplayName("CP-CU07-107 (FA-11): sin conexión se informa de que los datos se han conservado y no se marca ningún campo")
    void cp107() {
        servicio.error = new ExcepcionServicioSeguimientos(CodigoError.SIN_CONEXION, null);
        ResultadoSeguimiento<PrescripcionSeguimiento> r = formularioValido();
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("conservado"));
        assertNull(r.campoConError());
    }

    @Test
    @DisplayName("CP-CU07-108: formulario válido → éxito con «Prescripción de seguimiento registrada.» y datos convertidos")
    void cp108() {
        ResultadoSeguimiento<PrescripcionSeguimiento> r = formulario("med1", 2, " 3 ", UnidadPeriodicidad.MESES,
                "15/01/2027", "31/12/2027", "4");
        assertTrue(r.exito());
        assertEquals("Prescripción de seguimiento registrada.", r.mensaje());
        assertEquals(SEG, r.valor());
        PrescribirSeguimientoRequestDTO req = servicio.prescripcion;
        assertEquals(3, req.intervaloPeriodicidad());
        assertEquals(LocalDate.of(2027, 1, 15), req.fechaPrimeraRevision());
        assertEquals(LocalDate.of(2027, 12, 31), req.fechaFin());
        assertEquals(Integer.valueOf(4), req.maxRevisiones());
        assertEquals(2, req.idTipoPrueba());
    }

    @Test
    @DisplayName("CP-CU07-109: intervalo vacío → CAMPO_OBLIGATORIO en intervaloPeriodicidad sin llamar al servicio")
    void cp109() {
        assertFallo(formulario("med1", 2, "", UnidadPeriodicidad.MESES, "15/01/2027", "", ""),
                CodigoError.CAMPO_OBLIGATORIO, "intervaloPeriodicidad");
        assertFallo(formulario("med1", 2, null, UnidadPeriodicidad.MESES, "15/01/2027", "", ""),
                CodigoError.CAMPO_OBLIGATORIO, "intervaloPeriodicidad");
    }

    @Test
    @DisplayName("CP-CU07-110: intervalo «abc» o «1.5» → PERIODICIDAD_NO_VALIDA sin llamar al servicio")
    void cp110() {
        assertFallo(formulario("med1", 2, "abc", UnidadPeriodicidad.MESES, "15/01/2027", "", ""),
                CodigoError.PERIODICIDAD_NO_VALIDA, "intervaloPeriodicidad");
        assertFallo(formulario("med1", 2, "1.5", UnidadPeriodicidad.MESES, "15/01/2027", "", ""),
                CodigoError.PERIODICIDAD_NO_VALIDA, "intervaloPeriodicidad");
    }

    @Test
    @DisplayName("CP-CU07-111: primera revisión «31/02/2027» → CAMPO_NO_VALIDO en fechaPrimeraRevision")
    void cp111() {
        assertFallo(formulario("med1", 2, "3", UnidadPeriodicidad.MESES, "31/02/2027", "", ""),
                CodigoError.CAMPO_NO_VALIDO, "fechaPrimeraRevision");
    }

    @Test
    @DisplayName("CP-CU07-112: fecha fin mal escrita → CAMPO_NO_VALIDO en fechaFin")
    void cp112() {
        assertFallo(formulario("med1", 2, "3", UnidadPeriodicidad.MESES, "15/01/2027", "mañana", ""),
                CodigoError.CAMPO_NO_VALIDO, "fechaFin");
    }

    @Test
    @DisplayName("CP-CU07-113: máximo de revisiones «x» → VIGENCIA_NO_VALIDA en maxRevisiones")
    void cp113() {
        assertFallo(formulario("med1", 2, "3", UnidadPeriodicidad.MESES, "15/01/2027", "", "x"),
                CodigoError.VIGENCIA_NO_VALIDA, "maxRevisiones");
    }

    @Test
    @DisplayName("CP-CU07-114: tipo de prueba sin elegir → CAMPO_OBLIGATORIO en idTipoPrueba")
    void cp114() {
        assertFallo(formulario("med1", null, "3", UnidadPeriodicidad.MESES, "15/01/2027", "", ""),
                CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba");
    }

    @Test
    @DisplayName("CP-CU07-115: unidad de periodicidad sin elegir → CAMPO_OBLIGATORIO en unidadPeriodicidad")
    void cp115() {
        assertFallo(formulario("med1", 2, "3", null, "15/01/2027", "", ""),
                CodigoError.CAMPO_OBLIGATORIO, "unidadPeriodicidad");
    }

    @Test
    @DisplayName("CP-CU07-116: primera revisión vacía → CAMPO_OBLIGATORIO en fechaPrimeraRevision")
    void cp116() {
        assertFallo(formulario("med1", 2, "3", UnidadPeriodicidad.MESES, "  ", "", ""),
                CodigoError.CAMPO_OBLIGATORIO, "fechaPrimeraRevision");
    }

    @Test
    @DisplayName("CP-CU07-117: finalizar con motivo vacío o médico vacío falla sin llamar al servicio")
    void cp117() {
        assertFallo(gestor.finalizar("med1", 7, "  "), CodigoError.CAMPO_OBLIGATORIO, "motivo");
        assertFallo(gestor.finalizar("med1", 7, null), CodigoError.CAMPO_OBLIGATORIO, "motivo");
        assertFallo(gestor.finalizar("", 7, "Alta"), CodigoError.CAMPO_OBLIGATORIO, "idMedico");
        assertFallo(gestor.finalizar("med1", 7, "m".repeat(256)), CodigoError.CAMPO_NO_VALIDO, "motivo");
    }

    @Test
    @DisplayName("CP-CU07-118: finalizar con motivo válido → «Seguimiento finalizado correctamente.» con datos sin espacios")
    void cp118() {
        ResultadoSeguimiento<PrescripcionSeguimiento> r = gestor.finalizar(" med1 ", 7, "  Alta del paciente ");
        assertTrue(r.exito());
        assertEquals("Seguimiento finalizado correctamente.", r.mensaje());
        assertEquals("med1", servicio.finalizacion.idMedico());
        assertEquals("Alta del paciente", servicio.finalizacion.motivo());
        assertEquals(7L, servicio.finalizacion.idSeguimiento());
    }

    @Test
    @DisplayName("CP-CU07-119: detalle correcto, detalle con error del servicio, médico vacío y carga de tipos de prueba")
    void cp119() {
        ResultadoSeguimiento<DetalleSeguimientoDTO> ok = gestor.obtenerDetalle("med1", 7);
        assertTrue(ok.exito());
        assertEquals(1, ok.valor().ciclos().size());

        servicio.error = new ExcepcionServicioSeguimientos(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, "idSeguimiento");
        ResultadoSeguimiento<DetalleSeguimientoDTO> mal = gestor.obtenerDetalle("med1", 99);
        assertFalse(mal.exito());
        assertEquals(MensajesSeguimientos.mensaje(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, "idSeguimiento"), mal.mensaje());
        assertEquals("idSeguimiento", mal.campoConError());
        servicio.error = null;

        int antes = servicio.llamadas;
        ResultadoSeguimiento<DetalleSeguimientoDTO> sinMedico = gestor.obtenerDetalle("", 7);
        assertFalse(sinMedico.exito());
        assertEquals("idMedico", sinMedico.campoConError());
        assertEquals(antes, servicio.llamadas);

        ResultadoSeguimiento<List<TipoPrueba>> tipos = gestor.cargarTiposPruebaActivos();
        assertTrue(tipos.exito());
        assertEquals(1, tipos.valor().size());
    }

    private static final class ServicioDoble implements IServicioSeguimientos {
        int llamadas;
        String medico;
        List<PrescripcionSeguimiento> lista = List.of(SEG);
        PrescribirSeguimientoRequestDTO prescripcion;
        FinalizarSeguimientoRequestDTO finalizacion;
        ExcepcionServicioSeguimientos error;

        private void entrar() {
            llamadas++;
            if (error != null) {
                throw error;
            }
        }

        @Override
        public List<TipoPrueba> listarTiposPruebaActivos() {
            entrar();
            return List.of(new TipoPrueba(2, "TAC tórax", 20));
        }

        @Override
        public PrescripcionSeguimiento prescribirSeguimiento(PrescribirSeguimientoRequestDTO req) {
            entrar();
            prescripcion = req;
            return SEG;
        }

        @Override
        public List<PrescripcionSeguimiento> buscarSeguimientos(String idMedico, FiltroSeguimientosDTO filtro) {
            entrar();
            medico = idMedico;
            return lista;
        }

        @Override
        public DetalleSeguimientoDTO obtenerDetalle(String idMedico, long idSeguimiento) {
            entrar();
            return new DetalleSeguimientoDTO(SEG, List.of(new CicloSeguimiento(7, 1, LocalDate.of(2027, 1, 15), 11, T0)));
        }

        @Override
        public PrescripcionSeguimiento finalizarSeguimiento(FinalizarSeguimientoRequestDTO req) {
            entrar();
            finalizacion = req;
            return SEG;
        }
    }
}
