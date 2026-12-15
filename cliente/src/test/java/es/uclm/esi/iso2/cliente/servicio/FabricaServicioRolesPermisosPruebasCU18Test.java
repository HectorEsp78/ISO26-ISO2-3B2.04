package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas cruzadas de CU18 (DEC-052 y DEC-096) de la fábrica de servicios de roles y permisos. */
class FabricaServicioRolesPermisosPruebasCU18Test {

    private static UnaryOperator<String> props(Map<String, String> valores) {
        return valores::get;
    }

    @Test
    @DisplayName("CP-CU18-31: sin propiedades → sockets en localhost; modo memoria → en memoria; host y puerto configurables")
    void modos() {
        ServicioRolesPermisosSocket porDefecto = assertInstanceOf(ServicioRolesPermisosSocket.class,
                FabricaServicioRolesPermisos.crear(props(Map.of())));
        assertEquals("localhost", porDefecto.host());

        assertInstanceOf(ServicioRolesPermisosEnMemoria.class, FabricaServicioRolesPermisos
                .crear(props(Map.of(FabricaServicio.PROPIEDAD_MODO, "memoria"))));

        ServicioRolesPermisosSocket remoto = assertInstanceOf(ServicioRolesPermisosSocket.class,
                FabricaServicioRolesPermisos.crear(props(Map.of(FabricaServicio.PROPIEDAD_MODO, "socket",
                        FabricaServicio.PROPIEDAD_HOST, " srv ", FabricaServicio.PROPIEDAD_PUERTO, "6000"))));
        assertEquals("srv", remoto.host());
        assertEquals(6000, remoto.puerto());
    }

    @Test
    @DisplayName("CP-CU18-97: modo desconocido o puerto no válido → IllegalArgumentException")
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioRolesPermisos
                .crear(props(Map.of(FabricaServicio.PROPIEDAD_MODO, "nube"))));
        for (String puerto : new String[] {"abc", "0", "65536"}) {
            assertThrows(IllegalArgumentException.class, () -> FabricaServicioRolesPermisos
                    .crear(props(Map.of(FabricaServicio.PROPIEDAD_PUERTO, puerto))), puerto);
        }
    }
}
