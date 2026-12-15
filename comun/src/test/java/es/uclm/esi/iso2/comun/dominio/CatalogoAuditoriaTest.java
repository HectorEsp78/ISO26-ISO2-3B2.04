package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CatalogoAuditoriaTest {

    private static DescriptorAuditoria descriptor(String operacion) {
        return CatalogoAuditoria.descriptor(operacion).orElseThrow();
    }

    @Test
    void lasOperacionesClinicasYAdministrativasTienenDescriptor() {
        assertEquals(new DescriptorAuditoria("ALTA_PACIENTE", "Alta de paciente", "CU12", "PACIENTE",
                false, -2, 0), descriptor("ALTA_PACIENTE"));
        assertEquals("CU03", descriptor("CONSULTAR_HISTORIAL").modulo());
        assertEquals("HISTORIAL", descriptor("CONSULTAR_HISTORIAL").entidad());
        assertTrue(descriptor("CONSULTAR_HISTORIAL").accesoClinico());
        assertFalse(descriptor("CREAR_COPIA_SEGURIDAD").accesoClinico());
    }

    @Test
    void losIndicesCorregidosSeMantienen() {
        assertEquals(1, descriptor("CONFIRMAR_CITA").indicePaciente());
        assertEquals(1, descriptor("SOLICITAR_CAMBIO_CITA").indicePaciente());
        assertEquals(1, descriptor("CANCELAR_CITA_PACIENTE").indicePaciente());
        assertEquals(-1, descriptor("ABRIR_NOTIFICACION").indicePaciente());
        assertEquals(1, descriptor("OBTENER_SOLICITUD").indiceIdEntidad());
        assertEquals(-2, descriptor("ANADIR_FRANJA").indiceIdEntidad());
    }

    @Test
    void lasOperacionesExcluidasNoSeAuditan() {
        assertFalse(CatalogoAuditoria.esAuditada("PING"));
        assertFalse(CatalogoAuditoria.esAuditada("BUSCAR_PACIENTE"));
        assertFalse(CatalogoAuditoria.esAuditada("LISTAR_MIS_CITAS"));
        assertFalse(CatalogoAuditoria.esAuditada("CONSULTAR_HUECOS_ESPERA"));
        assertFalse(CatalogoAuditoria.esAuditada("ESTADISTICAS_CITAS"));
        assertFalse(CatalogoAuditoria.esAuditada("CONSULTAR_ACTIVIDADES"));
        assertTrue(CatalogoAuditoria.descriptor("NO_EXISTE").isEmpty());
    }

    @Test
    void elCatalogoNoSePuedeModificar() {
        var todos = CatalogoAuditoria.todos();
        assertThrows(UnsupportedOperationException.class,
                () -> todos.put("PING", descriptor("ALTA_PACIENTE")));
    }
}
