package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Formato de los mensajes de CU20 (DEC-156). */
class ProtocoloIntegracionTest {

    private static final SistemaExterno PROBADO = new SistemaExterno(3, "PACS; planta 2", TipoSistemaExterno.RIS_PACS,
            "dicom://pacs.example:104", true, EstadoConexion.CORRECTA, LocalDateTime.of(2026, 12, 14, 9, 5));
    private static final SistemaExterno NUEVO = new SistemaExterno(1, "HCE", TipoSistemaExterno.HCE,
            "https://hce.example/fhir", false, EstadoConexion.SIN_PROBAR, null);

    private static List<String> datos(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    @Test
    @DisplayName("CP-CU20-13: las peticiones llevan la operación y los campos, con «;» escapado y vacíos para nulos")
    void peticiones() {
        assertEquals("LISTAR_SISTEMAS_EXTERNOS", ProtocoloIntegracion.peticionListar());
        assertEquals("CREAR_SISTEMA_EXTERNO;HCE\\; norte;HCE;https://hce.example",
                ProtocoloIntegracion.peticionCrear("HCE; norte", TipoSistemaExterno.HCE, "https://hce.example"));
        assertEquals("CREAR_SISTEMA_EXTERNO;;;", ProtocoloIntegracion.peticionCrear(null, null, null));
        assertEquals("MODIFICAR_SISTEMA_EXTERNO;2;Adm;ADMISION;mllp://a.example",
                ProtocoloIntegracion.peticionModificar(2, "Adm", TipoSistemaExterno.ADMISION, "mllp://a.example"));
        assertEquals("CAMBIAR_ESTADO_SISTEMA_EXTERNO;2;false", ProtocoloIntegracion.peticionCambiarEstado(2, false));
        assertEquals("PROBAR_CONEXION_SISTEMA_EXTERNO;7", ProtocoloIntegracion.peticionProbarConexion(7));
    }

    @Test
    @DisplayName("CP-CU20-14: un sistema va y vuelve igual, con y sin fecha de la última prueba")
    void idaYVuelta() {
        assertEquals(PROBADO, ProtocoloIntegracion.sistemaDesdeCampos(datos(ProtocoloIntegracion.respuestaSistema(PROBADO))));
        assertEquals(NUEVO, ProtocoloIntegracion.sistemaDesdeCampos(datos(ProtocoloIntegracion.respuestaSistema(NUEVO))));
        assertEquals(List.of(PROBADO, NUEVO), ProtocoloIntegracion.sistemasDesdeCampos(
                datos(ProtocoloIntegracion.respuestaSistemas(List.of(PROBADO, NUEVO)))));
        assertEquals(List.of(), ProtocoloIntegracion.sistemasDesdeCampos(
                datos(ProtocoloIntegracion.respuestaSistemas(List.of()))));
        assertEquals("2026-12-14T09:05", ProtocoloIntegracion.camposSistema(PROBADO).get(6));
    }

    @Test
    @DisplayName("CP-CU20-15: la respuesta de la prueba de conexión lleva el sistema y el mensaje")
    void prueba() {
        PruebaConexion p = new PruebaConexion(PROBADO, "Responde; con DICOM");
        assertEquals(p, ProtocoloIntegracion.pruebaDesdeCampos(datos(ProtocoloIntegracion.respuestaPrueba(p))));
        assertEquals("", ProtocoloIntegracion.pruebaDesdeCampos(
                datos(ProtocoloIntegracion.respuestaPrueba(new PruebaConexion(NUEVO, null)))).mensaje());
    }

    @Test
    @DisplayName("CP-CU20-16: respuestas mal formadas se rechazan con IllegalArgumentException")
    void malFormadas() {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(List.of()));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(List.of("x")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(List.of("-1")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(List.of("1", "a")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemaDesdeCampos(List.of("1")));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.pruebaDesdeCampos(List.of("1")));
        List<String> buenos = ProtocoloIntegracion.camposSistema(PROBADO);
        for (int i : new int[] {0, 2, 4, 5, 6}) {
            List<String> malos = new java.util.ArrayList<>(buenos);
            malos.set(i, "MAL");
            assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemaDesdeCampos(malos),
                    "campo " + i);
        }
    }

    @Test
    @DisplayName("CP-CU20-17: el tipo se lee con su nombre del protocolo y la fecha nula se escribe vacía")
    void tipoYFecha() {
        assertEquals(TipoSistemaExterno.ADMISION, ProtocoloIntegracion.tipoDesdeTexto("ADMISION"));
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.tipoDesdeTexto("PACS"));
        assertEquals("", ProtocoloIntegracion.fechaHora(null));
    }
}
