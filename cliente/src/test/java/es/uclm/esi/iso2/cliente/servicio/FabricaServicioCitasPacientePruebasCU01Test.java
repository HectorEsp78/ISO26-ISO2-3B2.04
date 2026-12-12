package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.Properties;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU01 sobre la selección de servicio por configuración. Casos CP-CU01-31 y 98. */
class FabricaServicioCitasPacientePruebasCU01Test {

    private static UnaryOperator<String> config(Map<String, String> valores) {
        return valores::get;
    }

    @Test
    @DisplayName("CP-CU01-31: modo memoria crea el servicio en memoria y modo socket (o sin modo) el de sockets con host y puerto")
    void seleccionaElServicio() {
        assertInstanceOf(ServicioCitasPacienteEnMemoria.class,
                FabricaServicioCitasPaciente.crear(config(Map.of("radiodiagnostico.modo", "memoria"))));
        ServicioCitasPacienteSocket socket = assertInstanceOf(ServicioCitasPacienteSocket.class,
                FabricaServicioCitasPaciente.crear(config(Map.of("radiodiagnostico.modo", "socket",
                        "radiodiagnostico.host", "servidor.local", "radiodiagnostico.puerto", "5555"))));
        assertEquals("servidor.local", socket.host());
        assertEquals(5555, socket.puerto());
        assertInstanceOf(ServicioCitasPacienteSocket.class, FabricaServicioCitasPaciente.crear(config(Map.of())));
        Properties propiedades = new Properties();
        propiedades.setProperty("radiodiagnostico.modo", "memoria");
        assertInstanceOf(ServicioCitasPacienteEnMemoria.class, FabricaServicioCitasPaciente.crear(propiedades));
        assertInstanceOf(ServicioCitasPacienteSocket.class, FabricaServicioCitasPaciente.crear((Properties) null));
    }

    @Test
    @DisplayName("CP-CU01-98: un modo desconocido o un puerto no válido lanzan IllegalArgumentException")
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioCitasPaciente.crear(config(Map.of("radiodiagnostico.modo", "otro"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioCitasPaciente.crear(config(Map.of("radiodiagnostico.puerto", "abc"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioCitasPaciente.crear(config(Map.of("radiodiagnostico.puerto", "70000"))));
    }

    @Test
    @DisplayName("CP-CU01-31: el DNI del paciente se lee de radiodiagnostico.paciente y por defecto está vacío (DEC-099)")
    void dniDelPaciente() {
        assertEquals("", FabricaServicioCitasPaciente.dniPaciente(config(Map.of())));
        assertEquals("", FabricaServicioCitasPaciente.dniPaciente(config(Map.of("radiodiagnostico.paciente", "  "))));
        assertEquals("12345678Z",
                FabricaServicioCitasPaciente.dniPaciente(config(Map.of("radiodiagnostico.paciente", " 12345678Z "))));
    }
}
