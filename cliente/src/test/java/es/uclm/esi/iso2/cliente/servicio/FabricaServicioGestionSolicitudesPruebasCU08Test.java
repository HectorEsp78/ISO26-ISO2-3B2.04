package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU08 (DEC-052 y DEC-059) sobre la fábrica del servicio del cliente. */
class FabricaServicioGestionSolicitudesPruebasCU08Test {

    private static UnaryOperator<String> propiedades(String... pares) {
        Map<String, String> mapa = new HashMap<>();
        for (int i = 0; i < pares.length; i += 2) {
            mapa.put(pares[i], pares[i + 1]);
        }
        return mapa::get;
    }

    private static ServicioGestionSolicitudesSocket socket(String... pares) {
        return assertInstanceOf(ServicioGestionSolicitudesSocket.class,
                FabricaServicioGestionSolicitudes.crear(propiedades(pares)));
    }

    @Test
    @DisplayName("CP-CU08-66: El modo memoria crea el servicio con los datos del médico (CEV-31)")
    void cp66ModoMemoria() {
        ServicioGestionSolicitudes servicio = FabricaServicioGestionSolicitudes.crear(propiedades(
                FabricaServicio.PROPIEDAD_MODO, FabricaServicio.MODO_MEMORIA,
                FabricaServicioSolicitudes.PROPIEDAD_MEDICO, " medico2 "));

        ServicioGestionSolicitudesEnMemoria memoria = assertInstanceOf(ServicioGestionSolicitudesEnMemoria.class,
                servicio);
        assertEquals(3, memoria.buscar("medico2", null).size());
    }

    @Test
    @DisplayName("CP-CU08-67: Por defecto se crea un servicio socket en localhost:5050 (CEV-32)")
    void cp67SocketPorDefecto() {
        ServicioGestionSolicitudesSocket servicio = socket();

        assertEquals("localhost", servicio.host());
        assertEquals(Protocolo.PUERTO_POR_DEFECTO, servicio.puerto());
    }

    @Test
    @DisplayName("CP-CU08-68: Los puertos 1 y 65535 son válidos y el host se recorta (CEV-33, AVL-V1)")
    void cp68PuertosLimite() {
        ServicioGestionSolicitudesSocket uno = socket(FabricaServicio.PROPIEDAD_MODO, "socket",
                FabricaServicio.PROPIEDAD_HOST, " servidor ", FabricaServicio.PROPIEDAD_PUERTO, "1");
        ServicioGestionSolicitudesSocket maximo = socket(FabricaServicio.PROPIEDAD_MODO, "socket",
                FabricaServicio.PROPIEDAD_PUERTO, " 65535 ");

        assertEquals("servidor", uno.host());
        assertEquals(1, uno.puerto());
        assertEquals(65535, maximo.puerto());
    }

    @Test
    @DisplayName("CP-CU08-69: El médico por defecto es medico1 y se puede cambiar (CEV-34)")
    void cp69Medico() {
        assertEquals(FabricaServicioSolicitudes.MEDICO_POR_DEFECTO,
                FabricaServicioGestionSolicitudes.idMedico(propiedades()));
        assertEquals("medico3", FabricaServicioGestionSolicitudes.idMedico(
                propiedades(FabricaServicioSolicitudes.PROPIEDAD_MEDICO, " medico3 ")));
    }

    @Test
    @DisplayName("CP-CU08-70: Un modo desconocido no es válido (CEI-35)")
    void cp70ModoNoValido() {
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioGestionSolicitudes.crear(
                propiedades(FabricaServicio.PROPIEDAD_MODO, "nube")));
    }

    @Test
    @DisplayName("CP-CU08-71: Un puerto no numérico, 0 o 65536 no es válido (CEI-36, AVL-I6)")
    void cp71PuertoNoValido() {
        for (String puerto : new String[] {"abc", "0", "65536", "-1"}) {
            assertThrows(IllegalArgumentException.class, () -> socket(FabricaServicio.PROPIEDAD_MODO, "socket",
                    FabricaServicio.PROPIEDAD_PUERTO, puerto), puerto);
        }
    }
}
