package es.uclm.esi.iso2.servidor.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Adaptador simulado y registro de adaptadores de CU20 (DEC-155). */
class AdaptadoresTest {

    @Test
    @DisplayName("CP-CU20-41: el simulador responde con el estándar del tipo a cualquier servidor")
    void simuladoResponde() {
        RespuestaAdaptador r = new AdaptadorSimulado(TipoSistemaExterno.RIS_PACS).comprobarConexion("dicom://PACS.example:104");
        assertTrue(r.correcta());
        assertEquals("El sistema RIS/PACS de pacs.example responde con DICOM (sistema simulado).", r.detalle());
    }

    @Test
    @DisplayName("CP-CU20-42: el simulador no responde a los servidores del dominio reservado .invalid (también en mayúsculas)")
    void simuladoNoResponde() {
        RespuestaAdaptador r = new AdaptadorSimulado(TipoSistemaExterno.HCE).comprobarConexion("https://HCE.INVALID/fhir");
        assertFalse(r.correcta());
        assertTrue(r.detalle().contains("no responde"));
        assertTrue(new AdaptadorSimulado(TipoSistemaExterno.HCE).comprobarConexion("https://invalid.example").correcta());
    }

    @Test
    @DisplayName("CP-CU20-43: el registro con simulados tiene un adaptador por tipo; el último registrado gana")
    void registro() {
        RegistroAdaptadores simulados = RegistroAdaptadores.conSimulados();
        for (TipoSistemaExterno t : TipoSistemaExterno.values()) {
            assertEquals(t, simulados.adaptador(t).orElseThrow().tipo());
        }
        AdaptadorSimulado primero = new AdaptadorSimulado(TipoSistemaExterno.HCE);
        AdaptadorSimulado segundo = new AdaptadorSimulado(TipoSistemaExterno.HCE);
        RegistroAdaptadores r = new RegistroAdaptadores(List.of(primero, segundo));
        assertSame(segundo, r.adaptador(TipoSistemaExterno.HCE).orElseThrow());
        assertTrue(r.adaptador(TipoSistemaExterno.ADMISION).isEmpty());
    }
}
