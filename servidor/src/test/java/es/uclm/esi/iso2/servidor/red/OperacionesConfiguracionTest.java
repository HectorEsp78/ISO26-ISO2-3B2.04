package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.servidor.configuracion.ConfiguracionException;
import es.uclm.esi.iso2.servidor.configuracion.IConfiguracionService;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Operaciones del protocolo de CU17, con un servicio simulado que anota lo que recibe. */
class OperacionesConfiguracionTest {

    private static final TipoPrueba TIPO = new TipoPrueba(7, "Eco; doppler", 30, "Ayuno", true, false, true);

    private ManejadorPeticiones manejador;
    private final List<String> llamadas = new ArrayList<>();
    private ConfiguracionException error;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesConfiguracion.registrar(manejador, new IConfiguracionService() {
            @Override
            public List<TipoPrueba> listarTiposPrueba() {
                llamadas.add("listar");
                lanzar();
                return List.of(TIPO, new TipoPrueba(1, "Rx", 15));
            }

            @Override
            public TipoPrueba crearTipoPrueba(String nombre, Integer duracion, String preparacion, boolean contraste,
                    boolean consentimiento) {
                llamadas.add("crear " + nombre + "|" + duracion + "|" + preparacion + "|" + contraste + "|" + consentimiento);
                lanzar();
                return TIPO;
            }

            @Override
            public TipoPrueba modificarTipoPrueba(Integer id, String nombre, Integer duracion, String preparacion,
                    boolean contraste, boolean consentimiento) {
                llamadas.add("modificar " + id + "|" + nombre + "|" + duracion + "|" + preparacion + "|" + contraste
                        + "|" + consentimiento);
                lanzar();
                return TIPO;
            }

            @Override
            public TipoPrueba cambiarEstadoTipoPrueba(Integer id, boolean activo) {
                llamadas.add("estado " + id + "|" + activo);
                lanzar();
                return TIPO;
            }

            @Override
            public List<TramoSemanal> obtenerHorario() {
                llamadas.add("horario");
                lanzar();
                return List.of(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(20, 0)));
            }

            @Override
            public List<TramoSemanal> guardarHorarioDia(Integer dia, List<TramoHorario> tramos) {
                llamadas.add("guardar " + dia + "|" + tramos);
                lanzar();
                return List.of(new TramoSemanal(dia == null ? 0 : dia, LocalTime.of(9, 0), LocalTime.of(10, 0)));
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

    private static String error(CodigoError codigo) {
        return Protocolo.componer("ERROR", codigo.name());
    }

    private static String error(CodigoError codigo, String campo) {
        return Protocolo.componer("ERROR", codigo.name(), campo);
    }

    @Test
    @DisplayName("LISTAR_TODOS_TIPOS_PRUEBA: responde con la lista de tipos")
    void listar() {
        assertEquals("OK;2;7;Eco\\; doppler;30;Ayuno;true;false;true;1;Rx;15;;false;false;true",
                atender("LISTAR_TODOS_TIPOS_PRUEBA"));
        assertEquals(List.of("listar"), llamadas);
    }

    @Test
    @DisplayName("CREAR_TIPO_PRUEBA: pasa los campos al servicio y responde con el tipo creado")
    void crear() {
        assertEquals("OK;7;Eco\\; doppler;30;Ayuno;true;false;true", atender("CREAR_TIPO_PRUEBA;Rx;15;Ayuno;true;false"));
        assertEquals(List.of("crear Rx|15|Ayuno|true|false"), llamadas);
    }

    @Test
    @DisplayName("CREAR_TIPO_PRUEBA: una duración vacía llega como nula y una que no es número es CAMPO_NO_VALIDO")
    void crearDuracion() {
        atender("CREAR_TIPO_PRUEBA;Rx;;;false;false");
        assertEquals(List.of("crear Rx|null||false|false"), llamadas);
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos"), atender("CREAR_TIPO_PRUEBA;Rx;abc;;false;false"));
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos"), atender("CREAR_TIPO_PRUEBA;Rx;1.5;;false;false"));
        assertEquals(1, llamadas.size());
    }

    @Test
    @DisplayName("CREAR_TIPO_PRUEBA: los booleanos tienen que ser true o false")
    void crearBooleanos() {
        assertEquals(error(CodigoError.CAMPO_OBLIGATORIO, "requiereContraste"), atender("CREAR_TIPO_PRUEBA;Rx;15;;;false"));
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "requiereContraste"), atender("CREAR_TIPO_PRUEBA;Rx;15;;si;false"));
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "requiereConsentimiento"), atender("CREAR_TIPO_PRUEBA;Rx;15;;false;TRUE"));
        assertEquals(error(CodigoError.CAMPO_OBLIGATORIO, "requiereConsentimiento"), atender("CREAR_TIPO_PRUEBA;Rx;15;;false;"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("MODIFICAR_TIPO_PRUEBA: pasa el identificador y los campos; el identificador vacío o ilegible se avisa")
    void modificar() {
        assertEquals("OK;7;Eco\\; doppler;30;Ayuno;true;false;true", atender("MODIFICAR_TIPO_PRUEBA;7;Rx;15;;false;true"));
        assertEquals(List.of("modificar 7|Rx|15||false|true"), llamadas);
        atender("MODIFICAR_TIPO_PRUEBA;;Rx;15;;false;true");
        assertEquals("modificar null|Rx|15||false|true", llamadas.get(1));
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "idTipoPrueba"), atender("MODIFICAR_TIPO_PRUEBA;x;Rx;15;;false;true"));
    }

    @Test
    @DisplayName("CAMBIAR_ESTADO_TIPO_PRUEBA: pasa el identificador y el estado")
    void cambiarEstado() {
        assertEquals("OK;7;Eco\\; doppler;30;Ayuno;true;false;true", atender("CAMBIAR_ESTADO_TIPO_PRUEBA;7;false"));
        assertEquals(List.of("estado 7|false"), llamadas);
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "activo"), atender("CAMBIAR_ESTADO_TIPO_PRUEBA;7;no"));
        assertEquals(error(CodigoError.CAMPO_OBLIGATORIO, "activo"), atender("CAMBIAR_ESTADO_TIPO_PRUEBA;7;"));
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "idTipoPrueba"), atender("CAMBIAR_ESTADO_TIPO_PRUEBA;uno;true"));
    }

    @Test
    @DisplayName("OBTENER_HORARIO: responde con los tramos")
    void obtenerHorario() {
        assertEquals("OK;1;1;08:00;20:00", atender("OBTENER_HORARIO"));
        assertEquals(List.of("horario"), llamadas);
    }

    @Test
    @DisplayName("GUARDAR_HORARIO_DIA: lee el día y los n tramos, y responde con el horario guardado")
    void guardarHorarioDia() {
        assertEquals("OK;1;2;09:00;10:00", atender("GUARDAR_HORARIO_DIA;2;2;08:00;14:00;16:00;20:00"));
        assertEquals(1, llamadas.size());
        assertEquals("guardar 2|[TramoHorario[apertura=08:00, cierre=14:00], TramoHorario[apertura=16:00, cierre=20:00]]",
                llamadas.get(0));
        atender("GUARDAR_HORARIO_DIA;3;0");
        assertEquals("guardar 3|[]", llamadas.get(1));
        atender("GUARDAR_HORARIO_DIA;;0");
        assertEquals("guardar null|[]", llamadas.get(2));
    }

    @Test
    @DisplayName("GUARDAR_HORARIO_DIA: una hora vacía llega como nula y una mal escrita es CAMPO_NO_VALIDO en tramos")
    void guardarHorarioDiaHoras() {
        atender("GUARDAR_HORARIO_DIA;1;1;;14:00");
        assertEquals("guardar 1|[TramoHorario[apertura=null, cierre=14:00]]", llamadas.get(0));
        for (String mala : new String[] {"8:00", "25:00", "08:60", "ab"}) {
            assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "tramos"), atender("GUARDAR_HORARIO_DIA;1;1;" + mala + ";14:00"));
        }
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "dia"), atender("GUARDAR_HORARIO_DIA;lunes;0"));
        assertEquals(error(CodigoError.CAMPO_NO_VALIDO, "tramos"), atender("GUARDAR_HORARIO_DIA;1;dos;08:00;14:00"));
        assertEquals(1, llamadas.size());
    }

    @Test
    @DisplayName("Un número de argumentos que no cuadra da PETICION_NO_VALIDA y no llega al servicio")
    void argumentosIncorrectos() {
        String invalida = error(CodigoError.PETICION_NO_VALIDA);
        for (String peticion : new String[] {"LISTAR_TODOS_TIPOS_PRUEBA;x", "OBTENER_HORARIO;1", "CREAR_TIPO_PRUEBA;Rx;15;;false",
                "CREAR_TIPO_PRUEBA;Rx;15;;false;false;true", "MODIFICAR_TIPO_PRUEBA;1;Rx;15;;false", "CAMBIAR_ESTADO_TIPO_PRUEBA;1",
                "GUARDAR_HORARIO_DIA", "GUARDAR_HORARIO_DIA;1", "GUARDAR_HORARIO_DIA;1;1;08:00",
                "GUARDAR_HORARIO_DIA;1;0;08:00;09:00", "GUARDAR_HORARIO_DIA;1;-1"}) {
            assertEquals(invalida, atender(peticion), peticion);
        }
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Los errores del servicio se responden con su código y el campo")
    void erroresDelServicio() {
        error = new ConfiguracionException(CodigoError.TIPO_PRUEBA_DUPLICADO);
        assertEquals("ERROR;TIPO_PRUEBA_DUPLICADO", atender("CREAR_TIPO_PRUEBA;Rx;15;;false;false"));
        error = new ConfiguracionException(CodigoError.CAMPO_NO_VALIDO, "nombre");
        assertEquals("ERROR;CAMPO_NO_VALIDO;nombre", atender("MODIFICAR_TIPO_PRUEBA;1;Rx;15;;false;false"));
        error = new ConfiguracionException(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO);
        assertEquals("ERROR;TIPO_PRUEBA_NO_ENCONTRADO", atender("CAMBIAR_ESTADO_TIPO_PRUEBA;1;true"));
        error = new ConfiguracionException(CodigoError.HORARIO_SOLAPADO, "tramos");
        assertEquals("ERROR;HORARIO_SOLAPADO;tramos", atender("GUARDAR_HORARIO_DIA;1;0"));
        error = new ConfiguracionException(CodigoError.HORARIO_SOLAPADO);
        assertEquals("ERROR;HORARIO_SOLAPADO", atender("LISTAR_TODOS_TIPOS_PRUEBA"));
        assertEquals("ERROR;HORARIO_SOLAPADO", atender("OBTENER_HORARIO"));
    }
}
