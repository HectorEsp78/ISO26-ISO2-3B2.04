package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ServicioEstadisticasGlobalesEnMemoria;
import es.uclm.esi.iso2.cliente.servicio.ServidorSimuladoEstadisticas;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de la lógica de CU21 en el cliente, con los datos de ejemplo de diciembre de 2026. */
class GestorEstadisticasGlobalesClienteTest {

    private static final String DESDE = "01/12/2026";
    private static final String HASTA = "31/12/2026";

    private GestorEstadisticasGlobalesCliente gestor;
    /** Gestor sin servidor: si llamase al servicio, el resultado sería «sin conexión». */
    private GestorEstadisticasGlobalesCliente gestorSinServidor;

    @BeforeEach
    void setUp() throws IOException {
        gestor = new GestorEstadisticasGlobalesCliente(ServicioEstadisticasGlobalesEnMemoria.conDatosDeEjemplo());
        gestorSinServidor = new GestorEstadisticasGlobalesCliente(
                ServidorSimuladoEstadisticas.servicioGlobalSinServidor());
    }

    @Test
    @DisplayName("CP-CU21-47: «Desde» 31/02/2026 → error en el campo, sin llamar al servicio")
    void desdeInexistente() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestorSinServidor.solicitudes("31/02/2026", HASTA, null);

        assertFalse(r.exito());
        assertFalse(r.sinConexion(), "No se ha llamado al servicio");
        assertEquals("desde", r.campoConError());
        assertEquals("El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU21-48: «Hasta» mal escrita, vacía o anterior a «Desde» → error en el campo, sin llamar al servicio")
    void hastaNoValida() {
        ResultadoEstadisticas<List<LineaEsperasMedico>> malEscrita = gestorSinServidor.esperas(DESDE, "ayer", null);
        ResultadoEstadisticas<List<LineaUsoRecurso>> vacia = gestorSinServidor.recursos(DESDE, " ", null);
        ResultadoEstadisticas<List<LineaUsoMedico>> anterior = gestorSinServidor.medicos(DESDE, "30/11/2026", null);

        assertEquals("hasta", malEscrita.campoConError());
        assertFalse(malEscrita.sinConexion());
        assertEquals("hasta", vacia.campoConError());
        assertEquals("Falta el campo obligatorio «Hasta».", vacia.mensaje());
        assertEquals("hasta", anterior.campoConError());
        assertFalse(anterior.sinConexion());
        assertEquals("El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                anterior.mensaje());
    }

    @Test
    @DisplayName("CP-CU21-49: solicitudes con datos → líneas, «Total» al final y aviso de la adherencia")
    void solicitudesConDatos() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestor.solicitudes(DESDE, HASTA, null);

        assertTrue(r.exito());
        assertEquals(List.of(new LineaSolicitudesMedico(1, "Radiografía de tórax", 3, 3, 5, 1),
                new LineaSolicitudesMedico(4, "TAC craneal", 0, 1, 2, 2),
                new LineaSolicitudesMedico(0, "Total", 3, 4, 7, 3)), r.valor());
        assertEquals(MensajesEstadisticas.ADHERENCIA, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU21-50: uso por médico con datos → líneas, «Total» al final y su aviso")
    void medicosConDatos() {
        ResultadoEstadisticas<List<LineaUsoMedico>> r = gestor.medicos(DESDE, HASTA, null);

        assertTrue(r.exito());
        assertEquals(List.of(new LineaUsoMedico("medico1", 3, 3, 4, 1), new LineaUsoMedico("medico2", 0, 1, 3, 2),
                new LineaUsoMedico("Total", 3, 4, 7, 3)), r.valor());
        assertEquals(MensajesEstadisticas.USO_MEDICOS, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU21-51: periodo sin solicitudes → correcto, sin «Total» y con el mensaje de que no hay datos")
    void sinDatos() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> solicitudes = gestor.solicitudes("01/01/2026", "31/01/2026", null);
        ResultadoEstadisticas<List<LineaUsoMedico>> medicos = gestor.medicos("01/01/2026", "31/01/2026", null);
        ResultadoEstadisticas<List<LineaEsperasMedico>> esperas = gestor.esperas("01/01/2026", "31/01/2026", null);
        ResultadoEstadisticas<List<LineaUsoRecurso>> recursos = gestor.recursos("01/01/2026", "31/01/2026", null);

        assertTrue(solicitudes.exito());
        assertTrue(solicitudes.valor().isEmpty());
        assertEquals(MensajesEstadisticas.SIN_DATOS_GLOBAL, solicitudes.mensaje());
        assertTrue(medicos.valor().isEmpty());
        assertEquals(MensajesEstadisticas.SIN_DATOS_GLOBAL, medicos.mensaje());
        assertEquals(MensajesEstadisticas.SIN_DATOS_GLOBAL, esperas.mensaje());
        assertEquals(MensajesEstadisticas.SIN_CITAS_GLOBAL, recursos.mensaje());
    }

    @Test
    @DisplayName("CP-CU21-52: tipo de prueba inexistente → error en el campo «Tipo de prueba»")
    void tipoInexistente() {
        ResultadoEstadisticas<List<LineaUsoMedico>> r = gestor.medicos(DESDE, HASTA, 99);

        assertFalse(r.exito());
        assertEquals("idTipoPrueba", r.campoConError());
        assertEquals("El campo «Tipo de prueba» no es válido: debe ser un tipo de prueba que exista.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU21-53: el servicio falla con SIN_CONEXION → resultado sin conexión, con su mensaje")
    void sinConexion() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestorSinServidor.solicitudes(DESDE, HASTA, null);

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertNull(r.campoConError());
        assertFalse(r.mensaje().isBlank());
        assertTrue(gestorSinServidor.tiposPrueba().sinConexion());
    }

    @Test
    @DisplayName("CP-CU21-54: error que no es de campo → mensaje general y ningún campo marcado")
    void errorGeneral() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("RARO")) {
            ResultadoEstadisticas<List<LineaUsoMedico>> r =
                    new GestorEstadisticasGlobalesCliente(servidor.servicioGlobal()).medicos(DESDE, HASTA, null);

            assertFalse(r.exito());
            assertFalse(r.sinConexion());
            assertNull(r.campoConError());
            assertFalse(r.mensaje().isBlank());
        }
    }

    @Test
    @DisplayName("CP-CU21-55: esperas y recursos con datos → sus mensajes de ayuda")
    void esperasYRecursos() {
        ResultadoEstadisticas<List<LineaEsperasMedico>> esperas = gestor.esperas(DESDE, HASTA, null);
        ResultadoEstadisticas<List<LineaUsoRecurso>> recursos = gestor.recursos(DESDE, HASTA, null);

        assertEquals(2, esperas.valor().size());
        assertEquals(MensajesEstadisticas.ESPERAS_GLOBAL, esperas.mensaje());
        assertEquals(2, recursos.valor().size());
        assertEquals(MensajesEstadisticas.USO_GLOBAL, recursos.mensaje());
        assertEquals(3, gestor.tiposPrueba().valor().size());
    }
}
