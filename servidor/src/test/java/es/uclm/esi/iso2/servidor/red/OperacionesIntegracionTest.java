package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.servidor.integracion.IIntegracionService;
import es.uclm.esi.iso2.servidor.integracion.IntegracionException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Operaciones del protocolo de CU20, con un servicio simulado que anota lo que recibe. */
class OperacionesIntegracionTest {

    private static final SistemaExterno SISTEMA = new SistemaExterno(7, "PACS; norte", TipoSistemaExterno.RIS_PACS,
            "dicom://pacs.example:104", true, EstadoConexion.CORRECTA, LocalDateTime.of(2026, 12, 14, 22, 15));
    private static final String SISTEMA_TEXTO = "7;PACS\\; norte;RIS_PACS;dicom://pacs.example:104;true;CORRECTA;2026-12-14T22:15";

    private ManejadorPeticiones manejador;
    private final List<String> llamadas = new ArrayList<>();
    private IntegracionException error;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesIntegracion.registrar(manejador, new IIntegracionService() {
            @Override
            public List<SistemaExterno> listarSistemas() {
                llamadas.add("listar");
                lanzar();
                return List.of(SISTEMA);
            }

            @Override
            public SistemaExterno crearSistema(String nombre, TipoSistemaExterno tipo, String direccion) {
                llamadas.add("crear " + nombre + "|" + tipo + "|" + direccion);
                lanzar();
                return SISTEMA;
            }

            @Override
            public SistemaExterno modificarSistema(Integer id, String nombre, TipoSistemaExterno tipo, String direccion) {
                llamadas.add("modificar " + id + "|" + nombre + "|" + tipo + "|" + direccion);
                lanzar();
                return SISTEMA;
            }

            @Override
            public SistemaExterno cambiarEstado(Integer id, boolean activo) {
                llamadas.add("estado " + id + "|" + activo);
                lanzar();
                return SISTEMA;
            }

            @Override
            public PruebaConexion probarConexion(Integer id) {
                llamadas.add("probar " + id);
                lanzar();
                return new PruebaConexion(SISTEMA, "Responde con DICOM");
            }

            private void lanzar() {
                if (error != null) {
                    throw error;
                }
            }
        });
    }

    private String atender(String linea) {
        return manejador.atender(linea);
    }

    private static String error(CodigoError codigo, String campo) {
        return campo == null ? Protocolo.componer("ERROR", codigo.name()) : Protocolo.componer("ERROR", codigo.name(), campo);
    }

    @Test
    @DisplayName("CP-CU20-44: LISTAR_SISTEMAS_EXTERNOS responde con la lista")
    void listar() {
        assertEquals("OK;1;" + SISTEMA_TEXTO, atender("LISTAR_SISTEMAS_EXTERNOS"));
        assertEquals(List.of("listar"), llamadas);
    }

    @Test
    @DisplayName("CP-CU20-45: CREAR_SISTEMA_EXTERNO pasa los campos; el tipo vacío llega nulo y uno desconocido es CAMPO_NO_VALIDO")
    void crear() {
        assertEquals("OK;" + SISTEMA_TEXTO, atender("CREAR_SISTEMA_EXTERNO;PACS;RIS_PACS;dicom://p.example"));
        atender("CREAR_SISTEMA_EXTERNO;PACS; ;dicom://p.example");
        assertEquals(List.of("crear PACS|RIS_PACS|dicom://p.example", "crear PACS|null|dicom://p.example"), llamadas);
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "tipo"), atender("CREAR_SISTEMA_EXTERNO;PACS;pacs;dicom://p.example"));
        assertEquals(2, llamadas.size());
    }

    @Test
    @DisplayName("CP-CU20-46: MODIFICAR_SISTEMA_EXTERNO pasa el id; vacío llega nulo y no numérico es CAMPO_NO_VALIDO")
    void modificar() {
        assertEquals("OK;" + SISTEMA_TEXTO, atender("MODIFICAR_SISTEMA_EXTERNO;7;HCE;HCE;https://h.example"));
        atender("MODIFICAR_SISTEMA_EXTERNO;;HCE;HCE;https://h.example");
        assertEquals(List.of("modificar 7|HCE|HCE|https://h.example", "modificar null|HCE|HCE|https://h.example"), llamadas);
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "idSistema"), atender("MODIFICAR_SISTEMA_EXTERNO;siete;HCE;HCE;https://h.example"));
    }

    @Test
    @DisplayName("CP-CU20-47: CAMBIAR_ESTADO_SISTEMA_EXTERNO: el booleano tiene que ser true o false")
    void cambiarEstado() {
        assertEquals("OK;" + SISTEMA_TEXTO, atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;7;false"));
        atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;7;true");
        assertEquals(List.of("estado 7|false", "estado 7|true"), llamadas);
        assertEquals(error(CodigoError.CAMPO_OBLIGATORIO, "activo"), atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;7;"));
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "activo"), atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;7;si"));
        assertEquals(2, llamadas.size());
    }

    @Test
    @DisplayName("CP-CU20-48: PROBAR_CONEXION_SISTEMA_EXTERNO responde con el sistema y el mensaje del adaptador")
    void probar() {
        assertEquals("OK;" + SISTEMA_TEXTO + ";Responde con DICOM", atender("PROBAR_CONEXION_SISTEMA_EXTERNO;7"));
        assertEquals(List.of("probar 7"), llamadas);
    }

    @Test
    @DisplayName("CP-CU20-49: los errores del servicio se responden con su código y su campo")
    void erroresDelServicio() {
        error = new IntegracionException(CodigoError.SISTEMA_EXTERNO_INACTIVO);
        assertEquals("ERROR;SISTEMA_EXTERNO_INACTIVO", atender("PROBAR_CONEXION_SISTEMA_EXTERNO;3"));
        error = new IntegracionException(CodigoError.CAMPO_NO_VALIDO, "direccion");
        assertEquals("ERROR;CAMPO_NO_VALIDO;direccion", atender("CREAR_SISTEMA_EXTERNO;X;HCE;ftp://x"));
    }

    @Test
    @DisplayName("CP-CU20-50: un número de argumentos incorrecto → PETICION_NO_VALIDA")
    void argumentos() {
        String noValida = Protocolo.componer("ERROR", CodigoError.PETICION_NO_VALIDA.name());
        assertEquals(noValida, atender("LISTAR_SISTEMAS_EXTERNOS;de más"));
        assertEquals(noValida, atender("CREAR_SISTEMA_EXTERNO;X;HCE"));
        assertEquals(noValida, atender("MODIFICAR_SISTEMA_EXTERNO;1;X;HCE"));
        assertEquals(noValida, atender("CAMBIAR_ESTADO_SISTEMA_EXTERNO;1"));
        assertEquals(noValida, atender("PROBAR_CONEXION_SISTEMA_EXTERNO"));
        assertEquals(List.of(), llamadas);
    }
}
