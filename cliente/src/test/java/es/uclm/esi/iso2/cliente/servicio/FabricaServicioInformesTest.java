package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;
import java.util.function.UnaryOperator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class FabricaServicioInformesTest {

    private static UnaryOperator<String> config(Map<String, String> valores) {
        return valores::get;
    }

    @Test
    void porDefectoUsaSockets() {
        ServicioInformesSocket s = assertInstanceOf(ServicioInformesSocket.class,
                FabricaServicioInformes.crear(config(Map.of())));
        assertEquals("localhost", s.host());
        assertEquals(5050, s.puerto());
    }

    @Test
    void socketConHostPuertoYMedico() {
        ServicioInformesSocket s = assertInstanceOf(ServicioInformesSocket.class, FabricaServicioInformes.crear(
                config(Map.of("radiodiagnostico.host", " servidor ", "radiodiagnostico.puerto", "6000",
                        "radiodiagnostico.modo", "socket", "radiodiagnostico.medico", "MED7"))));
        assertEquals("servidor", s.host());
        assertEquals(6000, s.puerto());
    }

    @Test
    void modoMemoria() {
        assertInstanceOf(ServicioInformesEnMemoria.class,
                FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "memoria"))));
    }

    @Test
    void configuracionNoValida() {
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "nube"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "abc"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "0"))));
        assertThrows(IllegalArgumentException.class,
                () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "70000"))));
    }

    @Nested
    @DisplayName("CU09 — Casos de prueba Each Use y Valores Límite (FabricaServicioInformes)")
    class CasosEachUseCu09 {

        @Test
        @DisplayName("CP-CU09-19: Modo socket en límite inferior puerto=1 (CEV-29, AVL-V15)")
        void cpCu0919ModoSocketPuertoMinimo() {
            ServicioInformesSocket s = assertInstanceOf(ServicioInformesSocket.class,
                    FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "socket",
                            "radiodiagnostico.puerto", "1"))));
            assertEquals(1, s.puerto());
        }

        @Test
        @DisplayName("CP-CU09-20: Modo memoria y modo socket en límite superior puerto=65535 (CEV-30, AVL-V16)")
        void cpCu0920ModoMemoriaYPuertoMaximo() {
            assertInstanceOf(ServicioInformesEnMemoria.class,
                    FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "memoria"))));
            ServicioInformesSocket s = assertInstanceOf(ServicioInformesSocket.class,
                    FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "socket",
                            "radiodiagnostico.puerto", "65535"))));
            assertEquals(65535, s.puerto());
        }

        @Test
        @DisplayName("CP-CU09-61: Modo desconocido o puerto no numérico lanza IllegalArgumentException (CEI-27)")
        void cpCu0961ModoOPuertoNoNumerico() {
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.modo", "nube"))));
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "abc"))));
        }

        @Test
        @DisplayName("CP-CU09-62: Puertos fuera de rango 0 y 65536 lanzan IllegalArgumentException (AVL-I10, AVL-I11)")
        void cpCu0962PuertosLimiteInvalidos() {
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "0"))));
            assertThrows(IllegalArgumentException.class,
                    () -> FabricaServicioInformes.crear(config(Map.of("radiodiagnostico.puerto", "65536"))));
        }
    }
}
