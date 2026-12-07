package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioSolicitudes;
import es.uclm.esi.iso2.cliente.servicio.ServicioSolicitudesEnMemoria;
import es.uclm.esi.iso2.comun.dominio.DatosSolicitud;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.dominio.Solicitud;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloSolicitudes;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU06 (DEC-096) sobre {@link GestorSolicitudesCliente}: la lógica de la
 * pantalla sin JavaFX (la capa {@code presentacion} no se prueba). El servicio en memoria se usa
 * para los caminos correctos y un servicio que falla a propósito para los errores del servidor.
 */
class GestorSolicitudesClientePruebasCU06Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ =
            Clock.fixed(LocalDateTime.of(2026, 12, 7, 9, 30).atZone(ZONA).toInstant(), ZONA);
    private static final String MEDICO = "dr.lopez";
    private static final String DNI = "12345678Z";

    private ServicioSolicitudesEnMemoria servicio;
    private GestorSolicitudesCliente gestor;
    private TipoPrueba radiografia;
    private TipoPrueba tac;

    @BeforeEach
    void preparar() {
        servicio = new ServicioSolicitudesEnMemoria(RELOJ);
        gestor = new GestorSolicitudesCliente(servicio, MEDICO);
        List<TipoPrueba> tipos = gestor.cargarTiposPrueba().valor();
        radiografia = tipos.get(0);
        tac = tipos.stream().filter(t -> t.id() == 4).findFirst().orElseThrow();
    }

    /** Servicio cuyas operaciones siempre fallan con el error indicado. */
    private static GestorSolicitudesCliente gestorQueFalla(CodigoError codigo, String detalle) {
        ServicioSolicitudesEnMemoria falla = new ServicioSolicitudesEnMemoria(RELOJ) {
            @Override
            public synchronized Solicitud crear(String idMedico, DatosSolicitud datos) {
                throw new ExcepcionServicioSolicitudes(codigo, detalle, null);
            }
        };
        return new GestorSolicitudesCliente(falla, MEDICO);
    }

    private static void assertError(ResultadoSolicitudes<?> r, String campo, String fragmentoDelMensaje) {
        assertFalse(r.exito());
        assertFalse(r.sinConexion());
        assertEquals(campo, r.campoConError());
        assertTrue(r.mensaje().contains(fragmentoDelMensaje), r.mensaje());
    }

    @Test
    void cp01SolicitudValidaMuestraElIdentificadorYQuedaPendiente() {
        ResultadoSolicitudes<Solicitud> r = gestor.crear(DNI, radiografia, "Tos", "Descartar neumonía",
                Prioridad.ORDINARIO);

        assertTrue(r.exito());
        assertEquals("Solicitud registrada con el identificador " + r.valor().id() + ".", r.mensaje());
        assertEquals("PENDIENTE_DE_CITAR", r.valor().estado().name());
        assertEquals(MEDICO, r.valor().idMedico());
    }

    @Test
    void cp02Cp03LasTresPrioridadesSeAceptan() {
        for (Prioridad p : Prioridad.values()) {
            ResultadoSolicitudes<Solicitud> r = gestor.crear(DNI, radiografia, "x", "y", p);
            assertTrue(r.exito(), p.name());
            assertEquals(p, r.valor().prioridad());
        }
        assertEquals(3, Prioridad.values().length);
    }

    @Test
    void cp04PrioridadSinElegirNoTieneValorPorDefecto() {
        assertError(gestor.crear(DNI, radiografia, "x", "y", null),
                ProtocoloSolicitudes.CAMPO_PRIORIDAD, "Prioridad");
    }

    @Test
    void cp05DniVacioIndicaQueFaltaElCampo() {
        assertError(gestor.crear("", radiografia, "x", "y", Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_DNI, "Falta el campo obligatorio «DNI/NIE»");
    }

    @Test
    void cp06DniNoValidoIndicaElFormato() {
        assertError(gestor.crear("1234", radiografia, "x", "y", Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_DNI, "no es válido");
    }

    @Test
    void cp07PacienteNoRegistradoDevuelveElErrorDelServidorEnElCampoDni() {
        ResultadoSolicitudes<Solicitud> r = gestorQueFalla(CodigoError.PACIENTE_NO_ENCONTRADO,
                ProtocoloSolicitudes.CAMPO_DNI).crear(DNI, radiografia, "x", "y", Prioridad.URGENTE);

        assertFalse(r.exito());
        assertFalse(r.sinConexion());
        assertEquals(ProtocoloSolicitudes.CAMPO_DNI, r.campoConError());
        assertFalse(r.mensaje().isBlank());
    }

    @Test
    void cp08PacienteDeBajaNoSePuedeSeleccionarEInformaDelMotivo() {
        ResultadoSolicitudes<Solicitud> r = gestor.crear("87654321X", radiografia, "x", "y", Prioridad.URGENTE);

        assertFalse(r.exito());
        assertEquals(ProtocoloSolicitudes.CAMPO_DNI, r.campoConError());
        assertFalse(r.mensaje().isBlank());
    }

    @Test
    void cp09TipoSinElegirIndicaQueFaltaElCampo() {
        assertError(gestor.crear(DNI, null, "x", "y", Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, "Tipo de prueba");
    }

    @Test
    void cp12TipoInactivoDelServidorSeMuestraEnElCampoDelTipo() {
        ResultadoSolicitudes<Solicitud> r = gestorQueFalla(CodigoError.TIPO_PRUEBA_INACTIVO,
                ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA).crear(DNI, radiografia, "x", "y", Prioridad.URGENTE);

        assertFalse(r.exito());
        assertEquals(ProtocoloSolicitudes.CAMPO_TIPO_PRUEBA, r.campoConError());
        assertFalse(r.mensaje().isBlank());
    }

    @Test
    void cp13Cp14IndicacionVaciaOSoloEspacios() {
        assertError(gestor.crear(DNI, radiografia, "", "y", Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_INDICACION, "Indicación clínica");
        assertError(gestor.crear(DNI, radiografia, "    ", "y", Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_INDICACION, "Indicación clínica");
    }

    @Test
    void cp15Cp16IndicacionFronteras500Y501() {
        assertTrue(gestor.crear(DNI, radiografia, "i".repeat(500), "y", Prioridad.URGENTE).exito());
        assertError(gestor.crear(DNI, radiografia, "i".repeat(501), "y", Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_INDICACION, "de 1 a 500 caracteres");
    }

    @Test
    void cp17Cp18Justificacion() {
        assertError(gestor.crear(DNI, radiografia, "x", "  ", Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_JUSTIFICACION, "Justificación");
        assertTrue(gestor.crear(DNI, radiografia, "x", "j".repeat(500), Prioridad.URGENTE).exito());
        assertError(gestor.crear(DNI, radiografia, "x", "j".repeat(501), Prioridad.URGENTE),
                ProtocoloSolicitudes.CAMPO_JUSTIFICACION, "de 1 a 500 caracteres");
    }

    @Test
    void cp20LosEspaciosYElDniEnMinusculasSeNormalizanAntesDeEnviar() {
        ResultadoSolicitudes<Solicitud> r = gestor.crear("  12345678z ", radiografia, "  Dolor ", " Motivo  ",
                Prioridad.PREFERENTE);

        assertTrue(r.exito());
        assertEquals(DNI, r.valor().dniPaciente());
        assertEquals("Dolor", r.valor().indicacionClinica());
        assertEquals("Motivo", r.valor().justificacion());
    }

    @Test
    void cp22ConVariosErroresMuestraSoloElPrimero() {
        assertError(gestor.crear("", null, "", "", null), ProtocoloSolicitudes.CAMPO_DNI, "DNI/NIE");
    }

    @Test
    void cp25SinConexionSeInformaSinPerderLaPantalla() {
        ResultadoSolicitudes<Solicitud> r = gestorQueFalla(CodigoError.SIN_CONEXION, null)
                .crear(DNI, radiografia, "x", "y", Prioridad.URGENTE);

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertTrue(r.campo().isEmpty());
        assertFalse(r.mensaje().isBlank());
    }

    @Test
    void cp25bSinConexionAlCargarElCatalogoTambienSeMarca() {
        ServicioSolicitudesEnMemoria sinRed = new ServicioSolicitudesEnMemoria(RELOJ) {
            @Override
            public synchronized List<TipoPrueba> listarTiposPruebaActivos() {
                throw new ExcepcionServicioSolicitudes(CodigoError.SIN_CONEXION);
            }
        };

        ResultadoSolicitudes<List<TipoPrueba>> r = new GestorSolicitudesCliente(sinRed, MEDICO).cargarTiposPrueba();

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
    }

    @Test
    void cp28AlElegirUnTipoSeDisponeDeSusRequisitos() {
        assertTrue(tac.requiereContraste());
        assertTrue(tac.requiereConsentimiento());
        assertEquals("Retirar objetos metálicos", FormatosSolicitudes.preparacion(tac));
        assertEquals("Sí", FormatosSolicitudes.aPantalla(tac.requiereContraste()));
        assertEquals("No", FormatosSolicitudes.aPantalla(radiografia.requiereContraste()));
        assertNotNull(FormatosSolicitudes.preparacion(radiografia));
    }

    @Test
    void cp29SoloSeOfrecenTiposActivos() {
        servicio.anadirTipo(new TipoPrueba(9, "Tipo retirado", 10, "", false, false, false));

        List<TipoPrueba> tipos = gestor.cargarTiposPrueba().valor();

        assertEquals(5, tipos.size());
        assertTrue(tipos.stream().allMatch(TipoPrueba::activo));
    }

    @Test
    void cp30BuscarTrasCrearDevuelveLaSolicitudDelMedico() {
        gestor.crear(DNI, radiografia, "x", "y", Prioridad.URGENTE);

        ResultadoSolicitudes<List<Solicitud>> r = gestor.buscar("", null, "", "");

        assertTrue(r.exito());
        assertEquals(1, r.valor().size());
    }
}
