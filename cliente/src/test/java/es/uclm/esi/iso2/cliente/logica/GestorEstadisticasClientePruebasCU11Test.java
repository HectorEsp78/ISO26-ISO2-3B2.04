package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioEstadisticas;
import es.uclm.esi.iso2.cliente.servicio.ServicioEstadisticas;
import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU11 (DEC-052 y DEC-096) sobre {@link GestorEstadisticasCliente}: la lógica
 * de la pantalla sin JavaFX (la capa {@code presentacion} no se prueba, DEC-060). Se usa un servicio
 * propio que anota con qué datos lo llama el gestor y devuelve lo que se le indique o lanza el error
 * pedido. Complementan a {@code GestorEstadisticasClienteTest} (CP-CU11-63 a 71).
 */
class GestorEstadisticasClientePruebasCU11Test {

    private static final String DESDE = "01/12/2026";
    private static final String HASTA = "31/12/2026";

    private ServicioRegistrador servicio;
    private GestorEstadisticasCliente gestor;

    @BeforeEach
    void setUp() {
        servicio = new ServicioRegistrador();
        gestor = new GestorEstadisticasCliente(servicio, "dr.lopez");
    }

    /** Servicio de prueba: anota la última llamada y devuelve listas o lanza el error indicado. */
    private static final class ServicioRegistrador implements ServicioEstadisticas {

        int llamadas;
        String operacion;
        String medico;
        LocalDate desde;
        LocalDate hasta;
        Integer tipo;
        List<TipoPrueba> tipos = List.of();
        List<LineaSolicitudesMedico> solicitudes = List.of();
        List<LineaEsperasMedico> esperas = List.of();
        List<LineaUsoRecurso> recursos = List.of();
        ExcepcionServicioEstadisticas fallo;

        private void anotar(String operacion, String medico, LocalDate desde, LocalDate hasta, Integer tipo) {
            llamadas++;
            this.operacion = operacion;
            this.medico = medico;
            this.desde = desde;
            this.hasta = hasta;
            this.tipo = tipo;
            if (fallo != null) {
                throw fallo;
            }
        }

        @Override
        public List<TipoPrueba> listarTiposPrueba() {
            anotar("tipos", null, null, null, null);
            return tipos;
        }

        @Override
        public List<LineaSolicitudesMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta,
                                                        Integer idTipoPrueba) {
            anotar("solicitudes", idMedico, desde, hasta, idTipoPrueba);
            return solicitudes;
        }

        @Override
        public List<LineaEsperasMedico> esperas(String idMedico, LocalDate desde, LocalDate hasta,
                                                Integer idTipoPrueba) {
            anotar("esperas", idMedico, desde, hasta, idTipoPrueba);
            return esperas;
        }

        @Override
        public List<LineaUsoRecurso> recursos(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
            anotar("recursos", idMedico, desde, hasta, idTipoPrueba);
            return recursos;
        }
    }

    private void assertLlamada(String operacion, Integer tipo) {
        assertEquals(operacion, servicio.operacion);
        assertEquals("dr.lopez", servicio.medico, "el médico es el de la sesión");
        assertEquals(LocalDate.of(2026, 12, 1), servicio.desde);
        assertEquals(LocalDate.of(2026, 12, 31), servicio.hasta);
        assertEquals(tipo, servicio.tipo);
    }

    @Test
    @DisplayName("CP-CU11-123: las tres consultas llaman al servicio con el médico de la sesión, las fechas convertidas y el tipo (nulo o elegido)")
    void cp123LlamadaAlServicio() {
        assertEquals("dr.lopez", gestor.idMedico());

        gestor.solicitudes(DESDE, HASTA, null);
        assertLlamada("solicitudes", null);
        gestor.esperas(DESDE, HASTA, 4);
        assertLlamada("esperas", 4);
        gestor.recursos(DESDE, HASTA, null);
        assertLlamada("recursos", null);
        gestor.solicitudes(DESDE, HASTA, 4);
        assertLlamada("solicitudes", 4);
        gestor.recursos(DESDE, HASTA, 4);
        assertLlamada("recursos", 4);
        assertEquals(5, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU11-124: fechas con espacios, de un 29/02 bisiesto, iguales o con «hasta» en 2099 → se llama al servicio")
    void cp124FechasValidas() {
        String[][] periodos = {{" 01/12/2026 ", "31/12/2026"}, {"29/02/2028", "29/02/2028"}, {"01/12/2026", "31/12/2099"}};
        LocalDate[][] esperados = {{LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)},
            {LocalDate.of(2028, 2, 29), LocalDate.of(2028, 2, 29)},
            {LocalDate.of(2026, 12, 1), LocalDate.of(2099, 12, 31)}};

        for (int i = 0; i < periodos.length; i++) {
            ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestor.solicitudes(periodos[i][0], periodos[i][1], null);

            assertTrue(r.exito(), "periodo " + periodos[i][0] + " – " + periodos[i][1]);
            assertEquals(esperados[i][0], servicio.desde);
            assertEquals(esperados[i][1], servicio.hasta);
        }
        assertEquals(3, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU11-125: «Desde» con día o mes inexistente o con otro formato → error en «Desde», sin llamar al servicio")
    void cp125DesdeNoValida() {
        for (String mala : new String[] {"29/02/2026", "1/12/2026", "01-12-2026", "2026-12-01", "01/13/2026",
            "00/12/2026", "texto"}) {
            ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestor.solicitudes(mala, HASTA, null);

            assertFalse(r.exito(), "desde = [" + mala + "]");
            assertFalse(r.sinConexion());
            assertEquals("desde", r.campoConError(), "desde = [" + mala + "]");
            assertEquals("El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa.", r.mensaje());
        }
        assertEquals(0, servicio.llamadas, "no se debe llamar al servicio con una fecha no válida");
    }

    @Test
    @DisplayName("CP-CU11-126: «Desde» y «Hasta» mal escritas → se marca «Desde»; «Desde» vacía y «Hasta» mal escrita → «Desde» obligatoria")
    void cp126SeMarcaPrimeroDesde() {
        ResultadoEstadisticas<List<LineaEsperasMedico>> malasLasDos = gestor.esperas("ayer", "mañana", null);
        ResultadoEstadisticas<List<LineaUsoRecurso>> desdeVaciaYHastaMala = gestor.recursos("", "texto", null);

        assertEquals("desde", malasLasDos.campoConError());
        assertEquals("El campo «Desde» no es válido: debe ser una fecha dd/mm/aaaa.", malasLasDos.mensaje());
        assertEquals("desde", desdeVaciaYHastaMala.campoConError());
        assertEquals("Falta el campo obligatorio «Desde».", desdeVaciaYHastaMala.mensaje());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU11-127: «Hasta» un día antes de «Desde» → error en «Hasta», sin llamar al servicio; «Hasta» igual a «Desde» sí se consulta")
    void cp127HastaAnteriorADesde() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> invertido = gestor.solicitudes("01/12/2026", "30/11/2026", null);

        assertFalse(invertido.exito());
        assertEquals("hasta", invertido.campoConError());
        assertEquals("El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                invertido.mensaje());
        assertEquals(0, servicio.llamadas);

        assertTrue(gestor.solicitudes("01/12/2026", "01/12/2026", null).exito());
        assertEquals(1, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU11-128: sin solicitudes (FA-04) o sin citas (FA-05) → resultado correcto con tabla vacía y su mensaje")
    void cp128TablasVaciasConSuMensaje() {
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> solicitudes = gestor.solicitudes(DESDE, HASTA, null);
        ResultadoEstadisticas<List<LineaEsperasMedico>> esperas = gestor.esperas(DESDE, HASTA, null);
        ResultadoEstadisticas<List<LineaUsoRecurso>> recursos = gestor.recursos(DESDE, HASTA, null);

        assertTrue(solicitudes.exito());
        assertTrue(solicitudes.valor().isEmpty(), "sin solicitudes tampoco hay línea «Total»");
        assertEquals("No tienes solicitudes en el periodo.", solicitudes.mensaje());
        assertTrue(esperas.exito());
        assertTrue(esperas.valor().isEmpty());
        assertEquals("No tienes solicitudes en el periodo.", esperas.mensaje());
        assertTrue(recursos.exito());
        assertTrue(recursos.valor().isEmpty());
        assertEquals("Ninguna de tus solicitudes del periodo tiene cita.", recursos.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-129: un tipo sin solicitudes terminadas no tiene adherencia (guion) y el «Total» la calcula con todas (75 %)")
    void cp129GuionYAdherenciaDelTotal() {
        servicio.solicitudes = List.of(new LineaSolicitudesMedico(1, "A", 2, 1, 0, 0),
                new LineaSolicitudesMedico(2, "B", 0, 0, 3, 1));

        ResultadoEstadisticas<List<LineaSolicitudesMedico>> r = gestor.solicitudes(DESDE, HASTA, null);

        assertTrue(r.exito());
        assertEquals(3, r.valor().size());
        LineaSolicitudesMedico total = r.valor().get(2);
        assertEquals(0, total.idTipoPrueba());
        assertEquals("Total", total.tipoPrueba());
        assertEquals(2, total.pendientes());
        assertEquals(1, total.citadas());
        assertEquals(3, total.realizadas());
        assertEquals(1, total.canceladas());
        assertEquals("—", FormatosEstadisticas.porcentaje(r.valor().get(0).adherencia()));
        assertEquals("75,0 %", FormatosEstadisticas.porcentaje(total.adherencia()));
        assertEquals(MensajesEstadisticas.ADHERENCIA, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU11-130: sin conexión en las tres consultas y en el filtro → resultado «sin conexión», sin campo marcado")
    void cp130SinConexionEnTodasLasOperaciones() {
        servicio.fallo = new ExcepcionServicioEstadisticas(CodigoError.SIN_CONEXION);
        String esperado = MensajesEstadisticas.mensaje(CodigoError.SIN_CONEXION, null);

        List<ResultadoEstadisticas<?>> resultados = List.of(gestor.solicitudes(DESDE, HASTA, null),
                gestor.esperas(DESDE, HASTA, null), gestor.recursos(DESDE, HASTA, null), gestor.tiposPrueba());

        assertFalse(esperado.isBlank());
        for (ResultadoEstadisticas<?> r : resultados) {
            assertFalse(r.exito());
            assertTrue(r.sinConexion());
            assertNull(r.campoConError());
            assertEquals(esperado, r.mensaje());
        }
    }

    @Test
    @DisplayName("CP-CU11-131: el servidor responde un error de campo → mensaje con la etiqueta del campo; otro error → sin campo marcado")
    void cp131ErroresDelServidor() {
        servicio.fallo = new ExcepcionServicioEstadisticas(CodigoError.CAMPO_NO_VALIDO, "hasta", null);
        ResultadoEstadisticas<List<LineaSolicitudesMedico>> hasta = gestor.solicitudes(DESDE, HASTA, null);
        servicio.fallo = new ExcepcionServicioEstadisticas(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba", null);
        ResultadoEstadisticas<List<LineaEsperasMedico>> tipo = gestor.esperas(DESDE, HASTA, null);
        servicio.fallo = new ExcepcionServicioEstadisticas(CodigoError.PETICION_NO_VALIDA);
        ResultadoEstadisticas<List<LineaUsoRecurso>> peticion = gestor.recursos(DESDE, HASTA, null);

        assertFalse(hasta.exito());
        assertEquals("hasta", hasta.campoConError());
        assertEquals("El campo «Hasta» no es válido: debe ser una fecha dd/mm/aaaa que no sea anterior a «Desde».",
                hasta.mensaje());
        assertEquals("idTipoPrueba", tipo.campoConError());
        assertEquals("Falta el campo obligatorio «Tipo de prueba».", tipo.mensaje());
        assertFalse(peticion.exito());
        assertFalse(peticion.sinConexion());
        assertNull(peticion.campoConError());
        assertFalse(peticion.mensaje().isBlank());
    }

    @Test
    @DisplayName("CP-CU11-132: el filtro de tipos devuelve todos los del servidor, también los inactivos, y no muestra ningún mensaje")
    void cp132TiposDePruebaParaElFiltro() {
        List<TipoPrueba> tipos = List.of(new TipoPrueba(1, "Radiografía", 15),
                new TipoPrueba(3, "Resonancia antigua", 45, "", false, false, false));
        servicio.tipos = tipos;

        ResultadoEstadisticas<List<TipoPrueba>> r = gestor.tiposPrueba();

        assertTrue(r.exito());
        assertEquals(tipos, r.valor());
        assertEquals("", r.mensaje());
        assertEquals("tipos", servicio.operacion);
    }
}
