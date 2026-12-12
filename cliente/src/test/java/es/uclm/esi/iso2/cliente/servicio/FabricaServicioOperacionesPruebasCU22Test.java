package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU22 (DEC-052) sobre {@link FabricaServicioOperaciones}. */
class FabricaServicioOperacionesPruebasCU22Test {

    private static UnaryOperator<String> propiedades(String... pares) {
        Map<String, String> m = new java.util.HashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            m.put(pares[i], pares[i + 1]);
        }
        return m::get;
    }

    private static ServicioOperacionesSocket socket(String puerto) {
        return assertInstanceOf(ServicioOperacionesSocket.class, FabricaServicioOperaciones.crear(propiedades(
                FabricaServicio.PROPIEDAD_MODO, "socket", FabricaServicio.PROPIEDAD_HOST, "servidor",
                FabricaServicio.PROPIEDAD_PUERTO, puerto)));
    }

    @Test
    @DisplayName("CP-CU22-165: modo memoria, modo socket con puerto 1 y 65535, y usuario por defecto (CEV-32..34, AVL-V8)")
    void configuracionValida() {
        assertInstanceOf(ServicioOperacionesEnMemoria.class,
                FabricaServicioOperaciones.crear(propiedades(FabricaServicio.PROPIEDAD_MODO, "memoria")));
        ServicioOperacionesSocket uno = socket("1");
        assertEquals("servidor", uno.host());
        assertEquals(1, uno.puerto());
        assertEquals(65535, socket("65535").puerto());
        assertEquals("recepcion1", FabricaServicioOperaciones.usuario(propiedades()));
        assertEquals("recepcion2", FabricaServicioOperaciones.usuario(
                propiedades(FabricaServicioOperaciones.PROPIEDAD_USUARIO, " recepcion2 ")));
    }

    @Test
    @DisplayName("CP-CU22-179: modo desconocido, puerto no numérico, 0 o 65536 → IllegalArgumentException (CEI-35, CEI-36, AVL-I8)")
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioOperaciones.crear(propiedades(FabricaServicio.PROPIEDAD_MODO, "nube")));
        for (String puerto : new String[] {"abc", "0", "65536"}) {
            assertThrows(IllegalArgumentException.class, () -> socket(puerto), puerto);
        }
    }
}
