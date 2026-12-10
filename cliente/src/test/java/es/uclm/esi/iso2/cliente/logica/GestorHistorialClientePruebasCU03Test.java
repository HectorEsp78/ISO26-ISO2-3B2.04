package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioHistorial;
import es.uclm.esi.iso2.cliente.servicio.ServicioHistorial;
import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) sobre la lógica de la pantalla «Mi historial de pruebas»,
 * con un servicio simulado que anota las llamadas. Casos CP-CU03-30 a 34, 95 a 106.
 */
class GestorHistorialClientePruebasCU03Test {

    private static final PruebaHistorial PRUEBA = new PruebaHistorial(1, "Radiografía de tórax",
            LocalDateTime.of(2026, 10, 1, 9, 0), "medico1", true);

    private final List<String> llamadas = new ArrayList<>();
    private List<PruebaHistorial> lista = List.of(PRUEBA);
    private DetallePruebaHistorial detalle = detalle(true);
    private RuntimeException fallo;
    private GestorHistorialCliente gestor;

    private static DetallePruebaHistorial detalle(boolean conInforme) {
        return new DetallePruebaHistorial(new PruebaHistorial(1, "Radiografía de tórax",
                LocalDateTime.of(2026, 10, 1, 9, 0), "medico1", conInforme), "obs", "h", "c",
                conInforme ? LocalDateTime.of(2026, 10, 2, 12, 0) : null);
    }

    @BeforeEach
    void preparar() {
        gestor = new GestorHistorialCliente(new ServicioHistorial() {
            @Override
            public List<PruebaHistorial> consultar(String dni, LocalDate desde, LocalDate hasta) {
                llamadas.add("consultar " + dni + " " + desde + " " + hasta);
                if (fallo != null) {
                    throw fallo;
                }
                return lista;
            }

            @Override
            public DetallePruebaHistorial obtener(String dni, long idPrueba) {
                llamadas.add("obtener " + dni + " " + idPrueba);
                if (fallo != null) {
                    throw fallo;
                }
                return detalle;
            }
        });
    }

    // ---- Válidos ----

    @Test
    @DisplayName("CP-CU03-30: DNI en minúsculas y con espacios, sin fechas → el servicio recibe el DNI normalizado")
    void dniNormalizado() {
        ResultadoHistorial<List<PruebaHistorial>> r = gestor.consultar(" 12345678z ", "", null);

        assertTrue(r.exito());
        assertEquals("", r.mensaje());
        assertEquals(List.of("consultar 12345678Z null null"), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-31: fechas 01/10/2026 y 31/10/2026 → el servicio recibe las dos LocalDate")
    void conFechas() {
        gestor.consultar("12345678Z", "01/10/2026", "31/10/2026");

        assertEquals(List.of("consultar 12345678Z 2026-10-01 2026-10-31"), llamadas);
    }

    @Test
    @DisplayName("CP-CU03-32: lista vacía → «No tienes pruebas realizadas.» sin fechas y «…entre esas fechas.» con ellas")
    void listaVacia() {
        lista = List.of();

        assertEquals(MensajesHistorial.SIN_PRUEBAS, gestor.consultar("12345678Z", "", "").mensaje());
        assertEquals(MensajesHistorial.SIN_PRUEBAS_EN_FECHAS,
                gestor.consultar("12345678Z", "01/10/2026", "").mensaje());
        assertEquals(MensajesHistorial.SIN_PRUEBAS_EN_FECHAS,
                gestor.consultar("12345678Z", "", "31/10/2026").mensaje());
        assertEquals("No tienes pruebas realizadas.", MensajesHistorial.SIN_PRUEBAS);
    }

    @Test
    @DisplayName("CP-CU03-33: detalle con informe disponible → éxito sin aviso")
    void detalleConInforme() {
        ResultadoHistorial<DetallePruebaHistorial> r = gestor.obtener("12345678Z", 1);

        assertTrue(r.exito());
        assertEquals("", r.mensaje());
        assertEquals(detalle, r.valor());
    }

    @Test
    @DisplayName("CP-CU03-34: detalle sin informe → éxito con el aviso de informe no disponible")
    void detalleSinInforme() {
        detalle = detalle(false);

        ResultadoHistorial<DetallePruebaHistorial> r = gestor.obtener("12345678Z", 1);

        assertTrue(r.exito());
        assertEquals(MensajesHistorial.INFORME_NO_DISPONIBLE, r.mensaje());
    }

    // ---- Inválidos ----

    private void errorEnCampo(ResultadoHistorial<?> r, String campo) {
        assertFalse(r.exito());
        assertEquals(campo, r.campoConError());
        assertFalse(r.sinConexion());
        assertFalse(r.mensaje().isEmpty());
        assertEquals(List.of(), llamadas, "no debe llamar al servicio");
    }

    @Test
    @DisplayName("CP-CU03-95: DNI vacío o en blanco → error en el campo dni; el servicio no se llama")
    void dniVacio() {
        errorEnCampo(gestor.consultar("", "", ""), "dni");
        errorEnCampo(gestor.consultar("   ", "", ""), "dni");
        errorEnCampo(gestor.consultar(null, "", ""), "dni");
    }

    @Test
    @DisplayName("CP-CU03-96: DNI con letra errónea → error en dni con el formato esperado")
    void dniLetraErronea() {
        ResultadoHistorial<?> r = gestor.consultar("12345678A", "", "");

        errorEnCampo(r, "dni");
        assertTrue(r.mensaje().contains("DNI/NIE"));
        assertTrue(r.mensaje().contains("8 números y letra"));
    }

    @Test
    @DisplayName("CP-CU03-97: desde = abc → error en el campo desde")
    void desdeNoValido() {
        errorEnCampo(gestor.consultar("12345678Z", "abc", ""), "desde");
    }

    @Test
    @DisplayName("CP-CU03-98: hasta = 31/02/2026 → error en el campo hasta")
    void hastaImposible() {
        errorEnCampo(gestor.consultar("12345678Z", "", "31/02/2026"), "hasta");
    }

    @Test
    @DisplayName("CP-CU03-99: hasta (30/09/2026) anterior a desde (01/10/2026) → error en el campo hasta")
    void rangoInvertido() {
        errorEnCampo(gestor.consultar("12345678Z", "01/10/2026", "30/09/2026"), "hasta");
    }

    @Test
    @DisplayName("CP-CU03-100: DNI y fechas no válidos a la vez → se señala solo el DNI")
    void variosErrores() {
        errorEnCampo(gestor.consultar("xx", "abc", "def"), "dni");
    }

    @Test
    @DisplayName("CP-CU03-101: servicio lanza PACIENTE_NO_ENCONTRADO / PACIENTE_DE_BAJA → mensaje propio, sin campo")
    void pacienteNoEncontradoYDeBaja() {
        fallo = new ExcepcionServicioHistorial(CodigoError.PACIENTE_NO_ENCONTRADO);
        ResultadoHistorial<?> noEncontrado = gestor.consultar("12345678Z", "", "");
        fallo = new ExcepcionServicioHistorial(CodigoError.PACIENTE_DE_BAJA);
        ResultadoHistorial<?> deBaja = gestor.consultar("12345678Z", "", "");

        assertFalse(noEncontrado.exito());
        assertFalse(deBaja.exito());
        assertNull(noEncontrado.campoConError());
        assertNull(deBaja.campoConError());
        assertEquals("No hay ningún paciente registrado con ese DNI/NIE.", noEncontrado.mensaje());
        assertEquals("Ese paciente está dado de baja y no puede consultar su historial.", deBaja.mensaje());
    }

    @Test
    @DisplayName("CP-CU03-102: servicio lanza SIN_CONEXION al consultar → resultado sinConexion con mensaje")
    void sinConexionAlConsultar() {
        fallo = new ExcepcionServicioHistorial(CodigoError.SIN_CONEXION);

        ResultadoHistorial<?> r = gestor.consultar("12345678Z", "", "");

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertFalse(r.mensaje().isEmpty());
    }

    @Test
    @DisplayName("CP-CU03-103: CAMPO_NO_VALIDO en desde → campo señalado; otro error → mensaje genérico sin campo")
    void errorDelServicio() {
        fallo = new ExcepcionServicioHistorial(CodigoError.CAMPO_NO_VALIDO, "desde", null);
        ResultadoHistorial<?> deCampo = gestor.consultar("12345678Z", "", "");
        fallo = new ExcepcionServicioHistorial(CodigoError.RESPUESTA_NO_VALIDA);
        ResultadoHistorial<?> otro = gestor.consultar("12345678Z", "", "");

        assertEquals("desde", deCampo.campoConError());
        assertTrue(deCampo.mensaje().contains("Desde"));
        assertNull(otro.campoConError());
        assertFalse(otro.sinConexion());
        assertFalse(otro.exito());
        assertFalse(otro.mensaje().isEmpty());
    }

    @Test
    @DisplayName("CP-CU03-104: PRUEBA_NO_ENCONTRADA → «Esa prueba no está en tu historial.» sea cual sea la causa")
    void pruebaNoEncontrada() {
        fallo = new ExcepcionServicioHistorial(CodigoError.PRUEBA_NO_ENCONTRADA);

        ResultadoHistorial<?> r = gestor.obtener("12345678Z", 99);

        assertFalse(r.exito());
        assertNull(r.campoConError());
        assertEquals("Esa prueba no está en tu historial.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU03-105: obtener con DNI no válido → error en dni; el servicio no se llama")
    void obtenerDniNoValido() {
        errorEnCampo(gestor.obtener("1234", 1), "dni");
    }

    @Test
    @DisplayName("CP-CU03-106: obtener con SIN_CONEXION → resultado sinConexion")
    void obtenerSinConexion() {
        fallo = new ExcepcionServicioHistorial(CodigoError.SIN_CONEXION);

        ResultadoHistorial<?> r = gestor.obtener("12345678Z", 1);

        assertTrue(r.sinConexion());
        assertFalse(r.exito());
    }
}
