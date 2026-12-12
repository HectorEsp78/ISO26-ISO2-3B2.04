package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) del servicio en memoria: debe comportarse como el servidor.
 * Casos CP-CU03-37 y 112.
 */
class ServicioHistorialEnMemoriaPruebasCU03Test {

    private final ServicioHistorialEnMemoria servicio = ServicioHistorialEnMemoria.conDatosDeEjemplo();

    private static List<Long> ids(List<PruebaHistorial> pruebas) {
        return pruebas.stream().map(PruebaHistorial::idPrueba).toList();
    }

    private CodigoError codigo(Runnable operacion) {
        return assertThrows(ExcepcionServicioHistorial.class, operacion::run).codigo();
    }

    @Test
    @DisplayName("CP-CU03-37: datos de ejemplo: más reciente primero, filtro por fechas inclusivo y detalle")
    void datosDeEjemplo() {
        assertEquals(List.of(3L, 2L, 1L), ids(servicio.consultar("12345678Z", null, null)));
        assertEquals(List.of(1L), ids(servicio.consultar("12345678Z",
                LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))));
        assertEquals(List.of(2L), ids(servicio.consultar("12345678Z",
                LocalDate.of(2026, 11, 15), LocalDate.of(2026, 11, 15))));
        assertEquals(List.of(), servicio.consultar("X1234567L", null, null));
        assertEquals("Estudio normal.", servicio.obtener("12345678Z", 1).conclusion());
        assertEquals(false, servicio.obtener("12345678Z", 2).prueba().informeDisponible());
    }

    @Test
    @DisplayName("CP-CU03-112: DNI no válido, no registrado, de baja, rango invertido y prueba ajena → mismos códigos que el servidor")
    void errores() {
        ExcepcionServicioHistorial dniMalo = assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("12345678A", null, null));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, dniMalo.codigo());
        assertEquals("dni", dniMalo.detalle());
        assertEquals(CodigoError.PACIENTE_NO_ENCONTRADO, codigo(() -> servicio.consultar("11111111H", null, null)));
        assertEquals(CodigoError.PACIENTE_DE_BAJA, codigo(() -> servicio.consultar("87654321X", null, null)));
        ExcepcionServicioHistorial rango = assertThrows(ExcepcionServicioHistorial.class,
                () -> servicio.consultar("12345678Z", LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 1)));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, rango.codigo());
        assertEquals("hasta", rango.detalle());
        assertEquals(CodigoError.PRUEBA_NO_ENCONTRADA, codigo(() -> servicio.obtener("X1234567L", 1)));
        assertEquals(CodigoError.PRUEBA_NO_ENCONTRADA, codigo(() -> servicio.obtener("12345678Z", 99)));
    }
}
