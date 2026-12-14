package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FabricaServicioInformesOperativosPruebasCU16Test {

    @Test
    @DisplayName("CP-CU16-131: modo «MEMORIA» en mayúsculas -> IllegalArgumentException")
    void modoEnMayusculas() {
        assertThrows(IllegalArgumentException.class, () -> FabricaServicioInformesOperativos.crear(
                Map.of(FabricaServicio.PROPIEDAD_MODO, "MEMORIA")::get));
    }
}
