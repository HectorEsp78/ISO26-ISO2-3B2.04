package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioHistorial;
import es.uclm.esi.iso2.cliente.servicio.ServicioHistorial;
import es.uclm.esi.iso2.cliente.servicio.ServicioHistorialEnMemoria;
import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas unitarias del autor de CU03 sobre {@link GestorHistorialCliente}, con el servicio en
 * memoria o con uno que falla a propósito.
 */
class GestorHistorialClienteTest {

    private final GestorHistorialCliente gestor = new GestorHistorialCliente(
            ServicioHistorialEnMemoria.conDatosDeEjemplo());

    /** Servicio que siempre lanza el error indicado y anota lo que recibe. */
    private static final class ServicioQueFalla implements ServicioHistorial {
        private final ExcepcionServicioHistorial error;
        private String dniRecibido;
        private LocalDate desdeRecibido;

        ServicioQueFalla(ExcepcionServicioHistorial error) {
            this.error = error;
        }

        @Override
        public List<PruebaHistorial> consultar(String dni, LocalDate desde, LocalDate hasta) {
            dniRecibido = dni;
            desdeRecibido = desde;
            throw error;
        }

        @Override
        public DetallePruebaHistorial obtener(String dni, long idPrueba) {
            throw error;
        }
    }

    // ---- Flujo 6.1 ----

    @Test
    @DisplayName("Historial sin filtros: tres pruebas y sin mensaje")
    void historialCorrecto() {
        ResultadoHistorial<List<PruebaHistorial>> r = gestor.consultar("12345678Z", "", null);
        assertTrue(r.exito());
        assertEquals(3, r.valor().size());
        assertEquals("", r.mensaje());
    }

    @Test
    @DisplayName("Fechas en dd/mm/aaaa filtran el historial")
    void historialConFechas() {
        ResultadoHistorial<List<PruebaHistorial>> r = gestor.consultar("12345678Z", "01/11/2026", "30/11/2026");
        assertEquals(2, r.valor().size());
    }

    @Test
    @DisplayName("FA-01: sin pruebas → mensaje «No tienes pruebas realizadas»")
    void sinPruebas() {
        ResultadoHistorial<List<PruebaHistorial>> r = gestor.consultar("X1234567L", null, null);
        assertTrue(r.exito());
        assertEquals(MensajesHistorial.SIN_PRUEBAS, r.mensaje());
    }

    @Test
    @DisplayName("FA-01: sin pruebas entre las fechas → mensaje propio")
    void sinPruebasEnFechas() {
        assertEquals(MensajesHistorial.SIN_PRUEBAS_EN_FECHAS,
                gestor.consultar("12345678Z", "01/01/2027", "").mensaje());
        assertEquals(MensajesHistorial.SIN_PRUEBAS_EN_FECHAS,
                gestor.consultar("12345678Z", "", "01/01/2025").mensaje());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  "})
    @DisplayName("FA-02: DNI vacío → error en el campo dni, sin llamar al servidor")
    void dniVacio(String dni) {
        ServicioQueFalla servicio = new ServicioQueFalla(new ExcepcionServicioHistorial(CodigoError.ERROR_INTERNO));
        ResultadoHistorial<List<PruebaHistorial>> r = new GestorHistorialCliente(servicio).consultar(dni, "", "");
        assertFalse(r.exito());
        assertEquals(ProtocoloHistorial.CAMPO_DNI, r.campoConError());
        assertEquals("Falta el campo obligatorio «DNI/NIE».", r.mensaje());
        assertNull(servicio.dniRecibido);
    }

    @Test
    @DisplayName("FA-02: DNI no válido → explica el formato")
    void dniNoValido() {
        ResultadoHistorial<List<PruebaHistorial>> r = gestor.consultar("12345678A", "", "");
        assertEquals(ProtocoloHistorial.CAMPO_DNI, r.campo().orElseThrow());
        assertTrue(r.mensaje().startsWith("El campo «DNI/NIE» no es válido"));
    }

    @Test
    @DisplayName("FA-04: fechas mal escritas o «hasta» antes de «desde»")
    void fechasNoValidas() {
        assertEquals(ProtocoloHistorial.CAMPO_DESDE, gestor.consultar("12345678Z", "2026-11-01", "").campoConError());
        assertEquals(ProtocoloHistorial.CAMPO_HASTA, gestor.consultar("12345678Z", "", "31/02/2026").campoConError());
        assertEquals(ProtocoloHistorial.CAMPO_HASTA,
                gestor.consultar("12345678Z", "02/11/2026", "01/11/2026").campoConError());
    }

    @Test
    @DisplayName("El DNI se envía normalizado y las fechas convertidas")
    void normaliza() {
        ServicioQueFalla servicio = new ServicioQueFalla(new ExcepcionServicioHistorial(CodigoError.ERROR_INTERNO));
        new GestorHistorialCliente(servicio).consultar(" 12345678z ", "05/11/2026", "");
        assertEquals("12345678Z", servicio.dniRecibido);
        assertEquals(LocalDate.of(2026, 11, 5), servicio.desdeRecibido);
    }

    @Test
    @DisplayName("FA-03: paciente no registrado o de baja")
    void paciente() {
        assertEquals("No hay ningún paciente registrado con ese DNI/NIE.",
                gestor.consultar("11111111H", "", "").mensaje());
        assertEquals("Ese paciente está dado de baja y no puede consultar su historial.",
                gestor.consultar("87654321X", "", "").mensaje());
    }

    @Test
    @DisplayName("FA-06: sin conexión → resultado sinConexion")
    void sinConexion() {
        GestorHistorialCliente sinServidor = new GestorHistorialCliente(
                new ServicioQueFalla(new ExcepcionServicioHistorial(CodigoError.SIN_CONEXION)));
        ResultadoHistorial<List<PruebaHistorial>> r = sinServidor.consultar("12345678Z", "", "");
        assertTrue(r.sinConexion());
        assertFalse(r.exito());
        assertTrue(r.mensaje().contains("conexión"));
        assertTrue(sinServidor.obtener("12345678Z", 1).sinConexion());
    }

    @Test
    @DisplayName("Error de campo que devuelve el servidor → se señala el campo")
    void errorDeCampoDelServidor() {
        GestorHistorialCliente g = new GestorHistorialCliente(new ServicioQueFalla(
                new ExcepcionServicioHistorial(CodigoError.CAMPO_NO_VALIDO, ProtocoloHistorial.CAMPO_DESDE, null)));
        ResultadoHistorial<List<PruebaHistorial>> r = g.consultar("12345678Z", "", "");
        assertEquals(ProtocoloHistorial.CAMPO_DESDE, r.campoConError());
    }

    @Test
    @DisplayName("Otro error del servidor → mensaje genérico, sin campo")
    void errorInterno() {
        GestorHistorialCliente g = new GestorHistorialCliente(
                new ServicioQueFalla(new ExcepcionServicioHistorial(CodigoError.ERROR_INTERNO)));
        ResultadoHistorial<List<PruebaHistorial>> r = g.consultar("12345678Z", "", "");
        assertNull(r.campoConError());
        assertTrue(r.mensaje().contains("error en el servidor"));
    }

    // ---- Flujo 6.2 ----

    @Test
    @DisplayName("Detalle con informe: sin aviso")
    void detalleConInforme() {
        ResultadoHistorial<DetallePruebaHistorial> r = gestor.obtener("12345678Z", 1);
        assertTrue(r.exito());
        assertEquals("Estudio normal.", r.valor().conclusion());
        assertEquals("", r.mensaje());
    }

    @Test
    @DisplayName("Detalle sin informe: avisa de que aún no está disponible")
    void detalleSinInforme() {
        assertEquals(MensajesHistorial.INFORME_NO_DISPONIBLE, gestor.obtener("12345678Z", 2).mensaje());
    }

    @Test
    @DisplayName("FA-05: prueba que no es suya → «Esa prueba no está en tu historial.»")
    void detalleNoEncontrado() {
        assertEquals("Esa prueba no está en tu historial.", gestor.obtener("12345678Z", 99).mensaje());
    }

    @Test
    @DisplayName("Detalle con DNI no válido → error de campo sin llamar al servidor")
    void detalleDniNoValido() {
        assertEquals(ProtocoloHistorial.CAMPO_DNI, gestor.obtener("", 1).campoConError());
    }
}
