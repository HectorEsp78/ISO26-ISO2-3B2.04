package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.cliente.logica.FormatosConfiguracion;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Pruebas cruzadas de CU17 (DEC-052), casos CP-CU17-76 a CP-CU17-79: la fábrica del servicio de
 * configuración (propiedades del cliente, DEC-059) y los formatos que se muestran en la pantalla.
 */
class FabricaYFormatosConfiguracionPruebasCU17Test {

    private static ServicioConfiguracion crear(Map<String, String> propiedades) {
        return FabricaServicioConfiguracion.crear(propiedades::get);
    }

    @Test
    @DisplayName("CP-CU17-76: modo «memoria» → servicio en memoria con 6 tipos (uno desactivado) y horario de lunes a viernes")
    void cp76ModoMemoria() {
        ServicioConfiguracion servicio = crear(Map.of(FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA));

        assertInstanceOf(ServicioConfiguracionEnMemoria.class, servicio);
        List<TipoPrueba> tipos = servicio.tiposPrueba();
        assertAll(
                () -> assertEquals(6, tipos.size()),
                () -> assertEquals(1, tipos.stream().filter(t -> !t.activo()).count()),
                () -> assertEquals(5, servicio.horario().size()));
    }

    @ParameterizedTest(name = "CP-CU17-77: puerto «{0}» → socket a localhost:{1}")
    @CsvSource({"'', " + Protocolo.PUERTO_POR_DEFECTO, "1, 1", "65535, 65535"})
    @DisplayName("CP-CU17-77: sin modo → socket a localhost con el puerto indicado o el de por defecto")
    void cp77ModoSocket(String puerto, int esperado) {
        ServicioConfiguracion servicio = crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, puerto));

        ServicioConfiguracionSocket socket = assertInstanceOf(ServicioConfiguracionSocket.class, servicio);
        assertEquals("localhost", socket.host());
        assertEquals(esperado, socket.puerto());
    }

    @ParameterizedTest(name = "CP-CU17-78: {0} = «{1}» → IllegalArgumentException")
    @CsvSource({
        FabricaServicio.PROPIEDAD_MODO + ", xyz",
        FabricaServicio.PROPIEDAD_PUERTO + ", abc",
        FabricaServicio.PROPIEDAD_PUERTO + ", 0",
        FabricaServicio.PROPIEDAD_PUERTO + ", 65536"
    })
    @DisplayName("CP-CU17-78: modo desconocido o puerto no válido → IllegalArgumentException")
    void cp78ConfiguracionNoValida(String propiedad, String valor) {
        assertThrows(IllegalArgumentException.class, () -> crear(Map.of(propiedad, valor)));
    }

    @Test
    @DisplayName("CP-CU17-79: nombres de los días, día cerrado y acción del botón de estado")
    void cp79Formatos() {
        List<TramoSemanal> horario = List.of(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(14, 0)),
                new TramoSemanal(1, LocalTime.of(16, 0), LocalTime.of(20, 0)));
        TipoPrueba activo = new TipoPrueba(1, "Rx", 15);
        TipoPrueba inactivo = new TipoPrueba(2, "Gammagrafía", 45, "", false, true, false);

        assertAll(
                () -> assertEquals("Lunes", FormatosConfiguracion.nombreDia(1)),
                () -> assertEquals("Domingo", FormatosConfiguracion.nombreDia(7)),
                () -> assertEquals("", FormatosConfiguracion.nombreDia(0)),
                () -> assertEquals("", FormatosConfiguracion.nombreDia(8)),
                () -> assertEquals("08:00-14:00, 16:00-20:00", FormatosConfiguracion.horarioDelDia(horario, 1)),
                () -> assertEquals("Cerrado", FormatosConfiguracion.horarioDelDia(horario, 6)),
                () -> assertEquals("Desactivar", FormatosConfiguracion.accionEstado(activo)),
                () -> assertEquals("Activar", FormatosConfiguracion.accionEstado(inactivo)),
                () -> assertEquals("Inactivo", FormatosConfiguracion.estado(inactivo)),
                () -> assertFalse(inactivo.activo()));
    }
}
