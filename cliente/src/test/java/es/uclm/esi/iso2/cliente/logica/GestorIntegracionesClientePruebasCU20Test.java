package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioIntegracion;
import es.uclm.esi.iso2.cliente.servicio.ServicioIntegracion;
import es.uclm.esi.iso2.cliente.servicio.ServicioIntegracionEnMemoria;
import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link GestorIntegracionesCliente}: qué datos llegan al
 * servicio, cuándo no se le llama, el aviso de volver a probar y cada fallo del servicio. Complementan
 * a {@code GestorIntegracionesClienteTest} (CP-CU20-72 a 78), que no se modifica.
 */
class GestorIntegracionesClientePruebasCU20Test {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-14T21:15:00Z"), ZoneOffset.UTC);
    private static final SistemaExterno FALLIDA = new SistemaExterno(1, "PACS", TipoSistemaExterno.RIS_PACS,
            "https://pacs.example/x", true, EstadoConexion.FALLIDA, LocalDateTime.of(2026, 12, 1, 10, 0));
    private static final SistemaExterno CORRECTA = new SistemaExterno(2, "Historia clínica", TipoSistemaExterno.HCE,
            "https://hce.example/fhir", true, EstadoConexion.CORRECTA, LocalDateTime.of(2026, 12, 1, 10, 0));

    /** Servicio que anota lo que recibe y, si se le indica, falla con un código. */
    private static final class ServicioAnotador implements ServicioIntegracion {
        private final ExcepcionServicioIntegracion error;
        private final List<String> llamadas = new ArrayList<>();

        ServicioAnotador(CodigoError codigo, String detalle) {
            this.error = codigo == null ? null : new ExcepcionServicioIntegracion(codigo, detalle, null);
        }

        private void anotar(String llamada) {
            llamadas.add(llamada);
            if (error != null) {
                throw error;
            }
        }

        @Override
        public List<SistemaExterno> sistemas() {
            anotar("sistemas");
            return List.of();
        }

        @Override
        public SistemaExterno crear(String nombre, TipoSistemaExterno tipo, String direccion) {
            anotar("crear " + nombre + "|" + tipo + "|" + direccion);
            return CORRECTA;
        }

        @Override
        public SistemaExterno modificar(int id, String nombre, TipoSistemaExterno tipo, String direccion) {
            anotar("modificar " + id);
            return CORRECTA;
        }

        @Override
        public SistemaExterno cambiarEstado(int id, boolean activo) {
            anotar("estado " + id);
            return CORRECTA;
        }

        @Override
        public PruebaConexion probarConexion(int id) {
            anotar("probar " + id);
            return new PruebaConexion(CORRECTA, "ok");
        }
    }

    @Test
    @DisplayName("CP-CU20-168: crear con nombre y dirección con espacios en los extremos → el servicio los recibe sin espacios y el mensaje es el de alta")
    void cp168CrearSinLosEspaciosDeLosExtremos() {
        ServicioAnotador servicio = new ServicioAnotador(null, null);

        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(servicio)
                .crear("  Laboratorio  ", TipoSistemaExterno.HCE, "  https://lab.example  ");

        assertTrue(r.exito());
        assertEquals(List.of("crear Laboratorio|HCE|https://lab.example"), servicio.llamadas);
        assertTrue(r.mensaje().startsWith("Sistema externo dado de alta"), r.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-169: modificar solo el tipo de un sistema FALLIDA → mensaje con el aviso de volver a probar la conexión")
    void cp169ModificarElTipoAvisaDeVolverAProbar() {
        ServicioIntegracionEnMemoria memoria = new ServicioIntegracionEnMemoria(List.of(FALLIDA), RELOJ);

        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(memoria)
                .modificar(FALLIDA, "PACS", TipoSistemaExterno.HCE, "https://pacs.example/x");

        assertTrue(r.exito());
        assertEquals(EstadoConexion.SIN_PROBAR, r.valor().estadoConexion());
        assertTrue(r.mensaje().contains("vuelve a probar la conexión"), r.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-170: modificar solo el nombre de un sistema CORRECTA → «Sistema externo modificado.» sin aviso")
    void cp170ModificarElNombreNoAvisa() {
        ServicioIntegracionEnMemoria memoria = new ServicioIntegracionEnMemoria(List.of(CORRECTA), RELOJ);

        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(memoria)
                .modificar(CORRECTA, "Historia clínica nueva", TipoSistemaExterno.HCE, "https://hce.example/fhir");

        assertTrue(r.exito());
        assertEquals("Sistema externo modificado.", r.mensaje());
        assertEquals(EstadoConexion.CORRECTA, r.valor().estadoConexion());
    }

    @Test
    @DisplayName("CP-CU20-171: crear sin elegir tipo → no llama al servicio; campo «tipo» y «Falta el campo obligatorio «Tipo».»")
    void cp171CrearSinTipo() {
        ServicioAnotador servicio = new ServicioAnotador(null, null);

        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(servicio)
                .crear("Laboratorio", null, "https://lab.example");

        assertFalse(r.exito());
        assertTrue(servicio.llamadas.isEmpty());
        assertEquals(ProtocoloIntegracion.CAMPO_TIPO, r.campoConError());
        assertEquals("Falta el campo obligatorio «Tipo».", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-172: crear con «ftp://x.example» y tipo HCE → no llama al servicio; campo «direccion» con lo esperado")
    void cp172CrearConEsquemaQueElTipoNoAdmite() {
        ServicioAnotador servicio = new ServicioAnotador(null, null);

        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(servicio)
                .crear("Laboratorio", TipoSistemaExterno.HCE, "ftp://x.example");

        assertFalse(r.exito());
        assertTrue(servicio.llamadas.isEmpty());
        assertEquals(ProtocoloIntegracion.CAMPO_DIRECCION, r.campoConError());
        assertTrue(r.mensaje().contains("Dirección") && r.mensaje().contains("https o http"), r.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-173: crear con un nombre de 101 caracteres → no llama al servicio; campo «nombre»")
    void cp173CrearConNombreDemasiadoLargo() {
        ServicioAnotador servicio = new ServicioAnotador(null, null);

        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(servicio)
                .crear("n".repeat(101), TipoSistemaExterno.HCE, "https://lab.example");

        assertFalse(r.exito());
        assertTrue(servicio.llamadas.isEmpty());
        assertEquals(ProtocoloIntegracion.CAMPO_NOMBRE, r.campoConError());
    }

    @Test
    @DisplayName("CP-CU20-174: el servidor responde CAMPO_NO_VALIDO sin campo → ningún campo marcado y mensaje genérico")
    void cp174CampoNoValidoSinCampo() {
        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(
                new ServicioAnotador(CodigoError.CAMPO_NO_VALIDO, null))
                .crear("Laboratorio", TipoSistemaExterno.HCE, "https://lab.example");

        assertFalse(r.exito());
        assertNull(r.campoConError());
        assertEquals("Hay un campo con un formato no válido.", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-175: el servidor responde RESPUESTA_NO_VALIDA → mensaje de error general, sin campo y sin marcar «sin conexión»")
    void cp175RespuestaNoValida() {
        ResultadoIntegracion<SistemaExterno> r = new GestorIntegracionesCliente(
                new ServicioAnotador(CodigoError.RESPUESTA_NO_VALIDA, null))
                .crear("Laboratorio", TipoSistemaExterno.HCE, "https://lab.example");

        assertFalse(r.exito());
        assertNull(r.campoConError());
        assertFalse(r.sinConexion());
        assertFalse(r.mensaje().isBlank());
    }

    @Test
    @DisplayName("CP-CU20-176: el servicio lanza SIN_CONEXION al listar → sinConexion = true y sin campo")
    void cp176ListarSinConexion() {
        ResultadoIntegracion<List<SistemaExterno>> r = new GestorIntegracionesCliente(
                new ServicioAnotador(CodigoError.SIN_CONEXION, null)).sistemas();

        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertNull(r.campoConError());
    }
}
