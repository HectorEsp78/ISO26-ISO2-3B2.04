package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoOperacion;
import es.uclm.esi.iso2.comun.dominio.OperacionEnCurso;
import es.uclm.esi.iso2.comun.dominio.ResumenOperacion;
import es.uclm.esi.iso2.comun.dominio.TipoOperacion;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas del protocolo de CU22 (DEC-114): peticiones, respuestas, escape y detalle de lote. */
class ProtocoloOperacionesTest {

    private static final LocalDateTime T = LocalDateTime.of(2026, 12, 10, 10, 0, 5);

    private static Map<String, String> datosRaros() {
        Map<String, String> datos = new LinkedHashMap<>();
        datos.put("direccion", "C/ Mayor; 3\\2\r\nPiso B");
        datos.put("nombre", "Ana");
        return datos;
    }

    private static OperacionEnCurso operacion() {
        return new OperacionEnCurso(8, "recepcion1", TipoOperacion.ALTA_PACIENTE, datosRaros(),
                EstadoOperacion.CONFIRMADA, "Paciente 1 dado de alta; ok", T, T.plusMinutes(5), T.plusHours(24));
    }

    @Test
    @DisplayName("CP-CU22-59 Las peticiones tienen el formato definido")
    void peticiones() {
        assertEquals("GUARDAR_OPERACION;recepcion1;;PROGRAMAR_CITA;2;dni;1;inicio;2026-12-10T09:30",
                ProtocoloOperaciones.peticionGuardar("recepcion1", null, TipoOperacion.PROGRAMAR_CITA,
                        new LinkedHashMap<>(Map.of("dni", "1")) {{ put("inicio", "2026-12-10T09:30"); }}));
        assertEquals("GUARDAR_OPERACION;u;5;ALTA_PACIENTE;0",
                ProtocoloOperaciones.peticionGuardar("u", 5L, TipoOperacion.ALTA_PACIENTE, Map.of()));
        assertEquals("RECUPERAR_OPERACION;u;5", ProtocoloOperaciones.peticionRecuperar("u", 5));
        assertEquals("LISTAR_OPERACIONES;u;", ProtocoloOperaciones.peticionListar("u", null));
        assertEquals("LISTAR_OPERACIONES;u;ALTA_PACIENTE",
                ProtocoloOperaciones.peticionListar("u", TipoOperacion.ALTA_PACIENTE));
        assertEquals("CONFIRMAR_OPERACION;u;5", ProtocoloOperaciones.peticionConfirmar("u", 5));
        assertEquals("DESCARTAR_OPERACION;u;5", ProtocoloOperaciones.peticionDescartar("u", 5));
    }

    @Test
    @DisplayName("CP-CU22-60 Los datos con ; \\ y saltos de línea viajan y vuelven iguales")
    void datosConCaracteresEspeciales() {
        String peticion = ProtocoloOperaciones.peticionGuardar("u", null, TipoOperacion.ALTA_PACIENTE, datosRaros());
        List<String> campos = Protocolo.descomponer(peticion);

        assertEquals(datosRaros(), ProtocoloOperaciones.datosDesdeCampos(campos, 4));
    }

    @Test
    @DisplayName("CP-CU22-61 Una operación sobrevive a la respuesta OK y a su lectura")
    void respuestaOperacion() {
        String respuesta = ProtocoloOperaciones.respuestaOk(operacion());
        List<String> campos = Protocolo.descomponer(respuesta);

        assertEquals("OK", campos.get(0));
        assertEquals(operacion(), ProtocoloOperaciones.operacionDesdeCampos(campos.subList(1, campos.size())));
    }

    @Test
    @DisplayName("CP-CU22-62 Una operación sin datos también viaja")
    void operacionSinDatos() {
        OperacionEnCurso vacia = new OperacionEnCurso(1, "u", TipoOperacion.PROGRAMAR_CITA, Map.of(), null, null, T, T,
                T.plusHours(24));
        List<String> campos = Protocolo.descomponer(ProtocoloOperaciones.respuestaOk(vacia));

        assertEquals(vacia, ProtocoloOperaciones.operacionDesdeCampos(campos.subList(1, campos.size())));
    }

    @Test
    @DisplayName("CP-CU22-63 La lista de resúmenes sobrevive a la respuesta y puede estar vacía")
    void respuestaLista() {
        ResumenOperacion r1 = new ResumenOperacion(1, TipoOperacion.ALTA_PACIENTE, EstadoOperacion.EN_CURSO,
                "12345678Z Ana; López", T, T.plusHours(24));
        ResumenOperacion r2 = new ResumenOperacion(2, TipoOperacion.REPROGRAMAR_CITAS, EstadoOperacion.EN_CURSO, "",
                T, T.plusHours(24));

        List<String> campos = Protocolo.descomponer(ProtocoloOperaciones.respuestaLista(List.of(r1, r2)));
        assertEquals(List.of(r1, r2), ProtocoloOperaciones.listaDesdeCampos(campos.subList(1, campos.size())));

        List<String> vacia = Protocolo.descomponer(ProtocoloOperaciones.respuestaLista(List.of()));
        assertEquals("OK;0", String.join(";", vacia));
        assertEquals(List.of(), ProtocoloOperaciones.listaDesdeCampos(vacia.subList(1, vacia.size())));
    }

    @Test
    @DisplayName("CP-CU22-64 Los datos mal formados se rechazan con IllegalArgumentException")
    void datosMalFormados() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.datosDesdeCampos(List.of("a"), 1));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.datosDesdeCampos(List.of("x"), 0));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.datosDesdeCampos(List.of("-1"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloOperaciones.datosDesdeCampos(List.of("2", "a", "1"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloOperaciones.datosDesdeCampos(List.of("1", "a", "1", "b"), 0));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloOperaciones.datosDesdeCampos(List.of("2", "a", "1", "a", "2"), 0));
    }

    @Test
    @DisplayName("CP-CU22-65 Una operación o una lista mal formadas se rechazan con IllegalArgumentException")
    void respuestasMalFormadas() {
        List<String> buena = new ArrayList<>(Protocolo.descomponer(ProtocoloOperaciones.respuestaOk(operacion())));
        buena.remove(0);

        assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.operacionDesdeCampos(List.of("1")));
        for (int posicion : new int[] {0, 2, 3, 5}) {
            List<String> mala = new ArrayList<>(buena);
            mala.set(posicion, "zzz");
            assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.operacionDesdeCampos(mala));
        }
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.listaDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.listaDesdeCampos(List.of("x")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloOperaciones.listaDesdeCampos(List.of("1", "1")));
        assertThrows(IllegalArgumentException.class,
                () -> ProtocoloOperaciones.listaDesdeCampos(List.of("1", "1", "ALTA_PACIENTE", "NO", "d", "x", "y")));
    }

    @Test
    @DisplayName("CP-CU22-66 El detalle de un lote lleva el campo y la línea")
    void detalleConLinea() {
        assertEquals("citas:2", ProtocoloOperaciones.detalleConLinea("citas", 2));
        assertEquals("citas", ProtocoloOperaciones.campoDelDetalle("citas:2"));
        assertEquals("dni", ProtocoloOperaciones.campoDelDetalle("dni"));
        assertNull(ProtocoloOperaciones.campoDelDetalle(null));
        assertEquals(2, ProtocoloOperaciones.lineaDelDetalle("citas:2"));
        assertEquals(0, ProtocoloOperaciones.lineaDelDetalle("dni"));
        assertEquals(0, ProtocoloOperaciones.lineaDelDetalle("citas:x"));
        assertEquals(0, ProtocoloOperaciones.lineaDelDetalle(null));
    }
}
