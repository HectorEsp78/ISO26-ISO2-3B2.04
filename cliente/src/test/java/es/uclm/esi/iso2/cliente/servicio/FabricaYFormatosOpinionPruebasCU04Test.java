package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.cliente.logica.FormatosOpinion;
import es.uclm.esi.iso2.cliente.logica.MensajesOpinion;
import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas de CU04 (DEC-052), casos CP-CU04-57 a CP-CU04-59: configuración del cliente y
 * textos que ve el paciente.
 */
class FabricaYFormatosOpinionPruebasCU04Test {

    private static ServicioOpinion crear(Map<String, String> propiedades) {
        return FabricaServicioOpinion.crear(propiedades::get);
    }

    @Test
    @DisplayName("CP-CU04-57: modo memoria, socket con host y puerto, y socket por defecto")
    void cp57ConfiguracionValida() {
        assertInstanceOf(ServicioOpinionEnMemoria.class, crear(Map.of(FabricaServicio.PROPIEDAD_MODO, "memoria")));

        ServicioOpinionSocket conDatos = assertInstanceOf(ServicioOpinionSocket.class, crear(Map.of(
                FabricaServicio.PROPIEDAD_MODO, "socket", FabricaServicio.PROPIEDAD_HOST, "srv",
                FabricaServicio.PROPIEDAD_PUERTO, "6000")));
        assertEquals("srv", conDatos.host());
        assertEquals(6000, conDatos.puerto());

        ServicioOpinionSocket porDefecto = assertInstanceOf(ServicioOpinionSocket.class, crear(Map.of()));
        assertEquals("localhost", porDefecto.host());
        assertEquals(Protocolo.PUERTO_POR_DEFECTO, porDefecto.puerto());
    }

    @Test
    @DisplayName("CP-CU04-58a: modo desconocido → IllegalArgumentException")
    void cp58ModoDesconocido() {
        assertThrows(IllegalArgumentException.class, () -> crear(Map.of(FabricaServicio.PROPIEDAD_MODO, "otro")));
    }

    @ParameterizedTest(name = "CP-CU04-58b: puerto «{0}» → IllegalArgumentException")
    @ValueSource(strings = {"abc", "0", "65536"})
    void cp58PuertoNoValido(String puerto) {
        assertThrows(IllegalArgumentException.class,
                () -> crear(Map.of(FabricaServicio.PROPIEDAD_PUERTO, puerto)));
    }

    @Test
    @DisplayName("CP-CU04-59: fecha nula, estado de la encuesta, nombres de categoría y campo desconocido")
    void cp59FormatosYMensajes() {
        assertEquals("—", FormatosOpinion.aPantalla(null));
        LocalDateTime fecha = LocalDateTime.of(2026, 11, 15, 10, 30);
        assertEquals("Enviada", FormatosOpinion.estadoEncuesta(new PruebaValorable(1, "Rx", fecha, true)));
        assertEquals("Pendiente", FormatosOpinion.estadoEncuesta(new PruebaValorable(2, "Eco", fecha, false)));
        assertEquals("#2 · Eco · 15/11/2026 10:30", FormatosOpinion.prueba(new PruebaValorable(2, "Eco", fecha, false)));
        assertEquals("Atención recibida", FormatosOpinion.categoria(CategoriaIncidencia.ATENCION));
        assertEquals("Tiempo de espera", FormatosOpinion.categoria(CategoriaIncidencia.ESPERA));
        assertEquals("Instalaciones", FormatosOpinion.categoria(CategoriaIncidencia.INSTALACIONES));
        assertEquals("Gestiones administrativas", FormatosOpinion.categoria(CategoriaIncidencia.ADMINISTRATIVA));
        assertEquals("Otra", FormatosOpinion.categoria(CategoriaIncidencia.OTRA));
        assertEquals("", FormatosOpinion.categoria(null));
        assertEquals("", MensajesOpinion.etiqueta("desconocido"));
        assertEquals("Falta un campo obligatorio.", MensajesOpinion.mensaje(CodigoError.CAMPO_OBLIGATORIO, null));
        assertEquals("Hay un campo con un formato no válido.", MensajesOpinion.mensaje(CodigoError.CAMPO_NO_VALIDO, "x"));
    }
}
