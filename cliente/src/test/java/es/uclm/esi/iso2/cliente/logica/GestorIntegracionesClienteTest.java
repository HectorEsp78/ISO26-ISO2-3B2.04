package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Clase de control del cliente de CU20 con el servicio en memoria y con un servicio que falla. */
class GestorIntegracionesClienteTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-14T21:15:00Z"), ZoneOffset.UTC);
    private static final SistemaExterno HCE = new SistemaExterno(1, "Historia clínica", TipoSistemaExterno.HCE,
            "https://hce.example/fhir", true, EstadoConexion.CORRECTA, LocalDateTime.of(2026, 12, 1, 10, 0));
    private static final SistemaExterno PACS = new SistemaExterno(2, "PACS antiguo", TipoSistemaExterno.RIS_PACS,
            "dicom://pacs.invalid:104", true, EstadoConexion.SIN_PROBAR, null);

    private ServicioIntegracionEnMemoria memoria;
    private GestorIntegracionesCliente gestor;

    @BeforeEach
    void preparar() {
        memoria = new ServicioIntegracionEnMemoria(List.of(HCE, PACS), RELOJ);
        gestor = new GestorIntegracionesCliente(memoria);
    }

    /** Servicio que siempre lanza el código indicado y anota si se le ha llamado. */
    private static final class ServicioQueFalla implements ServicioIntegracion {
        private final ExcepcionServicioIntegracion error;
        private final List<String> llamadas = new ArrayList<>();

        ServicioQueFalla(CodigoError codigo, String detalle) {
            this.error = new ExcepcionServicioIntegracion(codigo, detalle, null);
        }

        private <T> T fallar(String op) {
            llamadas.add(op);
            throw error;
        }

        @Override
        public List<SistemaExterno> sistemas() {
            return fallar("sistemas");
        }

        @Override
        public SistemaExterno crear(String nombre, TipoSistemaExterno tipo, String direccion) {
            return fallar("crear");
        }

        @Override
        public SistemaExterno modificar(int id, String nombre, TipoSistemaExterno tipo, String direccion) {
            return fallar("modificar");
        }

        @Override
        public SistemaExterno cambiarEstado(int id, boolean activo) {
            return fallar("estado");
        }

        @Override
        public PruebaConexion probarConexion(int id) {
            return fallar("probar");
        }
    }

    @Test
    @DisplayName("CP-CU20-72: listar devuelve los sistemas y avisa si no hay ninguno")
    void listar() {
        ResultadoIntegracion<List<SistemaExterno>> r = gestor.sistemas();
        assertTrue(r.exito());
        assertEquals(2, r.valor().size());
        assertEquals("", r.mensaje());
        ResultadoIntegracion<List<SistemaExterno>> vacio =
                new GestorIntegracionesCliente(new ServicioIntegracionEnMemoria(List.of(), RELOJ)).sistemas();
        assertEquals(MensajesIntegracion.SIN_SISTEMAS, vacio.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-73: dar de alta un sistema válido; los datos no válidos no llegan al servicio")
    void crear() {
        ResultadoIntegracion<SistemaExterno> r = gestor.crear(" PACS nuevo ", TipoSistemaExterno.RIS_PACS,
                " dicom://pacs.example:104 ");
        assertTrue(r.exito());
        assertEquals("PACS nuevo", r.valor().nombre());
        assertEquals(MensajesIntegracion.SISTEMA_CREADO, r.mensaje());

        ServicioQueFalla falla = new ServicioQueFalla(CodigoError.SIN_CONEXION, null);
        GestorIntegracionesCliente g = new GestorIntegracionesCliente(falla);
        ResultadoIntegracion<SistemaExterno> sinTipo = g.crear("X", null, "https://x.example");
        assertFalse(sinTipo.exito());
        assertEquals(ProtocoloIntegracion.CAMPO_TIPO, sinTipo.campoConError());
        assertEquals(ProtocoloIntegracion.CAMPO_NOMBRE, g.crear("", TipoSistemaExterno.HCE, "https://x.example").campoConError());
        assertEquals(ProtocoloIntegracion.CAMPO_DIRECCION, g.crear("X", TipoSistemaExterno.HCE, "dicom://x").campoConError());
        assertTrue(falla.llamadas.isEmpty());
    }

    @Test
    @DisplayName("CP-CU20-74: alta con un nombre repetido señala el campo «Nombre»")
    void crearDuplicado() {
        ResultadoIntegracion<SistemaExterno> r = gestor.crear("historia CLÍNICA", TipoSistemaExterno.HCE, "https://x.example");
        assertFalse(r.exito());
        assertEquals(ProtocoloIntegracion.CAMPO_NOMBRE, r.campoConError());
        assertEquals(MensajesIntegracion.mensaje(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null), r.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-75: modificar sin elegir sistema señala la tabla; cambiar la dirección avisa de volver a probar")
    void modificar() {
        assertEquals(ProtocoloIntegracion.CAMPO_ID,
                gestor.modificar(null, "X", TipoSistemaExterno.HCE, "https://x.example").campoConError());
        assertEquals(ProtocoloIntegracion.CAMPO_DIRECCION,
                gestor.modificar(HCE, "X", TipoSistemaExterno.HCE, "").campoConError());

        ResultadoIntegracion<SistemaExterno> nombre = gestor.modificar(HCE, "HCE central", TipoSistemaExterno.HCE,
                "https://hce.example/fhir");
        assertEquals(MensajesIntegracion.SISTEMA_MODIFICADO, nombre.mensaje());
        assertEquals(EstadoConexion.CORRECTA, nombre.valor().estadoConexion());

        ResultadoIntegracion<SistemaExterno> direccion = gestor.modificar(nombre.valor(), "HCE central",
                TipoSistemaExterno.HCE, "https://hce2.example/fhir");
        assertEquals(MensajesIntegracion.SISTEMA_MODIFICADO_SIN_PROBAR, direccion.mensaje());

        ResultadoIntegracion<SistemaExterno> otraVez = gestor.modificar(direccion.valor(), "HCE", TipoSistemaExterno.HCE,
                "https://hce3.example/fhir");
        assertEquals(MensajesIntegracion.SISTEMA_MODIFICADO, otraVez.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-76: activar y desactivar, con su mensaje; sin elegir sistema señala la tabla")
    void cambiarEstado() {
        ResultadoIntegracion<SistemaExterno> off = gestor.cambiarEstado(HCE, false);
        assertFalse(off.valor().activo());
        assertEquals(MensajesIntegracion.SISTEMA_DESACTIVADO, off.mensaje());
        assertEquals(MensajesIntegracion.SISTEMA_ACTIVADO, gestor.cambiarEstado(off.valor(), true).mensaje());
        assertEquals(ProtocoloIntegracion.CAMPO_ID, gestor.cambiarEstado(null, true).campoConError());
    }

    @Test
    @DisplayName("CP-CU20-77: probar la conexión: correcta, fallida (no es un error de la operación) e inactivo")
    void probar() {
        ResultadoIntegracion<PruebaConexion> ok = gestor.probarConexion(HCE);
        assertTrue(ok.exito());
        assertTrue(ok.mensaje().startsWith("Conexión correcta."));

        ResultadoIntegracion<PruebaConexion> mal = gestor.probarConexion(PACS);
        assertTrue(mal.exito());
        assertFalse(mal.valor().correcta());
        assertTrue(mal.mensaje().startsWith("La conexión ha fallado."));

        memoria.cambiarEstado(2, false);
        ResultadoIntegracion<PruebaConexion> inactivo = gestor.probarConexion(PACS);
        assertFalse(inactivo.exito());
        assertEquals(ProtocoloIntegracion.CAMPO_ID, inactivo.campoConError());
        assertEquals(ProtocoloIntegracion.CAMPO_ID, gestor.probarConexion(null).campoConError());
    }

    @Test
    @DisplayName("CP-CU20-78: sin conexión se avisa sin señalar ningún campo; otros errores del servidor se traducen")
    void erroresDelServidor() {
        GestorIntegracionesCliente sinRed = new GestorIntegracionesCliente(new ServicioQueFalla(CodigoError.SIN_CONEXION, null));
        ResultadoIntegracion<List<SistemaExterno>> r = sinRed.sistemas();
        assertTrue(r.sinConexion());
        assertNull(r.campoConError());

        GestorIntegracionesCliente noEncontrado = new GestorIntegracionesCliente(
                new ServicioQueFalla(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null));
        assertEquals(ProtocoloIntegracion.CAMPO_ID, noEncontrado.cambiarEstado(HCE, false).campoConError());

        GestorIntegracionesCliente campo = new GestorIntegracionesCliente(
                new ServicioQueFalla(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_DIRECCION));
        assertEquals(ProtocoloIntegracion.CAMPO_DIRECCION,
                campo.modificar(HCE, "X", TipoSistemaExterno.HCE, "https://x.example").campoConError());

        GestorIntegracionesCliente otro = new GestorIntegracionesCliente(
                new ServicioQueFalla(CodigoError.RESPUESTA_NO_VALIDA, null));
        ResultadoIntegracion<PruebaConexion> raro = otro.probarConexion(HCE);
        assertFalse(raro.exito());
        assertFalse(raro.sinConexion());
        assertNull(raro.campoConError());
    }
}
