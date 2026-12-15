package es.uclm.esi.iso2.comun.dominio;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;

/** Pruebas cruzadas de CU19 (DEC-052 y DEC-096): qué operaciones se auditan (RN-05, CA-01). */
class CatalogoAuditoriaPruebasCU19Test {

    private static String modulo(String operacion) {
        return CatalogoAuditoria.descriptor(operacion).orElseThrow().modulo();
    }

    @Test
    @DisplayName("CP-CU19-69: las escrituras de CU12 y CU13 se auditan con su módulo")
    void escriturasDePacientesYCitas() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertEquals("CU12", modulo("ALTA_PACIENTE")),
                () -> assertEquals("CU12", modulo("MODIFICAR_PACIENTE")),
                () -> assertEquals("CU12", modulo("BAJA_PACIENTE")),
                () -> assertEquals("CU13", modulo("ASIGNAR_CITA")),
                () -> assertEquals("CU13", modulo("REPROGRAMAR_CITA")),
                () -> assertEquals("CU13", modulo("CANCELAR_CITA")));
    }

    @Test
    @Disabled("DEF-CU19-01: las escrituras de CU18 no están en el catálogo de auditoría")
    @DisplayName("CP-CU19-70: las escrituras de CU18 se auditan (CA-01)")
    void escriturasDeUsuariosYPermisos() {
        // Ejecutar y comprobar
        assertAll(
                () -> assertTrue(CatalogoAuditoria.esAuditada("REGISTRAR_USUARIO")),
                () -> assertTrue(CatalogoAuditoria.esAuditada("MODIFICAR_USUARIO")),
                () -> assertTrue(CatalogoAuditoria.esAuditada("CAMBIAR_ESTADO_USUARIO")),
                () -> assertTrue(CatalogoAuditoria.esAuditada("ACTUALIZAR_PERMISOS_ROL")));
    }
}
