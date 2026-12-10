package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import es.uclm.esi.iso2.servidor.historial.HistorialException;
import es.uclm.esi.iso2.servidor.historial.IHistorialService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) sobre las operaciones del protocolo de sockets
 * ({@link OperacionesHistorial}), con un servicio simulado que anota lo que recibe. Las reglas de
 * negocio se prueban en {@code HistorialServicePruebasCU03Test}. Casos CP-CU03-19 a 21 y 77 a 85.
 */
class OperacionesHistorialPruebasCU03Test {

    private static final String DNI = "12345678Z";
    private static final PruebaHistorial ECO = new PruebaHistorial(2, "Ecografía; abdominal",
            LocalDateTime.of(2026, 11, 15, 10, 30), "medico2", false);
    private static final PruebaHistorial RX = new PruebaHistorial(1, "Radiografía de tórax",
            LocalDateTime.of(2026, 10, 1, 9, 0), "medico1", true);

    private ManejadorPeticiones manejador;
    private final List<String> llamadas = new ArrayList<>();
    private HistorialException error;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesHistorial.registrar(manejador, new IHistorialService() {
            @Override
            public List<PruebaHistorial> consultarHistorial(String dni, LocalDate desde, LocalDate hasta) {
                llamadas.add("historial " + dni + " " + desde + " " + hasta);
                if (error != null) {
                    throw error;
                }
                return List.of(ECO, RX);
            }

            @Override
            public DetallePruebaHistorial consultarPrueba(String dni, long idPrueba) {
                llamadas.add("detalle " + dni + " " + idPrueba);
                if (error != null) {
                    throw error;
                }
                return new DetallePruebaHistorial(RX, "obs", "hallazgos", "conclusión",
                        LocalDateTime.of(2026, 10, 2, 12, 0));
            }
        });
    }

    // ---- Válidos ----

    @Test
    @DisplayName("CP-CU03-19: CONSULTAR_HISTORIAL correcta → OK;n y 5 campos por cada prueba")
    void consultarCorrecta() {
        String respuesta = manejador.atender("CONSULTAR_HISTORIAL;12345678Z;2026-10-01;2026-11-30");

        assertEquals(List.of("historial 12345678Z 2026-10-01 2026-11-30"), llamadas);
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0));
        assertEquals("2", campos.get(1));
        assertEquals(2 + 2 * ProtocoloHistorial.CAMPOS_PRUEBA, campos.size());
        assertEquals(List.of(ECO, RX), ProtocoloHistorial.historialDesdeCampos(campos.subList(1, campos.size())));
    }

    @Test
    @DisplayName("CP-CU03-20: CONSULTAR_HISTORIAL con las fechas vacías → el servicio las recibe como null")
    void consultarSinFechas() {
        manejador.atender("CONSULTAR_HISTORIAL;12345678Z;;");

        assertEquals(List.of("historial 12345678Z null null"), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-21: OBTENER_PRUEBA_HISTORIAL con el id entre espacios → OK con los 9 campos del detalle")
    void obtenerConIdConEspacios() {
        String respuesta = manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z; 3 ");

        assertEquals(List.of("detalle 12345678Z 3"), llamadas);
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0));
        assertEquals(1 + ProtocoloHistorial.CAMPOS_DETALLE, campos.size());
    }

    // ---- Inválidos (aislados) ----

    @Test
    @DisplayName("CP-CU03-77: desde con formato dd/mm/aaaa → ERROR;CAMPO_NO_VALIDO;desde, sin llamar al servicio")
    void desdeNoIso() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;desde", manejador.atender("CONSULTAR_HISTORIAL;12345678Z;01/10/2026;"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-78: hasta con un día que no existe (2026-02-30) → ERROR;CAMPO_NO_VALIDO;hasta, sin llamar al servicio")
    void hastaImposible() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;hasta", manejador.atender("CONSULTAR_HISTORIAL;12345678Z;;2026-02-30"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-79: CONSULTAR_HISTORIAL con 2 argumentos → ERROR;PETICION_NO_VALIDA")
    void consultarConDosArgumentos() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("CONSULTAR_HISTORIAL;12345678Z"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-80: CONSULTAR_HISTORIAL con 4 argumentos → ERROR;PETICION_NO_VALIDA")
    void consultarConCuatroArgumentos() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("CONSULTAR_HISTORIAL;12345678Z;;;sobra"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-81: OBTENER_PRUEBA_HISTORIAL con 1 y con 3 argumentos → ERROR;PETICION_NO_VALIDA")
    void obtenerConArgumentosIncorrectos() {
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z;4;5"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-82: idPrueba vacío → ERROR;CAMPO_OBLIGATORIO;idPrueba")
    void idVacio() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idPrueba", manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z;"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-83: idPrueba no numérico (abc) → ERROR;CAMPO_NO_VALIDO;idPrueba")
    void idNoNumerico() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba", manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z;abc"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-84: idPrueba de 20 dígitos (no cabe en un long) → ERROR;CAMPO_NO_VALIDO;idPrueba")
    void idDesbordado() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idPrueba",
                manejador.atender("OBTENER_PRUEBA_HISTORIAL;12345678Z;99999999999999999999"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-85: error del servicio → ERROR;código;campo si lo lleva y ERROR;código si no")
    void errorDelServicio() {
        error = new HistorialException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloHistorial.CAMPO_DNI);
        assertEquals("ERROR;CAMPO_OBLIGATORIO;dni", manejador.atender("CONSULTAR_HISTORIAL;;;"));

        error = new HistorialException(CodigoError.PACIENTE_DE_BAJA);
        assertEquals("ERROR;PACIENTE_DE_BAJA", manejador.atender("OBTENER_PRUEBA_HISTORIAL;87654321X;1"));
    }
}
