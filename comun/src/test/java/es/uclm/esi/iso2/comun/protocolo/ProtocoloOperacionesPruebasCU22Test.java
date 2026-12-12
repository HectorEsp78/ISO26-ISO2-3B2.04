package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU22 (DEC-052) sobre {@link ProtocoloOperaciones} y
 * {@link TipoOperacion#resumir}: lo que se envía se lee igual al otro lado.
 */
class ProtocoloOperacionesPruebasCU22Test {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0);

    private static OperacionEnCurso operacion(long id, TipoOperacion tipo, Map<String, String> datos) {
        return new OperacionEnCurso(id, "recepcion1", tipo, datos, EstadoOperacion.EN_CURSO, "", T, T,
                T.plusHours(24));
    }

    @Test
    @DisplayName("CP-CU22-120: datos con «;», «\\» y saltos de línea se envían en una línea y se leen igual (CEV-23)")
    void caracteresEspeciales() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("dni", "12345678Z");
        datos.put("direccion", "C/ Mayor; 3 \\ bajo");
        Map<String, String> lote = Map.of("citas", "15,2,2026-12-10T09:30,20\n16,,2026-12-10T10:00,\r\n17,4,,");

        String peticion = ProtocoloOperaciones.peticionGuardar("recepcion1", 4L, TipoOperacion.ALTA_PACIENTE, datos);
        assertFalse(peticion.contains("\n"));
        List<String> campos = Protocolo.descomponer(peticion);
        assertEquals(List.of(ProtocoloOperaciones.GUARDAR_OPERACION, "recepcion1", "4", "ALTA_PACIENTE"),
                campos.subList(0, 4));
        assertEquals(datos, ProtocoloOperaciones.datosDesdeCampos(campos.subList(1, campos.size()), 3));

        for (OperacionEnCurso o : List.of(operacion(4, TipoOperacion.ALTA_PACIENTE, datos),
                operacion(5, TipoOperacion.REPROGRAMAR_CITAS, lote))) {
            String respuesta = ProtocoloOperaciones.respuestaOk(o);
            assertFalse(respuesta.contains("\n"));
            Respuesta leida = Respuesta.leer(respuesta);
            assertTrue(leida.correcta());
            assertEquals(o, ProtocoloOperaciones.operacionDesdeCampos(leida.datos()));
        }
    }

    @Test
    @DisplayName("CP-CU22-121: resúmenes de cada tipo y lista con y sin operaciones (CEV-24, CEV-25)")
    void listaYResumenes() {
        OperacionEnCurso alta = operacion(1, TipoOperacion.ALTA_PACIENTE,
                Map.of("dni", "12345678Z", "nombre", "Ana", "apellidos", "López"));
        Map<String, String> datosCita = new LinkedHashMap<>();
        datosCita.put("dni", "12345678Z");
        datosCita.put("inicio", "2026-12-10T09:30");
        OperacionEnCurso cita = operacion(2, TipoOperacion.PROGRAMAR_CITA, datosCita);
        OperacionEnCurso lote = operacion(3, TipoOperacion.REPROGRAMAR_CITAS,
                Map.of("citas", "15,2,,\n16,,,30\n17,3,,"));

        assertEquals("12345678Z Ana López", alta.resumen().descripcion());
        assertEquals("12345678Z 2026-12-10T09:30", cita.resumen().descripcion());
        assertEquals("3 citas", lote.resumen().descripcion());

        List<ResumenOperacion> lista = List.of(alta.resumen(), cita.resumen(), lote.resumen());
        Respuesta leida = Respuesta.leer(ProtocoloOperaciones.respuestaLista(lista));
        assertEquals(lista, ProtocoloOperaciones.listaDesdeCampos(leida.datos()));

        assertEquals("OK;0", ProtocoloOperaciones.respuestaLista(List.of()));
        assertEquals(List.of(), ProtocoloOperaciones.listaDesdeCampos(Respuesta.leer("OK;0").datos()));
    }
}
