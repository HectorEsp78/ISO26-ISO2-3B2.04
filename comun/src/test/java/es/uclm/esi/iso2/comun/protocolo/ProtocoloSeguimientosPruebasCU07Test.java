package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.CicloSeguimiento;
import es.uclm.esi.iso2.comun.dominio.DetalleSeguimientoDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoSeguimiento;
import es.uclm.esi.iso2.comun.dominio.FiltroSeguimientosDTO;
import es.uclm.esi.iso2.comun.dominio.FinalizarSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescribirSeguimientoRequestDTO;
import es.uclm.esi.iso2.comun.dominio.PrescripcionSeguimiento;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.UnidadPeriodicidad;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU07 sobre {@link ProtocoloSeguimientos} (DEC-039 / DEC-057): formato de las
 * peticiones, ida y vuelta de las respuestas y rechazo de respuestas mal formadas.
 * Casos {@code CP-CU07-42..48}.
 */
class ProtocoloSeguimientosPruebasCU07Test {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 12, 14, 9, 30);

    private static PrescripcionSeguimiento activo(long id, String indicacion) {
        return new PrescripcionSeguimiento(id, "12345678Z", "med1", 2, indicacion, "Justificación",
                Prioridad.PREFERENTE, 6, UnidadPeriodicidad.MESES, LocalDate.of(2027, 1, 15),
                LocalDate.of(2027, 1, 15), null, null, 0, T0, EstadoSeguimiento.ACTIVO, null, null);
    }

    private static PrescripcionSeguimiento finalizado(long id) {
        return new PrescripcionSeguimiento(id, "X1234567L", "med1", 3, "Control", "Justificación",
                Prioridad.URGENTE, 2, UnidadPeriodicidad.SEMANAS, LocalDate.of(2026, 12, 20), null,
                LocalDate.of(2027, 6, 30), 5, 5, T0, EstadoSeguimiento.FINALIZADO,
                "Límite de seguimiento alcanzado", T0.plusDays(30));
    }

    @Test
    @DisplayName("CP-CU07-42: la petición de prescribir lleva 11 campos, fechas ISO y los opcionales vacíos si no hay")
    void cp42() {
        PrescribirSeguimientoRequestDTO completa = new PrescribirSeguimientoRequestDTO("med1", "12345678Z", 2,
                "Indicación", "Justificación", Prioridad.URGENTE, 3, UnidadPeriodicidad.MESES,
                LocalDate.of(2027, 1, 15), LocalDate.of(2027, 12, 31), 4);
        assertEquals(List.of("PRESCRIBIR_SEGUIMIENTO", "med1", "12345678Z", "2", "Indicación", "Justificación",
                "URGENTE", "3", "MESES", "2027-01-15", "2027-12-31", "4"),
                Protocolo.descomponer(ProtocoloSeguimientos.peticionPrescribir(completa)));
        PrescribirSeguimientoRequestDTO minima = new PrescribirSeguimientoRequestDTO("med1", "12345678Z", 2,
                "Indicación", "Justificación", Prioridad.URGENTE, 3, UnidadPeriodicidad.MESES,
                LocalDate.of(2027, 1, 15), null, null);
        List<String> campos = Protocolo.descomponer(ProtocoloSeguimientos.peticionPrescribir(minima));
        assertEquals(12, campos.size());
        assertEquals("", campos.get(10));
        assertEquals("", campos.get(11));
    }

    @Test
    @DisplayName("CP-CU07-43: peticiones de buscar (filtro nulo y con filtro), obtener y finalizar")
    void cp43() {
        assertEquals(List.of("BUSCAR_SEGUIMIENTOS", "med1", "", "", ""),
                Protocolo.descomponer(ProtocoloSeguimientos.peticionBuscar("med1", null)));
        assertEquals(List.of("BUSCAR_SEGUIMIENTOS", "med1", "12345678Z", "2", "ACTIVO"),
                Protocolo.descomponer(ProtocoloSeguimientos.peticionBuscar("med1",
                        new FiltroSeguimientosDTO("12345678Z", 2, EstadoSeguimiento.ACTIVO))));
        assertEquals(List.of("OBTENER_SEGUIMIENTO", "med1", "7"),
                Protocolo.descomponer(ProtocoloSeguimientos.peticionObtener("med1", 7)));
        assertEquals(List.of("FINALIZAR_SEGUIMIENTO", "med1", "7", "Alta del paciente"),
                Protocolo.descomponer(ProtocoloSeguimientos.peticionFinalizar(
                        new FinalizarSeguimientoRequestDTO("med1", 7, "Alta del paciente"))));
    }

    @Test
    @DisplayName("CP-CU07-44: un seguimiento ACTIVO (opcionales nulos) y uno FINALIZADO se recuperan idénticos")
    void cp44() {
        for (PrescripcionSeguimiento s : List.of(activo(1, "Indicación"), finalizado(2))) {
            List<String> campos = Protocolo.descomponer(ProtocoloSeguimientos.respuestaSeguimiento(s));
            assertEquals(Protocolo.OK, campos.get(0));
            assertEquals(s, ProtocoloSeguimientos.seguimientoUnicoDesdeCampos(campos.subList(1, campos.size())));
        }
        assertNull(ProtocoloSeguimientos.seguimientoUnicoDesdeCampos(Protocolo.descomponer(
                ProtocoloSeguimientos.respuestaSeguimiento(activo(1, "x"))).subList(1, 19)).fechaFin());
    }

    @Test
    @DisplayName("CP-CU07-45: ida y vuelta de listas (0 y 2 elementos) y de un detalle con 2 ciclos")
    void cp45() {
        List<String> vacia = Protocolo.descomponer(ProtocoloSeguimientos.respuestaSeguimientos(List.of()));
        assertEquals(List.of(), ProtocoloSeguimientos.seguimientosDesdeCampos(vacia.subList(1, vacia.size())));

        List<PrescripcionSeguimiento> dos = List.of(activo(1, "A"), finalizado(2));
        List<String> lista = Protocolo.descomponer(ProtocoloSeguimientos.respuestaSeguimientos(dos));
        assertEquals(dos, ProtocoloSeguimientos.seguimientosDesdeCampos(lista.subList(1, lista.size())));

        DetalleSeguimientoDTO detalle = new DetalleSeguimientoDTO(finalizado(2), List.of(
                new CicloSeguimiento(2, 1, LocalDate.of(2026, 12, 20), 10, T0),
                new CicloSeguimiento(2, 2, LocalDate.of(2027, 1, 3), 11, T0.plusDays(14))));
        List<String> campos = Protocolo.descomponer(ProtocoloSeguimientos.respuestaDetalle(detalle));
        assertEquals(detalle, ProtocoloSeguimientos.detalleDesdeCampos(campos.subList(1, campos.size())));
    }

    @Test
    @DisplayName("CP-CU07-46: los textos con ';' y '\\' se conservan en la ida y vuelta")
    void cp46() {
        PrescripcionSeguimiento s = activo(1, "Rx; control \\ posterior");
        List<String> campos = Protocolo.descomponer(ProtocoloSeguimientos.respuestaSeguimiento(s));
        assertEquals("Rx; control \\ posterior",
                ProtocoloSeguimientos.seguimientoUnicoDesdeCampos(campos.subList(1, campos.size())).indicacionClinica());
    }

    @Test
    @DisplayName("CP-CU07-47: respuestaError con y sin detalle")
    void cp47() {
        assertEquals("ERROR;SEGUIMIENTO_NO_ENCONTRADO",
                ProtocoloSeguimientos.respuestaError(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, null));
        assertEquals("ERROR;SEGUIMIENTO_NO_ENCONTRADO",
                ProtocoloSeguimientos.respuestaError(CodigoError.SEGUIMIENTO_NO_ENCONTRADO, ""));
        assertEquals("ERROR;PERIODICIDAD_NO_VALIDA;intervaloPeriodicidad",
                ProtocoloSeguimientos.respuestaError(CodigoError.PERIODICIDAD_NO_VALIDA, "intervaloPeriodicidad"));
    }

    @Test
    @DisplayName("CP-CU07-48: las respuestas con número de campos incorrecto o valores no válidos lanzan IllegalArgumentException")
    void cp48() {
        List<String> campos = new ArrayList<>(ProtocoloSeguimientos.camposSeguimiento(activo(1, "A")));
        List<String> corto = campos.subList(0, 17);
        assertThrows(IllegalArgumentException.class, () -> ProtocoloSeguimientos.seguimientoUnicoDesdeCampos(corto));
        List<String> prioridadMala = new ArrayList<>(campos);
        prioridadMala.set(6, "MUY_URGENTE");
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSeguimientos.seguimientoUnicoDesdeCampos(prioridadMala));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSeguimientos.detalleDesdeCampos(campos.subList(0, 10)));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloSeguimientos.seguimientosDesdeCampos(List.of("2", "solo-un-campo")));
    }
}
