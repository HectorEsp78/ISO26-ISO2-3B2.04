package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU03 (DEC-052) de la fábrica del servicio. Casos CP-CU03-36, 110 y 111. */
class FabricaServicioHistorialPruebasCU03Test {

    private static UnaryOperator<String> con(String... clavesYValores) {
        Map<String, String> m = new HashMap<>();
        for (int i = 0; i < clavesYValores.length; i += 2) {
            m.put(clavesYValores[i], clavesYValores[i + 1]);
        }
        return m::get;
    }

    private static ServicioHistorialSocket socket(UnaryOperator<String> p) {
        return assertInstanceOf(ServicioHistorialSocket.class, FabricaServicioHistorial.crear(p));
    }

    @Test
    @DisplayName("CP-CU03-36: socket por defecto, memoria, puertos límite 1 y 65535 y DNI del paciente")
    void configuracionValida() {
        ServicioHistorialSocket porDefecto = socket(con());
        assertEquals("localhost", porDefecto.host());

        assertInstanceOf(ServicioHistorialEnMemoria.class,
                FabricaServicioHistorial.crear(con(FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA)));
        assertEquals(1, socket(con(FabricaServicio.PROPIEDAD_PUERTO, "1")).puerto());
        assertEquals(65535, socket(con(FabricaServicio.PROPIEDAD_PUERTO, " 65535 ")).puerto());
        assertEquals("12345678Z",
                FabricaServicioHistorial.dniPaciente(con(FabricaServicioHistorial.PROPIEDAD_PACIENTE, " 12345678Z ")));
        assertEquals("", FabricaServicioHistorial.dniPaciente(con()));
    }

    @Test
    @DisplayName("CP-CU03-110: puerto 0 y puerto 65536 → IllegalArgumentException")
    void puertosFueraDeRango() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(con(FabricaServicio.PROPIEDAD_PUERTO, "0")));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(con(FabricaServicio.PROPIEDAD_PUERTO, "65536")));
    }

    @Test
    @DisplayName("CP-CU03-111: puerto no numérico y modo desconocido → IllegalArgumentException")
    void puertoYModoNoValidos() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(con(FabricaServicio.PROPIEDAD_PUERTO, "abc")));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioHistorial.crear(con(FabricaServicio.PROPIEDAD_MODO, "nube")));
    }
}
