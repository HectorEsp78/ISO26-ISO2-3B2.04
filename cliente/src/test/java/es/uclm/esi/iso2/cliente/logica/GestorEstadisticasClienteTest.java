package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ServicioEstadisticasEnMemoria;
import es.uclm.esi.iso2.cliente.servicio.ServidorSimuladoEstadisticas;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;

import java.io.IOException;
import java.util.List;

import org.junit.jupiter.api.*;

/** Pruebas de la lógica de CU11 en el cliente, con los datos de ejemplo de diciembre de 2026. */
class GestorEstadisticasClienteTest {

    private static final String DESDE = "01/12/2026";
    private static final String HASTA = "31/12/2026";

    private GestorEstadisticasCliente gestor;
    /** Gestor sin servidor: si llamase al servicio, el resultado sería «sin conexión». */
    private GestorEstadisticasCliente gestorSinServidor;

    @BeforeEach
    void setUp() throws IOException {
        gestor = new GestorEstadisticasCliente(ServicioEstadisticasEnMemoria.conDatosDeEjemplo("medico1"), "medico1");
        gestorSinServidor = new GestorEstadisticasCliente(ServidorSimuladoEstadisticas.servicioSinServidor(),
                "medico1");
    }

    @Test
    @DisplayName("CP-CU11-63: «Desde» 31/02/2026 → error en el campo, sin llamar al servicio")
    void desdeInexistente() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestorSinServidor.solicitudes("31/02/2026", HASTA, null);

        assertFalse(r.exito());
        assertFalse(r.sinConexion(), "No se ha llamado al servicio");
        assertEquals("desde", r.campoConError());
        assertEquals("El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-64: «Hasta» mal escrita o vacía → error en el campo, sin llamar al servicio")
    void hastaNoValida() {
        ResultadoEstadisticas<List<LineaEsperasMedico>> malEscrita = gestorSinServidor.esperas(DESDE, "ayer", null);
        ResultadoEstadisticas<List<LineaUsoRecurso>> vacia = gestorSinServidor.recursos(DESDE, " ", null);

        assertEquals("hasta", malEscrita.campoConError());
        assertFalse(malEscrita.sinConexion());
        assertEquals("hasta", vacia.campoConError());
        assertEquals("Falta el campo obligatorio «Hasta».", vacia.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-65: médico vacío → error de médico, sin llamar al servicio")
    void medicoVacio() {
        GestorEstadisticasCliente sinMedico = new GestorEstadisticasCliente(
                ServicioEstadisticasEnMemoria.conDatosDeEjemplo("medico1"), "");

        ResultadoEstadisticas<List<LineaUsoRecurso>> r = sinMedico.recursos(DESDE, HASTA, null);

        assertFalse(r.exito());
        assertEquals("idMedico", r.campoConError());
        assertEquals("Falta el campo obligatorio «Médico».", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-66: solicitudes con datos → líneas, «Total» al final y aviso de qué es la adherencia")
    void solicitudesConTotal() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestor.solicitudes(DESDE, HASTA, null);

        assertTrue(r.exito());
        assertEquals(3, r.valor().size());
        LineaSolicitudesMedico total = r.valor().get(2);
        assertEquals(LineaSolicitudesMedico.NOMBRE_TOTAL, total.tipoPrueba());
        assertEquals(17, total.total());
        assertEquals(MensajesEstadisticas.ADHERENCIA, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-67: periodo sin solicitudes → correcto, sin «Total» y con el mensaje de que no hay datos")
    void sinDatos() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> solicitudes = gestor.solicitudes("01/01/2025", "31/01/2025",
                null);
        ResultadoEstadisticas<List<LineaEsperasMedico>> esperas = gestor.esperas("01/01/2025", "31/01/2025", null);
        ResultadoEstadisticas<List<LineaUsoRecurso>> recursos = gestor.recursos("01/01/2025", "31/01/2025", null);

        assertTrue(solicitudes.exito());
        assertTrue(solicitudes.valor().isEmpty());
        assertEquals(MensajesEstadisticas.SIN_DATOS, solicitudes.mensaje());
        assertEquals(MensajesEstadisticas.SIN_DATOS, esperas.mensaje());
        assertEquals(MensajesEstadisticas.SIN_CITAS, recursos.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-68: esperas y recursos con datos → sus mensajes de ayuda")
    void conDatos() {
        assertEquals(MensajesEstadisticas.ESPERAS, gestor.esperas(DESDE, HASTA, null).mensaje());
        assertEquals(MensajesEstadisticas.USO, gestor.recursos(DESDE, HASTA, null).mensaje());
        assertEquals("medico1", gestor.idMedico());
    }

    @Test
    @DisplayName("CP-CU11-69: tipo de prueba inexistente → error en el campo «Tipo de prueba»")
    void tipoInexistente() {
        ResultadoEstadisticas<List<LineaUsoRecurso>> r = gestor.recursos(DESDE, HASTA, 99);

        assertFalse(r.exito());
        assertEquals("idTipoPrueba", r.campoConError());
        assertEquals("El campo «Tipo de prueba» no es válido: debe ser un tipo de prueba que exista.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-70: el servicio falla con SIN_CONEXION → resultado sin conexión, con su mensaje")
    void sinConexion() {
        ResultadoEstadisticas<List<LineaEsperasMedico>> r = gestorSinServidor.esperas(DESDE, HASTA, null);
        ResultadoEstadisticas<List<TipoPrueba>> tipos = gestorSinServidor.tiposPrueba();

        assertTrue(r.sinConexion());
        assertTrue(tipos.sinConexion());
        assertEquals(MensajesError.mensaje(es.uclm.esi.iso2.comun.protocolo.CodigoError.SIN_CONEXION, null),
                r.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-71: error que no es de campo → mensaje general y ningún campo marcado")
    void errorNoDeCampo() throws IOException {
        try (ServidorSimuladoEstadisticas servidor = new ServidorSimuladoEstadisticas("ERROR;ERROR_INTERNO")) {
            GestorEstadisticasCliente g = new GestorEstadisticasCliente(servidor.servicio(), "medico1");

            ResultadoEstadisticas<List<LineaUsoRecurso>> r = g.recursos(DESDE, HASTA, null);

            assertFalse(r.exito());
            assertFalse(r.sinConexion());
            assertTrue(r.campo().isEmpty());
        }
    }
}
