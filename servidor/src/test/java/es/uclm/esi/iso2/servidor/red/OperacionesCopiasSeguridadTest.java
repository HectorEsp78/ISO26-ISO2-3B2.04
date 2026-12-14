package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.CopiaSeguridad;
import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;
import es.uclm.esi.iso2.servidor.copiasseguridad.CopiaSeguridadException;
import es.uclm.esi.iso2.servidor.copiasseguridad.ICopiaSeguridadService;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.*;

/** Operaciones del protocolo de CU24, con un servicio simulado que devuelve o lanza lo que se le pide. */
class OperacionesCopiasSeguridadTest {

    private static final CopiaSeguridad COPIA = new CopiaSeguridad("copia_radiodiagnostico_20261214_235800.sql",
            LocalDateTime.of(2026, 12, 14, 23, 58, 0), 1024);
    private static final CopiaSeguridad ANTERIOR = new CopiaSeguridad("copia_radiodiagnostico_20261210_093015.sql",
            LocalDateTime.of(2026, 12, 10, 9, 30, 15), 980);

    private ManejadorPeticiones manejador;
    private List<CopiaSeguridad> copias;
    private CopiaSeguridadException error;

    @BeforeEach
    void setUp() {
        copias = List.of();
        error = null;
        manejador = new ManejadorPeticiones();
        OperacionesCopiasSeguridad.registrar(manejador, new ICopiaSeguridadService() {
            @Override
            public List<CopiaSeguridad> listarCopias() {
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

    @Test
    @DisplayName("CP-CU24-32: CREAR_COPIA_SEGURIDAD correcta → OK;nombre;fechaHora;tamaño")
    void crearCorrecta() {
        // Ejecutar y comprobar
        assertEquals("OK;copia_radiodiagnostico_20261214_235800.sql;2026-12-14T23:58:00;1024",
                manejador.atender("CREAR_COPIA_SEGURIDAD"));
    }

    @Test
    @DisplayName("CP-CU24-33: COPIA_EN_CURSO sin detalle y COPIA_FALLIDA con el motivo")
    void crearConError() {
        // Ejecutar
        error = CopiaSeguridadException.enCurso();
        String enCurso = manejador.atender("CREAR_COPIA_SEGURIDAD");
        error = CopiaSeguridadException.fallo(MotivoFalloCopia.TIEMPO_AGOTADO, "10 minutos");
        String agotado = manejador.atender("CREAR_COPIA_SEGURIDAD");

        // Comprobar
        assertEquals("ERROR;COPIA_EN_CURSO", enCurso);
        assertEquals("ERROR;COPIA_FALLIDA;TIEMPO_AGOTADO", agotado);
    }

    @Test
    @DisplayName("CP-CU24-34: LISTAR_COPIAS_SEGURIDAD con 0 y 2 copias; cualquiera de las dos con un argumento → PETICION_NO_VALIDA")
    void listarYArgumentos() {
        // Ejecutar
        String ninguna = manejador.atender("LISTAR_COPIAS_SEGURIDAD");
        copias = List.of(COPIA, ANTERIOR);
        String dos = manejador.atender("LISTAR_COPIAS_SEGURIDAD");

        // Comprobar
        assertEquals("OK;0", ninguna);
        assertEquals("OK;2;copia_radiodiagnostico_20261214_235800.sql;2026-12-14T23:58:00;1024;"
                + "copia_radiodiagnostico_20261210_093015.sql;2026-12-10T09:30:15;980", dos);
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("LISTAR_COPIAS_SEGURIDAD;x"));
        assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender("CREAR_COPIA_SEGURIDAD;x"));
    }

    @Test
    @DisplayName("CP-CU24-35: ninguna respuesta lleva una ruta de la carpeta del servidor, solo nombres de fichero")
    void sinRutas() {
        // Preparar
        copias = List.of(COPIA, ANTERIOR);

        // Ejecutar
        String lista = manejador.atender("LISTAR_COPIAS_SEGURIDAD");
        String creada = manejador.atender("CREAR_COPIA_SEGURIDAD");

        // Comprobar
        assertFalse(lista.contains("/") || lista.contains("\\"), lista);
        assertFalse(creada.contains("/") || creada.contains("\\"), creada);
    }
}
