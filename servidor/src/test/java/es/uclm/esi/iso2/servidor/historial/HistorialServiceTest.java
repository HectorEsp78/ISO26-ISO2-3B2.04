package es.uclm.esi.iso2.servidor.historial;

import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorial.DE_BAJA;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorial.NO_EXISTE;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorial.OTRO_PACIENTE;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorial.PACIENTE;
import static es.uclm.esi.iso2.servidor.historial.BaseDatosHistorial.SIN_PRUEBAS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas unitarias del autor de CU03 sobre {@link HistorialService} y {@link HistorialDAO} con H2
 * (DEC-093). Las pruebas cruzadas del caso de uso las hace otra persona (DEC-052).
 */
class HistorialServiceTest {

    private HistorialService servicio;

    @BeforeEach
    void preparar() {
        servicio = new HistorialService(new HistorialDAO(BaseDatosHistorial.nueva()), BaseDatosHistorial.PACIENTES);
    }

    private static List<Long> ids(List<PruebaHistorial> pruebas) {
        return pruebas.stream().map(PruebaHistorial::idPrueba).toList();
    }

    // ---- Flujo 6.1: historial ----

    @Test
    @DisplayName("Solo salen las pruebas REALIZADAS del paciente, de la más reciente a la más antigua")
    void historialCompletoOrdenado() {
        List<PruebaHistorial> pruebas = servicio.consultarHistorial(PACIENTE, null, null);
        assertEquals(List.of(4L, 2L, 1L), ids(pruebas));
    }

    @Test
    @DisplayName("Cada prueba lleva el tipo, la fecha, el médico y si el informe está disponible")
    void datosDeCadaPrueba() {
        List<PruebaHistorial> pruebas = servicio.consultarHistorial(PACIENTE, null, null);
        assertEquals(new PruebaHistorial(1, "Radiografía de tórax", LocalDateTime.of(2026, 10, 1, 9, 0), "medico1",
                true), pruebas.get(2));
        assertFalse(pruebas.get(1).informeDisponible(), "Un informe en BORRADOR no cuenta como disponible");
        assertFalse(pruebas.get(0).informeDisponible(), "Sin informe");
        assertEquals("Ecografía abdominal", pruebas.get(1).tipoPrueba());
        assertEquals("medico2", pruebas.get(1).idMedico());
    }

    @Test
    @DisplayName("El DNI se normaliza: espacios y minúsculas")
    void dniNormalizado() {
        assertEquals(List.of(4L, 2L, 1L), ids(servicio.consultarHistorial("  12345678z ", null, null)));
    }

    @Test
    @DisplayName("No salen pruebas de otros pacientes")
    void soloLasDelPaciente() {
        assertEquals(List.of(5L), ids(servicio.consultarHistorial(OTRO_PACIENTE, null, null)));
    }

    @Test
    @DisplayName("FA-01: paciente sin pruebas → lista vacía")
    void pacienteSinPruebas() {
        assertTrue(servicio.consultarHistorial(SIN_PRUEBAS, null, null).isEmpty());
    }

    @Test
    @DisplayName("Filtro por fechas: desde y hasta incluyen el día completo")
    void filtroPorFechas() {
        assertEquals(List.of(2L), ids(servicio.consultarHistorial(PACIENTE, LocalDate.of(2026, 11, 15),
                LocalDate.of(2026, 11, 15))));
        assertEquals(List.of(4L, 2L), ids(servicio.consultarHistorial(PACIENTE, LocalDate.of(2026, 11, 1), null)));
        assertEquals(List.of(1L), ids(servicio.consultarHistorial(PACIENTE, null, LocalDate.of(2026, 10, 31))));
    }

    @Test
    @DisplayName("Filtro por fechas sin resultados → lista vacía")
    void filtroSinResultados() {
        assertTrue(servicio.consultarHistorial(PACIENTE, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31))
                .isEmpty());
    }

    @Test
    @DisplayName("FA-04: «hasta» anterior a «desde» → CAMPO_NO_VALIDO en hasta")
    void rangoAlReves() {
        HistorialException e = assertThrows(HistorialException.class,
                () -> servicio.consultarHistorial(PACIENTE, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 1)));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(ProtocoloHistorial.CAMPO_HASTA, e.detalle());
    }

    // ---- Identificación del paciente (FA-02 y FA-03) ----

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("FA-02: DNI vacío → CAMPO_OBLIGATORIO")
    void dniVacio(String dni) {
        HistorialException e = assertThrows(HistorialException.class, () -> servicio.consultarHistorial(dni, null, null));
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, e.codigo());
        assertEquals(ProtocoloHistorial.CAMPO_DNI, e.detalle());
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678A", "1234567Z", "ABCDEFGHI", "X1234567A"})
    @DisplayName("FA-02: DNI/NIE mal formado o con letra incorrecta → CAMPO_NO_VALIDO")
    void dniNoValido(String dni) {
        HistorialException e = assertThrows(HistorialException.class, () -> servicio.consultarHistorial(dni, null, null));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals(ProtocoloHistorial.CAMPO_DNI, e.detalle());
    }

    @Test
    @DisplayName("FA-03: paciente no registrado → PACIENTE_NO_ENCONTRADO")
    void pacienteNoExiste() {
        HistorialException e = assertThrows(HistorialException.class,
                () -> servicio.consultarHistorial(NO_EXISTE, null, null));
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, e.codigo());
        assertNull(e.detalle());
    }

    @Test
    @DisplayName("FA-03: paciente de baja → PACIENTE_DE_BAJA, también en el detalle")
    void pacienteDeBaja() {
        assertEquals(CodigoError.PACIENTE_DE_BAJA, assertThrows(HistorialException.class,
                () -> servicio.consultarHistorial(DE_BAJA, null, null)).codigo());
        assertEquals(CodigoError.PACIENTE_DE_BAJA, assertThrows(HistorialException.class,
                () -> servicio.consultarPrueba(DE_BAJA, 1)).codigo());
    }

    @Test
    @DisplayName("Se valida el DNI antes de las fechas")
    void dniAntesQueFechas() {
        HistorialException e = assertThrows(HistorialException.class,
                () -> servicio.consultarHistorial("", LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 1)));
        assertEquals(ProtocoloHistorial.CAMPO_DNI, e.detalle());
    }

    // ---- Flujo 6.2: detalle ----

    @Test
    @DisplayName("Detalle con informe FINALIZADO: lleva hallazgos, conclusión y fecha del informe")
    void detalleConInforme() {
        DetallePruebaHistorial d = servicio.consultarPrueba(PACIENTE, 1);
        assertTrue(d.informeDisponible());
        assertEquals("Sin incidencias", d.observaciones());
        assertEquals("Campos pulmonares limpios", d.hallazgos());
        assertEquals("Normal", d.conclusion());
        assertEquals(LocalDateTime.of(2026, 10, 2, 12, 0), d.fechaInforme());
    }

    @Test
    @DisplayName("Detalle con informe en BORRADOR: no se envían sus textos (DEC-102)")
    void detalleConBorrador() {
        DetallePruebaHistorial d = servicio.consultarPrueba(PACIENTE, 2);
        assertFalse(d.informeDisponible());
        assertEquals("", d.hallazgos());
        assertEquals("", d.conclusion());
        assertNull(d.fechaInforme());
        assertEquals("", d.observaciones(), "Sin observaciones → cadena vacía");
    }

    @Test
    @DisplayName("Detalle sin informe: observaciones sí, informe no")
    void detalleSinInforme() {
        DetallePruebaHistorial d = servicio.consultarPrueba(PACIENTE, 4);
        assertFalse(d.informeDisponible());
        assertEquals("Repetir en 6 meses", d.observaciones());
    }

    @ParameterizedTest
    @ValueSource(longs = {3, 5, 99, 0, -1})
    @DisplayName("FA-05: prueba cancelada, de otro paciente o inexistente → PRUEBA_NO_ENCONTRADA")
    void detalleNoEncontrado(long idPrueba) {
        HistorialException e = assertThrows(HistorialException.class, () -> servicio.consultarPrueba(PACIENTE, idPrueba));
        assertEquals(CodigoError.PRUEBA_NO_ENCONTRADA, e.codigo());
    }

    @Test
    @DisplayName("Detalle con DNI no válido → CAMPO_NO_VALIDO")
    void detalleDniNoValido() {
        assertEquals(CodigoError.CAMPO_NO_VALIDO, assertThrows(HistorialException.class,
                () -> servicio.consultarPrueba("12345678A", 1)).codigo());
    }

    // ---- Otros ----

    @Test
    @DisplayName("Si CU12 rechaza el DNI, se devuelve su mismo código")
    void errorDeCu12() {
        HistorialService conRechazo = new HistorialService(new HistorialDAO(BaseDatosHistorial.nueva()),
                dni -> {
                    throw new PacienteException(CodigoError.ERROR_INTERNO);
                });
        assertEquals(CodigoError.ERROR_INTERNO, assertThrows(HistorialException.class,
                () -> conRechazo.consultarHistorial(PACIENTE, null, null)).codigo());
    }

    @Test
    @DisplayName("Si falla la base de datos se lanza ErrorPersistencia (el manejador responde ERROR_INTERNO)")
    void falloDeBaseDeDatos() {
        FabricaConexiones rota = () -> {
            throw new java.sql.SQLException("sin base de datos");
        };
        HistorialService sinBd = new HistorialService(new HistorialDAO(rota), BaseDatosHistorial.PACIENTES);
        assertThrows(ErrorPersistencia.class, () -> sinBd.consultarHistorial(PACIENTE, null, null));
        assertThrows(ErrorPersistencia.class, () -> sinBd.consultarPrueba(PACIENTE, 1));
    }

    @Test
    @DisplayName("Una prueba sin solicitud enlazada sale con el tipo vacío")
    void pruebaSinSolicitud() throws Exception {
        FabricaConexiones conexiones = BaseDatosHistorial.nueva();
        try (var c = conexiones.abrir(); var st = c.createStatement()) {
            st.executeUpdate("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, "
                    + "fecha_hora_realizacion, fecha_registro) VALUES (7, 77, '" + SIN_PRUEBAS + "', 'medico1', "
                    + "'REALIZADA', '2026-11-30 10:00:00', '2026-11-30 10:10:00')");
        }
        HistorialService s = new HistorialService(new HistorialDAO(conexiones), BaseDatosHistorial.PACIENTES);
        assertEquals("", s.consultarHistorial(SIN_PRUEBAS, null, null).get(0).tipoPrueba());
    }
}
