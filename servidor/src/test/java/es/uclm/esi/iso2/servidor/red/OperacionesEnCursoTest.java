package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloOperaciones;
import es.uclm.esi.iso2.servidor.operaciones.IOperacionEnCursoService;
import es.uclm.esi.iso2.servidor.operaciones.OperacionEnCursoException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de las operaciones de CU22 a nivel de protocolo, con un servicio simulado que guarda lo
 * que recibe. Las reglas se prueban en {@code OperacionEnCursoServiceTest}.
 */
class OperacionesEnCursoTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0);
    private static final Map<String, String> DATOS = new LinkedHashMap<>(
            Map.of("citas", "15,2,2026-12-10T09:30,20\n16,,,30"));
    private static final OperacionEnCurso OPERACION = new OperacionEnCurso(4, "recepcion1",
            TipoOperacion.REPROGRAMAR_CITAS, DATOS, EstadoOperacion.EN_CURSO, "", T, T, T.plusHours(24));

    private ManejadorPeticiones manejador;
    private final StringBuilder llamadas = new StringBuilder();
    private OperacionEnCursoException error;
    private Map<String, String> datosRecibidos;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesEnCurso.registrar(manejador, new IOperacionEnCursoService() {
            @Override
            public OperacionEnCurso guardar(String u, Long id, String tipo, Map<String, String> datos) {
                llamadas.append("guardar ").append(u).append(' ').append(id).append(' ').append(tipo);
                datosRecibidos = datos;
                return lanzarOSalir(OPERACION);
            }

            @Override
            public OperacionEnCurso recuperar(String u, long id) {
                llamadas.append("recuperar ").append(u).append(' ').append(id);
                return lanzarOSalir(OPERACION);
            }

            @Override
            public List<ResumenOperacion> listar(String u, String tipo) {
                llamadas.append("listar ").append(u).append(" [").append(tipo).append(']');
                return lanzarOSalir(List.of(OPERACION.resumen()));
            }

            @Override
            public OperacionEnCurso confirmar(String u, long id) {
                llamadas.append("confirmar ").append(u).append(' ').append(id);
                return lanzarOSalir(OPERACION.conEstado(EstadoOperacion.CONFIRMADA, "2 citas reprogramadas", T));
            }

            @Override
            public OperacionEnCurso descartar(String u, long id) {
                llamadas.append("descartar ").append(u).append(' ').append(id);
                return lanzarOSalir(OPERACION.conEstado(EstadoOperacion.DESCARTADA, "", T));
            }
        });
    }

    private <R> R lanzarOSalir(R valor) {
        if (error != null) {
            throw error;
        }
        return valor;
    }

    private static List<String> campos(String respuesta) {
        return Protocolo.descomponer(respuesta);
    }

    @Test
    @DisplayName("CP-CU22-34 GUARDAR_OPERACION sin id crea y responde con la operación, con los saltos de línea intactos")
    void guardarNueva() {
        String respuesta = manejador.atender(ProtocoloOperaciones.peticionGuardar("recepcion1", null,
                TipoOperacion.REPROGRAMAR_CITAS, DATOS));

        assertEquals("guardar recepcion1 null REPROGRAMAR_CITAS", llamadas.toString());
        assertEquals(DATOS, datosRecibidos);
        List<String> c = campos(respuesta);
        assertEquals("OK", c.get(0));
        assertEquals(OPERACION, ProtocoloOperaciones.operacionDesdeCampos(c.subList(1, c.size())));
    }

    @Test
    @DisplayName("CP-CU22-35 GUARDAR_OPERACION con id actualiza esa operación")
    void guardarExistente() {
        manejador.atender(ProtocoloOperaciones.peticionGuardar("recepcion1", 4L, TipoOperacion.REPROGRAMAR_CITAS, DATOS));

        assertEquals("guardar recepcion1 4 REPROGRAMAR_CITAS", llamadas.toString());
    }

    @Test
    @DisplayName("CP-CU22-36 RECUPERAR, CONFIRMAR y DESCARTAR llaman al servicio con el usuario y el id")
    void recuperarConfirmarDescartar() {
        assertTrue(manejador.atender(ProtocoloOperaciones.peticionRecuperar("recepcion1", 4)).startsWith("OK;"));
        String confirmada = manejador.atender(ProtocoloOperaciones.peticionConfirmar("recepcion1", 4));
        String descartada = manejador.atender(ProtocoloOperaciones.peticionDescartar("recepcion1", 4));

        assertEquals("recuperar recepcion1 4confirmar recepcion1 4descartar recepcion1 4", llamadas.toString());
        List<String> c = campos(confirmada);
        assertEquals(EstadoOperacion.CONFIRMADA,
                ProtocoloOperaciones.operacionDesdeCampos(c.subList(1, c.size())).estado());
        List<String> d = campos(descartada);
        assertEquals(EstadoOperacion.DESCARTADA,
                ProtocoloOperaciones.operacionDesdeCampos(d.subList(1, d.size())).estado());
    }

    @Test
    @DisplayName("CP-CU22-37 LISTAR_OPERACIONES responde con n y los resúmenes; tipo vacío es todos")
    void listar() {
        String respuesta = manejador.atender(ProtocoloOperaciones.peticionListar("recepcion1", null));

        assertEquals("listar recepcion1 []", llamadas.toString());
        List<String> c = campos(respuesta);
        assertEquals("OK", c.get(0));
        assertEquals(List.of(OPERACION.resumen()), ProtocoloOperaciones.listaDesdeCampos(c.subList(1, c.size())));
    }

    @Test
    @DisplayName("CP-CU22-38 Un error del servicio se responde como ERROR;código;detalle")
    void errorDelServicio() {
        error = new OperacionEnCursoException(CodigoError.SOLAPE_RECURSO, "citas:2");

        assertEquals("ERROR;SOLAPE_RECURSO;citas:2",
                manejador.atender(ProtocoloOperaciones.peticionConfirmar("recepcion1", 4)));

        error = new OperacionEnCursoException(CodigoError.OPERACION_CADUCADA);
        assertEquals("ERROR;OPERACION_CADUCADA", manejador.atender(ProtocoloOperaciones.peticionRecuperar("recepcion1", 4)));
    }

    @Test
    @DisplayName("CP-CU22-39 Un id que no es número es CAMPO_NO_VALIDO y uno vacío CAMPO_OBLIGATORIO, sin llamar al servicio")
    void idIncorrecto() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("RECUPERAR_OPERACION;recepcion1;abc"));
        assertEquals("ERROR;CAMPO_OBLIGATORIO;id", manejador.atender("CONFIRMAR_OPERACION;recepcion1;"));
        assertEquals("ERROR;CAMPO_NO_VALIDO;id", manejador.atender("GUARDAR_OPERACION;recepcion1;x;ALTA_PACIENTE;0"));
        assertEquals("", llamadas.toString());
    }

    @Test
    @DisplayName("CP-CU22-40 Número de argumentos o de datos que no cuadra es PETICION_NO_VALIDA")
    void peticionMalFormada() {
        String[] malas = {
            "RECUPERAR_OPERACION;recepcion1",
            "LISTAR_OPERACIONES",
            "DESCARTAR_OPERACION;a;1;2",
            "GUARDAR_OPERACION;recepcion1;;ALTA_PACIENTE",
            "GUARDAR_OPERACION;recepcion1;;ALTA_PACIENTE;2;dni;1",
            "GUARDAR_OPERACION;recepcion1;;ALTA_PACIENTE;x",
            "GUARDAR_OPERACION;recepcion1;;ALTA_PACIENTE;2;dni;1;dni;2",
        };
        for (String mala : malas) {
            assertEquals("ERROR;PETICION_NO_VALIDA", manejador.atender(mala), mala);
        }
        assertEquals("", llamadas.toString());
    }
}
