package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
import es.uclm.esi.iso2.servidor.integracion.BaseDatosIntegracion;
import es.uclm.esi.iso2.servidor.integracion.IAdaptadorSistemaExterno;
import es.uclm.esi.iso2.servidor.integracion.IntegracionDAO;
import es.uclm.esi.iso2.servidor.integracion.IntegracionService;
import es.uclm.esi.iso2.servidor.integracion.RegistroAdaptadores;
import es.uclm.esi.iso2.servidor.integracion.RespuestaAdaptador;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link OperacionesIntegracion} con el servicio real y H2:
 * texto de los argumentos (espacios, mayúsculas, números fuera de rango), campos vacíos y número de
 * argumentos, cada uno aislado. Complementan a {@code OperacionesIntegracionTest} (CP-CU20-44 a 50),
 * que usa un servicio simulado y no se modifica.
 */
class OperacionesIntegracionPruebasCU20Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = Clock.fixed(ZonedDateTime.of(2026, 12, 14, 22, 15, 42, 0, ZONA).toInstant(), ZONA);
    private static final String SISTEMA_VALIDO = "HCE;https://x.example";

    private IntegracionDAO dao;
    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        dao = new IntegracionDAO(BaseDatosIntegracion.nueva());
        registrar(RegistroAdaptadores.conSimulados());
    }

    private void registrar(RegistroAdaptadores adaptadores) {
        manejador = new ManejadorPeticiones();
        OperacionesIntegracion.registrar(manejador, new IntegracionService(dao, adaptadores, RELOJ));
    }

    private String atender(String linea) {
        return manejador.atender(linea);
    }

    private static List<String> datos(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0), linea);
        return campos.subList(1, campos.size());
    }

    private static final class AdaptadorSinDetalle implements IAdaptadorSistemaExterno {
        @Override
        public TipoSistemaExterno tipo() {
            return TipoSistemaExterno.HCE;
        }

        @Override
        public RespuestaAdaptador comprobarConexion(String direccion) {
            return new RespuestaAdaptador(true, null);
        }
    }

    @Test
    @DisplayName("CP-CU20-150: alta con «;» y «\\» escapados en el nombre → OK y, al listar, el nombre vuelve idéntico")
    void cp150NombreConSeparadoresPorElProtocolo() {
        String nombre = "PACS; norte \\ x";

        datos(atender(ProtocoloIntegracion.peticionCrear(nombre, TipoSistemaExterno.RIS_PACS, "dicom://p.example")));

        List<SistemaExterno> lista = ProtocoloIntegracion.sistemasDesdeCampos(
                datos(atender(ProtocoloIntegracion.peticionListar())));
        assertTrue(lista.stream().anyMatch(s -> s.nombre().equals(nombre)), lista.toString());
    }

    @Test
    @DisplayName("CP-CU20-151: alta con el tipo « HCE » con espacios → OK con tipo HCE")
    void cp151TipoConEspacios() {
        SistemaExterno s = ProtocoloIntegracion.sistemaDesdeCampos(
                datos(atender("CREAR_SISTEMA_EXTERNO;Laboratorio; HCE ;https://lab.example")));

        assertEquals(TipoSistemaExterno.HCE, s.tipo());
        assertEquals("Laboratorio", s.nombre());
    }

    @Test
    @DisplayName("CP-CU20-152: cambiar el estado con « false » con espacios → OK con activo = false")
    void cp152ActivoConEspacios() {
        SistemaExterno s = ProtocoloIntegracion.sistemaDesdeCampos(
                datos(atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1; false ")));

        assertFalse(s.activo());
        assertFalse(dao.buscar(1).orElseThrow().activo());
    }

    @Test
    @DisplayName("CP-CU20-153: alta con tipo «hce» y con tipo «RIS/PACS» → ERROR;CAMPO_NO_VALIDO;tipo")
    void cp153TipoNoValido() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;tipo", atender("CREAR_SISTEMA_EXTERNO;Uno;hce;https://x.example"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;tipo", atender("CREAR_SISTEMA_EXTERNO;Dos;RIS/PACS;https://x.example"));
        assertEquals(3, dao.listar().size());
    }

    @Test
    @DisplayName("CP-CU20-154: id «abc» en modificar, cambiar estado y probar → ERROR;CAMPO_NO_VALIDO;idSistema")
    void cp154IdNoNumerico() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSistema", atender("MODIFICAR_SISTEMA_EXTERNO;abc;Uno;" + SISTEMA_VALIDO));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSistema", atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;abc;true"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSistema", atender("PROBAR_CONEXION_SISTEMA_EXTERNO;abc"));
    }

    @Test
    @DisplayName("CP-CU20-155: id 2147483648 (fuera de int) al cambiar el estado → ERROR;CAMPO_NO_VALIDO;idSistema")
    void cp155IdFueraDeInt() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;idSistema", atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;2147483648;true"));
    }

    @Test
    @DisplayName("CP-CU20-156: probar el id -1 → ERROR;SISTEMA_EXTERNO_NO_ENCONTRADO")
    void cp156IdNegativo() {
        assertEquals("ERROR;SISTEMA_EXTERNO_NO_ENCONTRADO", atender("PROBAR_CONEXION_SISTEMA_EXTERNO;-1"));
    }

    @Test
    @DisplayName("CP-CU20-157: id vacío en modificar, cambiar estado y probar → ERROR;CAMPO_OBLIGATORIO;idSistema")
    void cp157IdVacio() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idSistema", atender("MODIFICAR_SISTEMA_EXTERNO;;Uno;" + SISTEMA_VALIDO));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idSistema", atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;;true"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;idSistema", atender("PROBAR_CONEXION_SISTEMA_EXTERNO;"));
    }

    @Test
    @DisplayName("CP-CU20-158: cambiar el estado con «TRUE» y con «1» → ERROR;CAMPO_NO_VALIDO;activo")
    void cp158ActivoNoValido() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;activo", atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1;TRUE"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;activo", atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1;1"));
        assertTrue(dao.buscar(1).orElseThrow().activo());
    }

    @Test
    @DisplayName("CP-CU20-159: cambiar el estado con activo vacío → ERROR;CAMPO_OBLIGATORIO;activo")
    void cp159ActivoVacio() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;activo", atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1;"));
    }

    @Test
    @DisplayName("CP-CU20-160: número de argumentos incorrecto en las 5 operaciones → ERROR;PETICION_NO_VALIDA")
    void cp160NumeroDeArgumentosIncorrecto() {
        String esperado = "ERROR;PETICION_NO_VALIDA";

        assertEquals(esperado, atender("LISTAR_SISTEMAS_EXTERNOS;sobra"));
        assertEquals(esperado, atender("CREAR_SISTEMA_EXTERNO;Uno;HCE"));
        assertEquals(esperado, atender("MODIFICAR_SISTEMA_EXTERNO;1;Uno;HCE"));
        assertEquals(esperado, atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1"));
        assertEquals(esperado, atender("PROBAR_CONEXION_SISTEMA_EXTERNO"));
    }

    @Test
    @DisplayName("CP-CU20-163: probar un sistema desactivado y luego activado con dirección .invalid → INACTIVO y después OK con FALLIDA, nunca ERROR")
    void cp163UnaPruebaFallidaNoEsUnError() {
        dao.actualizar(1, "Historia clínica", TipoSistemaExterno.HCE, "https://caido.invalid/fhir", false);
        atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1;false");

        assertEquals("ERROR;SISTEMA_EXTERNO_INACTIVO", atender("PROBAR_CONEXION_SISTEMA_EXTERNO;1"));

        atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1;true");
        PruebaConexion p = ProtocoloIntegracion.pruebaDesdeCampos(datos(atender("PROBAR_CONEXION_SISTEMA_EXTERNO;1")));

        assertEquals(EstadoConexion.FALLIDA, p.sistema().estadoConexion());
        assertFalse(p.correcta());
    }

    @Test
    @DisplayName("CP-CU20-164: adaptador sin detalle → OK con el último campo vacío, que se lee como mensaje «»")
    void cp164PruebaSinDetalle() {
        registrar(new RegistroAdaptadores(List.of(new AdaptadorSinDetalle())));

        String linea = atender("PROBAR_CONEXION_SISTEMA_EXTERNO;1");

        assertTrue(linea.startsWith("OK;"), linea);
        assertTrue(linea.endsWith(";"), linea);
        PruebaConexion p = ProtocoloIntegracion.pruebaDesdeCampos(datos(linea));
        assertEquals("", p.mensaje());
        assertTrue(p.correcta());
    }
}
