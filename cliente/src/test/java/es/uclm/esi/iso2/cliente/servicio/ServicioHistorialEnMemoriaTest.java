package es.uclm.esi.iso2.cliente.servicio;

import static es.uclm.esi.iso2.cliente.servicio.ServicioHistorialEnMemoria.PACIENTE_DE_BAJA;
import static es.uclm.esi.iso2.cliente.servicio.ServicioHistorialEnMemoria.PACIENTE_EJEMPLO;
import static es.uclm.esi.iso2.cliente.servicio.ServicioHistorialEnMemoria.PACIENTE_SIN_PRUEBAS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del historial simulado: aplica las mismas reglas que el servidor. */
class ServicioHistorialEnMemoriaTest {

    private final ServicioHistorialEnMemoria servicio = ServicioHistorialEnMemoria.conDatosDeEjemplo();

    private static List<Long> ids(List<PruebaHistorial> pruebas) {
        return pruebas.stream().map(PruebaHistorial::idPrueba).toList();
    }

    @Test
    @DisplayName("Historial de ejemplo ordenado de la más reciente a la más antigua")
    void ordenado() {
        assertEquals(List.of(3L, 2L, 1L), ids(servicio.consultar(PACIENTE_EJEMPLO, null, null)));
        assertEquals(List.of(3L, 2L, 1L), ids(servicio.consultar(" 12345678z", null, null)));
    }

    @Test
    @DisplayName("Filtro por fechas incluye los extremos")
    void filtro() {
        assertEquals(List.of(2L), ids(servicio.consultar(PACIENTE_EJEMPLO, LocalDate.of(2026, 11, 15),
                LocalDate.of(2026, 11, 15))));
        assertEquals(List.of(3L, 2L), ids(servicio.consultar(PACIENTE_EJEMPLO, LocalDate.of(2026, 11, 1), null)));
        assertEquals(List.of(1L), ids(servicio.consultar(PACIENTE_EJEMPLO, null, LocalDate.of(2026, 10, 31))));
    }

    @Test
    @DisplayName("Paciente sin pruebas → lista vacía")
    void sinPruebas() {
        assertTrue(servicio.consultar(PACIENTE_SIN_PRUEBAS, null, null).isEmpty());
    }

    @Test
    @DisplayName("Errores: DNI, paciente, baja, rango y prueba ajena")
    void errores() {
        assertEquals(CodigoError.CAMPO_OBLIGATORIO, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("", null, null)).codigo());
        assertEquals(CodigoError.CAMPO_NO_VALIDO, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("12345678A", null, null)).codigo());
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("11111111H", null, null)).codigo());
        assertEquals(CodigoError.PACIENTE_DE_BAJA, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.obtener(PACIENTE_DE_BAJA, 1)).codigo());
        ExcepcionServicioHistorial rango = assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar(PACIENTE_EJEMPLO, LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 1)));
        assertEquals("hasta", rango.detalle());
        assertEquals(CodigoError.PRUEBA_NO_ENCONTRADA, assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.obtener(PACIENTE_SIN_PRUEBAS, 1)).codigo());
    }

    @Test
    @DisplayName("Detalle con y sin informe")
    void detalle() {
        assertTrue(servicio.obtener(PACIENTE_EJEMPLO, 1).informeDisponible());
        assertFalse(servicio.obtener(PACIENTE_EJEMPLO, 2).informeDisponible());
    }
}
