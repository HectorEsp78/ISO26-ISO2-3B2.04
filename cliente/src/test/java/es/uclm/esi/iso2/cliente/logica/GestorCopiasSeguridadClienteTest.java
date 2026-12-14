package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioCopiasSeguridad;
import es.uclm.esi.iso2.cliente.servicio.ServicioCopiasSeguridad;
import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/** Prueba el gestor del cliente de CU24 con un servicio simulado que devuelve o lanza lo que se le pide. */
class GestorCopiasSeguridadClienteTest {

    private static final CopiaSeguridad COPIA = new CopiaSeguridad("copia_radiodiagnostico_20261214_235800.sql",
            LocalDateTime.of(2026, 12, 14, 23, 58, 0), 1_288_490);

    private List<CopiaSeguridad> copias;
    private ExcepcionServicioCopiasSeguridad error;
    private GestorCopiasSeguridadCliente gestor;

    @BeforeEach
    void setUp() {
        copias = List.of();
        error = null;
        gestor = new GestorCopiasSeguridadCliente(new ServicioCopiasSeguridad() {
            @Override
            public List<CopiaSeguridad> copias() {
                if (error != null) {
                    throw error;
                }
                return copias;
            }

            @Override
            public CopiaSeguridad crearCopia() {
                if (error != null) {
                    throw error;
                }
                return COPIA;
            }
        });
    }

    /** Mensaje del resultado de crear una copia cuando el servicio falla con {@code codigo} y {@code motivo}. */
    private String mensajeAlFallar(CodigoError codigo, MotivoFalloCopia motivo) {
        error = new ExcepcionServicioCopiasSeguridad(codigo, motivo, null);
        ResultadoCopiasSeguridad<CopiaSeguridad> resultado = gestor.crearCopia();
        assertFalse(resultado.exito());
        assertFalse(resultado.sinConexion());
        return resultado.mensaje();
    }

    @Test
    @DisplayName("CP-CU24-43: crear correcto → resultado correcto con la copia y «Copia creada: … (1,2 MB)»")
    void crearCorrecto() {
        // Ejecutar
        ResultadoCopiasSeguridad<CopiaSeguridad> resultado = gestor.crearCopia();

        // Comprobar
        assertTrue(resultado.exito());
        assertEquals(COPIA, resultado.valor());
        assertEquals("Copia creada: copia_radiodiagnostico_20261214_235800.sql (1,2 MB)", resultado.mensaje());
    }

    @Test
    @DisplayName("CP-CU24-44: un fallo por cada motivo y COPIA_EN_CURSO → el mensaje de la tabla del diseño")
    void mensajesDeError() {
        // Ejecutar y comprobar
        assertEquals("Ya hay una copia de seguridad en curso. Espere a que termine.",
                mensajeAlFallar(CodigoError.COPIA_EN_CURSO, null));
        assertEquals("No se ha podido crear la copia: la herramienta mysqldump no está disponible en el servidor. "
                + "Revise radiodiagnostico.copias.mysqldump.",
                mensajeAlFallar(CodigoError.COPIA_FALLIDA, MotivoFalloCopia.HERRAMIENTA_NO_DISPONIBLE));
        assertEquals("No se ha podido crear la copia: el servidor no puede escribir en su carpeta de copias.",
                mensajeAlFallar(CodigoError.COPIA_FALLIDA, MotivoFalloCopia.DESTINO_NO_ESCRIBIBLE));
        assertEquals("No se ha podido crear la copia: el volcado de la base de datos ha fallado. "
                + "Consulte el registro del servidor.",
                mensajeAlFallar(CodigoError.COPIA_FALLIDA, MotivoFalloCopia.VOLCADO_FALLIDO));
        assertEquals("No se ha podido crear la copia: el volcado ha superado el tiempo máximo de 10 minutos.",
                mensajeAlFallar(CodigoError.COPIA_FALLIDA, MotivoFalloCopia.TIEMPO_AGOTADO));
        assertEquals("No se ha podido crear la copia.", mensajeAlFallar(CodigoError.COPIA_FALLIDA, null));
    }

    @Test
    @DisplayName("CP-CU24-45: el servicio falla con SIN_CONEXION → resultado sin conexión con su mensaje")
    void sinConexion() {
        // Preparar
        error = new ExcepcionServicioCopiasSeguridad(CodigoError.SIN_CONEXION);

        // Ejecutar
        ResultadoCopiasSeguridad<List<CopiaSeguridad>> lista = gestor.copias();
        ResultadoCopiasSeguridad<CopiaSeguridad> crear = gestor.crearCopia();

        // Comprobar
        assertTrue(lista.sinConexion());
        assertTrue(crear.sinConexion());
        assertFalse(lista.exito());
        assertEquals(MensajesError.mensaje(CodigoError.SIN_CONEXION, null), lista.mensaje());
    }

    @Test
    @DisplayName("CP-CU24-46: lista vacía → correcto con «Todavía no hay copias de seguridad.»; con copias, su recuento")
    void lista() {
        // Ejecutar
        ResultadoCopiasSeguridad<List<CopiaSeguridad>> vacia = gestor.copias();
        copias = List.of(COPIA);
        ResultadoCopiasSeguridad<List<CopiaSeguridad>> una = gestor.copias();
        copias = List.of(COPIA, COPIA);
        ResultadoCopiasSeguridad<List<CopiaSeguridad>> dos = gestor.copias();

        // Comprobar
        assertTrue(vacia.exito());
        assertEquals(List.of(), vacia.valor());
        assertEquals("Todavía no hay copias de seguridad.", vacia.mensaje());
        assertEquals("1 copia de seguridad.", una.mensaje());
        assertEquals("2 copias de seguridad.", dos.mensaje());
    }

    @Test
    @DisplayName("CP-CU24-63: sesión caducada → «Vuelve a iniciar sesión»; otro error del servidor → el mensaje común")
    void otrosErrores() {
        // Ejecutar
        error = new ExcepcionServicioCopiasSeguridad(CodigoError.SESION_NO_VALIDA);
        ResultadoCopiasSeguridad<List<CopiaSeguridad>> sesion = gestor.copias();
        error = new ExcepcionServicioCopiasSeguridad(CodigoError.PETICION_NO_VALIDA);
        ResultadoCopiasSeguridad<List<CopiaSeguridad>> peticion = gestor.copias();

        // Comprobar
        assertFalse(sesion.exito());
        assertEquals("La sesión no es válida o ha terminado. Vuelve a iniciar sesión.", sesion.mensaje());
        assertEquals(MensajesError.mensaje(CodigoError.PETICION_NO_VALIDA, null), peticion.mensaje());
    }
}
