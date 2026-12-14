package es.uclm.esi.iso2.servidor.red;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;
import es.uclm.esi.iso2.servidor.configuracion.BaseDatosConfiguracion;
import es.uclm.esi.iso2.servidor.configuracion.ConfiguracionDAO;
import es.uclm.esi.iso2.servidor.configuracion.ConfiguracionService;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas de CU17 (DEC-052), casos CP-CU17-44 a CP-CU17-53: las operaciones del protocolo
 * (DEC-150) con el servicio real y la base de datos H2 de {@link BaseDatosConfiguracion}. Las
 * peticiones se escriben a mano para poder mandar datos mal formados.
 */
class OperacionesConfiguracionPruebasCU17Test {

    private ManejadorPeticiones manejador;

    @BeforeEach
    void preparar() {
        manejador = new ManejadorPeticiones();
        OperacionesConfiguracion.registrar(manejador,
                new ConfiguracionService(new ConfiguracionDAO(BaseDatosConfiguracion.nueva())));
    }

    private String crear(String nombre, String duracion, String preparacion, String contraste, String consentimiento) {
        return manejador.atender(Protocolo.componer(ProtocoloConfiguracion.CREAR_TIPO_PRUEBA, nombre, duracion,
                preparacion, contraste, consentimiento));
    }

    @Test
    @DisplayName("CP-CU17-44: crear un tipo con «;» y «\\» en el nombre → OK y se lee igual al listar")
    void cp44CaracteresDelProtocolo() {
        String nombre = "Eco; doppler\\venoso";

        String respuesta = crear(nombre, "30", "Ayuno; 4 h", "false", "true");

        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0), respuesta);
        TipoPrueba creado = ProtocoloConfiguracion.tipoDesdeCampos(campos.subList(1, campos.size()));
        assertEquals(nombre, creado.nombre());
        assertEquals("Ayuno; 4 h", creado.preparacion());

        List<String> listado = Protocolo.descomponer(manejador.atender(ProtocoloConfiguracion.peticionListarTipos()));
        List<TipoPrueba> tipos = ProtocoloConfiguracion.tiposDesdeCampos(listado.subList(1, listado.size()));
        assertTrue(tipos.contains(creado));
    }

    @Test
    @DisplayName("CP-CU17-45: duración «abc» → ERROR;CAMPO_NO_VALIDO;duracionMinutos")
    void cp45DuracionNoNumerica() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;duracionMinutos", crear("Densitometría", "abc", "", "false", "false"));
    }

    @Test
    @DisplayName("CP-CU17-46: duración vacía → ERROR;CAMPO_OBLIGATORIO;duracionMinutos")
    void cp46DuracionVacia() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;duracionMinutos", crear("Densitometría", "", "", "false", "false"));
    }

    @Test
    @DisplayName("CP-CU17-47: contraste «si» → ERROR;CAMPO_NO_VALIDO;requiereContraste")
    void cp47BooleanoNoValido() {
        assertEquals("ERROR;CAMPO_NO_VALIDO;requiereContraste", crear("Densitometría", "20", "", "si", "false"));
    }

    @Test
    @DisplayName("CP-CU17-48: consentimiento vacío → ERROR;CAMPO_OBLIGATORIO;requiereConsentimiento")
    void cp48BooleanoVacio() {
        assertEquals("ERROR;CAMPO_OBLIGATORIO;requiereConsentimiento", crear("Densitometría", "20", "", "false", ""));
    }

    @Test
    @DisplayName("CP-CU17-49: CREAR_TIPO_PRUEBA con 4 argumentos → ERROR;PETICION_NO_VALIDA")
    void cp49NumeroDeArgumentos() {
        String respuesta = manejador.atender(Protocolo.componer(ProtocoloConfiguracion.CREAR_TIPO_PRUEBA,
                "Densitometría", "20", "", "false"));

        assertEquals("ERROR;PETICION_NO_VALIDA", respuesta);
    }

    @Test
    @DisplayName("CP-CU17-50: CAMBIAR_ESTADO_TIPO_PRUEBA con id «x» → ERROR;CAMPO_NO_VALIDO;idTipoPrueba")
    void cp50IdNoNumerico() {
        String respuesta = manejador.atender(Protocolo.componer(ProtocoloConfiguracion.CAMBIAR_ESTADO_TIPO_PRUEBA,
                "x", "false"));

        assertEquals("ERROR;CAMPO_NO_VALIDO;idTipoPrueba", respuesta);
    }

    @Test
    @DisplayName("CP-CU17-51: GUARDAR_HORARIO_DIA con el día «lunes» → ERROR;CAMPO_NO_VALIDO;dia")
    void cp51DiaNoNumerico() {
        String respuesta = manejador.atender(Protocolo.componer(ProtocoloConfiguracion.GUARDAR_HORARIO_DIA,
                "lunes", "1", "08:00", "14:00"));

        assertEquals("ERROR;CAMPO_NO_VALIDO;dia", respuesta);
    }

    @ParameterizedTest(name = "CP-CU17-52: número de tramos {0} con un solo par → ERROR;PETICION_NO_VALIDA")
    @ValueSource(strings = {"2", "-1"})
    @DisplayName("CP-CU17-52: el número de tramos no cuadra con las horas enviadas → ERROR;PETICION_NO_VALIDA")
    void cp52NumeroDeTramosNoCuadra(String n) {
        String respuesta = manejador.atender(Protocolo.componer(ProtocoloConfiguracion.GUARDAR_HORARIO_DIA,
                "1", n, "08:00", "14:00"));

        assertEquals("ERROR;PETICION_NO_VALIDA", respuesta);
    }

    @ParameterizedTest(name = "CP-CU17-53: hora «{0}» → ERROR;CAMPO_NO_VALIDO;tramos")
    @ValueSource(strings = {"8:00", "24:00"})
    @DisplayName("CP-CU17-53: hora mal escrita → ERROR;CAMPO_NO_VALIDO;tramos")
    void cp53HoraMalEscrita(String hora) {
        String respuesta = manejador.atender(Protocolo.componer(ProtocoloConfiguracion.GUARDAR_HORARIO_DIA,
                "1", "1", hora, "14:00"));

        assertEquals("ERROR;CAMPO_NO_VALIDO;tramos", respuesta);
    }
}
