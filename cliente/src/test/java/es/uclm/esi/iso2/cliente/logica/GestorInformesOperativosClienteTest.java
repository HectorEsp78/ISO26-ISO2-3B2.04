package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ServicioInformesOperativosEnMemoria;
import es.uclm.esi.iso2.cliente.servicio.ServidorSimuladoInformes;
import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de la lógica de CU16 en el cliente, con los datos de ejemplo de diciembre de 2026. */
class GestorInformesOperativosClienteTest {

    private static final String DESDE = "01/12/2026";
    private static final String HASTA = "31/12/2026";

    private GestorInformesOperativosCliente gestor;
    /** Gestor sin servidor: si llamase al servicio, el resultado sería «sin conexión». */
    private GestorInformesOperativosCliente gestorSinServidor;

    @BeforeEach
    void setUp() throws IOException {
        gestor = new GestorInformesOperativosCliente(ServicioInformesOperativosEnMemoria.conDatosDeEjemplo());
        gestorSinServidor = new GestorInformesOperativosCliente(ServidorSimuladoInformes.servicioSinServidor());
    }

    @Test
    @DisplayName("CP-CU16-33: «Desde» 31/02/2026 → error en el campo, sin llamar al servicio")
    void desdeInexistente() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaOcupacion>> r = gestorSinServidor.ocupacion("31/02/2026", HASTA, null);

        // Comprobar
        assertFalse(r.exito());
        assertFalse(r.sinConexion(), "No se ha llamado al servicio");
        assertEquals("desde", r.campoConError());
        assertEquals("El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU16-34: esperas y cancelaciones sin datos → correcto, con el mensaje de que no hay datos")
    void sinDatosEnElPeriodo() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaEsperas>> esperas = gestor.esperas("01/01/2025", "31/01/2025", null);
        ResultadoInformesOperativos<List<LineaCancelaciones>> cancelaciones =
                gestor.cancelaciones("01/01/2025", "31/01/2025", null);

        // Comprobar
        assertTrue(esperas.exito());
        assertTrue(esperas.valor().isEmpty());
        assertEquals("No hay datos en el periodo.", esperas.mensaje());
        assertTrue(cancelaciones.exito());
        assertTrue(cancelaciones.valor().isEmpty(), "Sin datos tampoco hay línea «Total»");
        assertEquals("No hay datos en el periodo.", cancelaciones.mensaje());
    }

    @Test
    @DisplayName("CP-CU16-35: el servidor no responde → resultado sin conexión, con su mensaje")
    void sinConexion() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaOcupacion>> r = gestorSinServidor.ocupacion(DESDE, HASTA, null);

        // Comprobar
        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertNull(r.campoConError());
        assertEquals("No hay conexión con el servidor. Comprueba que está en marcha e inténtalo de nuevo.",
                r.mensaje());
    }

    @Test
    @DisplayName("CP-CU16-56: ocupación correcta → las líneas y el aviso de las citas fuera de agenda")
    void ocupacionCorrecta() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaOcupacion>> r = gestor.ocupacion(DESDE, HASTA, 1);

        // Comprobar
        assertTrue(r.exito());
        assertEquals(List.of(new LineaOcupacion(1, "Sala de rayos X 1", 2, 600, 165, 1)), r.valor());
        assertEquals("Las citas fuera de agenda no se incluyen en el porcentaje de ocupación.", r.mensaje());
        assertTrue(r.campo().isEmpty());
    }

    @Test
    @DisplayName("CP-CU16-57: falta una fecha → error en ese campo, sin llamar al servicio")
    void faltaUnaFecha() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaEsperas>> sinDesde = gestorSinServidor.esperas("", HASTA, null);
        ResultadoInformesOperativos<List<LineaEsperas>> sinHasta = gestorSinServidor.esperas(DESDE, null, null);

        // Comprobar
        assertEquals("desde", sinDesde.campoConError());
        assertEquals("Falta el campo obligatorio «Desde».", sinDesde.mensaje());
        assertEquals("hasta", sinHasta.campoConError());
        assertEquals("Falta el campo obligatorio «Hasta».", sinHasta.mensaje());
    }

    @Test
    @DisplayName("CP-CU16-58: «Hasta» con un formato no válido → error en el campo")
    void hastaMalEscrita() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaOcupacion>> r = gestorSinServidor.ocupacion(DESDE, "2026-12-31", null);

        // Comprobar
        assertFalse(r.sinConexion());
        assertEquals("hasta", r.campoConError());
    }

    @Test
    @DisplayName("CP-CU16-59: «Hasta» un día antes de «Desde» → error en «Hasta»")
    void periodoInvertido() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaOcupacion>> r = gestorSinServidor.ocupacion("02/12/2026", DESDE, null);

        // Comprobar
        assertFalse(r.sinConexion());
        assertEquals("hasta", r.campoConError());
        assertEquals("El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                r.mensaje());
    }

    @Test
    @DisplayName("CP-CU16-60: cancelaciones con datos → la última línea es el total")
    void cancelacionesConTotal() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaCancelaciones>> r = gestor.cancelaciones(DESDE, HASTA, null);

        // Comprobar
        assertTrue(r.exito());
        assertEquals("", r.mensaje());
        assertEquals(3, r.valor().size());
        LineaCancelaciones total = r.valor().get(2);
        assertEquals("Total", total.tipoPrueba());
        assertEquals(60, total.totalCitas());
        assertEquals(7, total.canceladas());
    }

    @Test
    @DisplayName("CP-CU16-61: recursos y tipos de prueba para los filtros")
    void listasDeLosFiltros() {
        // Ejecutar
        ResultadoInformesOperativos<List<Recurso>> recursos = gestor.recursos();
        ResultadoInformesOperativos<List<TipoPrueba>> tipos = gestor.tiposPrueba();

        // Comprobar
        assertTrue(recursos.exito());
        assertEquals(5, recursos.valor().size());
        assertTrue(tipos.exito());
        assertEquals(5, tipos.valor().size());
    }

    @Test
    @DisplayName("CP-CU16-62: el servicio rechaza el filtro → error en ese campo")
    void filtroInexistente() {
        // Ejecutar
        ResultadoInformesOperativos<List<LineaOcupacion>> r = gestor.ocupacion(DESDE, HASTA, 99);

        // Comprobar
        assertFalse(r.exito());
        assertEquals("idRecurso", r.campoConError());
        assertEquals("El campo «Recurso» no es válido: debe ser un recurso que exista.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU16-63: error interno del servidor → mensaje general, sin campo")
    void errorInterno() throws IOException {
        try (ServidorSimuladoInformes servidor = new ServidorSimuladoInformes("ERROR;ERROR_INTERNO")) {
            // Preparar
            GestorInformesOperativosCliente conError = new GestorInformesOperativosCliente(servidor.servicio());

            // Ejecutar
            ResultadoInformesOperativos<List<LineaEsperas>> r = conError.esperas(DESDE, HASTA, null);

            // Comprobar
            assertFalse(r.exito());
            assertFalse(r.sinConexion());
            assertNull(r.campoConError());
            assertEquals("Se ha producido un error en el servidor. Inténtalo de nuevo más tarde.", r.mensaje());
        }
    }
}
