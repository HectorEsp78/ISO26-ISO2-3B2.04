package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import es.uclm.esi.iso2.servidor.historial.HistorialException;
import es.uclm.esi.iso2.servidor.historial.IHistorialService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las operaciones de CU03 a nivel de protocolo, con un servicio simulado que guarda lo
 * que recibe. Las reglas se prueban en {@code HistorialServiceTest}.
 */
class OperacionesHistorialTest {

    private static final PruebaHistorial PRUEBA = new PruebaHistorial(4, "Radiografía de tórax",
            LocalDateTime.of(2026, 11, 20, 8, 0), "medico1", false);

    private ManejadorPeticiones manejador;
    private final StringBuilder llamadas = new StringBuilder();
    private HistorialException error;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesHistorial.registrar(manejador, new IHistorialService() {
            @Override
            public List<PruebaHistorial> consultarHistorial(String dni, LocalDate desde, LocalDate hasta) {
                llamadas.append("historial ").append(dni).append(' ').append(desde).append(' ').append(hasta);
                if (error != null) {
                    throw error;
                }
                return List.of(PRUEBA);
            }

            @Override
            public DetallePruebaHistorial consultarPrueba(String dni, long idPrueba) {
                llamadas.append("detalle ").append(dni).append(' ').append(idPrueba);
                if (error != null) {
                    throw error;
                }
                return new DetallePruebaHistorial(PRUEBA, "obs", "", "", null);
            }
        });
    }

    @Test
    @DisplayName("CONSULTAR_HISTORIAL con fechas: pasa las fechas y responde OK;n;<prueba>")
    void consultarConFechas() {
        String respuesta = manejador.atender("CONSULTAR_HISTORIAL;12345678Z;2026-11-01;2026-11-30");
        assertEquals("historial 12345678Z 2026-11-01 2026-11-30", llamadas.toString());
        assertEquals("OK;1;4;Radiografía de tórax;2026-11-20T08:00;medico1;false", respuesta);
    }

    @Test
    @DisplayName("CONSULTAR_HISTORIAL sin fechas: llegan como null")
    void consultarSinFechas() {
        manejador.atender("CONSULTAR_HISTORIAL;12345678Z;;");
        assertEquals("historial 12345678Z null null", llamadas.toString());
    }

    @Test
    @DisplayName("Fecha mal escrita → ERROR;CAMPO_NO_VALIDO;desde o hasta, sin llamar al servicio")
    void fechaMalFormada() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde", manejador.atender("CONSULTAR_HISTORIAL;12345678Z;01/11/2026;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta", manejador.atender("CONSULTAR_HISTORIAL;12345678Z;;2026-13-01"));
        assertEquals("", llamadas.toString());
    }

    @Test
    @DisplayName("Error del servicio → ERROR;<código>[;<campo>]")
    void errorDelServicio() {
        error = new HistorialException(CodigoError.PACIENTE_NO_ENCONTRADO);
        assertEquals("ERROR;PACIENTE_NO_ENCONTRADO", manejador.atender("CONSULTAR_HISTORIAL;11111111H;;"));
        error = new HistorialException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloHistorial.CAMPO_DNI);
        assertEquals("ERROR;CAMPO_OBLIGATORIO;dni", manejador.atender("OBTENER_PRUEBA_HISTORIAL;;4"));
    }

    @Test
    @DisplayName("OBTENER_PRUEBA_HISTORIAL responde OK;<detalle> con 9 campos")
    void obtenerDetalle() {
        String respuesta = manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z;4");
        assertEquals("detalle 12345678Z 4", llamadas.toString());
        assertEquals("OK;4;Radiografía de tórax;2026-11-20T08:00;medico1;false;obs;;;", respuesta);
    }

    @Test
    @DisplayName("idPrueba vacío → CAMPO_OBLIGATORIO; no numérico → CAMPO_NO_VALIDO")
    void idPruebaNoValido() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idPrueba", manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z; "));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba", manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z;abc"));
    }

    @Test
    @DisplayName("Número de argumentos incorrecto → PETICION_NO_VALIDA")
    void argumentosIncorrectos() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("CONSULTAR_HISTORIAL;12345678Z"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z;4;5"));
    }
}
