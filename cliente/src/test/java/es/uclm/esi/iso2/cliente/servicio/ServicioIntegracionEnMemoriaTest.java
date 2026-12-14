package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** El servicio en memoria aplica las mismas reglas que el servidor (CU20). */
class ServicioIntegracionEnMemoriaTest {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-14T21:15:42Z"), ZoneOffset.UTC);

    private ServicioIntegracionEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = new ServicioIntegracionEnMemoria(List.of(
                new SistemaExterno(1, "Historia clínica", TipoSistemaExterno.HCE, "https://hce.example", true,
                        EstadoConexion.CORRECTA, LocalDateTime.of(2026, 12, 1, 10, 0)),
                new SistemaExterno(2, "PACS antiguo", TipoSistemaExterno.RIS_PACS, "dicom://pacs.invalid", false,
                        EstadoConexion.SIN_PROBAR, null)), RELOJ);
    }

    private static CodigoError codigo(Runnable r) {
        return assertThrows(ExcepcionServicioIntegracion.class, r::run).codigo();
    }

    @Test
    @DisplayName("CP-CU20-64: los datos de ejemplo son los de 02_datos.sql, ordenados por nombre")
    void ejemplo() {
        List<SistemaExterno> s = ServicioIntegracionEnMemoria.conDatosDeEjemplo().sistemas();
        assertEquals(List.of("Admisión del hospital", "Historia clínica del hospital", "PACS antiguo", "PACS de radiología"),
                s.stream().map(SistemaExterno::nombre).toList());
    }

    @Test
    @DisplayName("CP-CU20-65: crear valida, rechaza nombres repetidos y deja el sistema activo y sin probar")
    void crear() {
        SistemaExterno nuevo = servicio.crear(" Admisión ", TipoSistemaExterno.ADMISION, " mllp://adm.example:2575 ");
        assertEquals(3, nuevo.id());
        assertEquals("Admisión", nuevo.nombre());
        assertEquals("mllp://adm.example:2575", nuevo.direccion());
        assertTrue(nuevo.activo());
        assertEquals(CodigoError.SISTEMA_EXTERNO_DUPLICADO,
                codigo(() -> servicio.crear("ADMISIÓN", TipoSistemaExterno.HCE, "https://x.example")));
        assertEquals(CodigoError.CAMPO_NO_VALIDO,
                codigo(() -> servicio.crear("Otro", TipoSistemaExterno.HCE, "mllp://x.example")));
    }

    @Test
    @DisplayName("CP-CU20-66: modificar conserva la prueba si no cambian tipo ni dirección y la reinicia si cambian")
    void modificar() {
        SistemaExterno igual = servicio.modificar(1, "HCE", TipoSistemaExterno.HCE, "https://hce.example");
        assertEquals(EstadoConexion.CORRECTA, igual.estadoConexion());
        SistemaExterno otra = servicio.modificar(1, "HCE", TipoSistemaExterno.HCE, "https://hce2.example");
        assertEquals(EstadoConexion.SIN_PROBAR, otra.estadoConexion());
        assertNull(otra.ultimaPrueba());
        servicio.probarConexion(1);
        assertEquals(EstadoConexion.SIN_PROBAR,
                servicio.modificar(1, "HCE", TipoSistemaExterno.ADMISION, "https://hce2.example").estadoConexion());
        assertEquals(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO,
                codigo(() -> servicio.modificar(9, "X", TipoSistemaExterno.HCE, "https://x.example")));
        assertEquals(CodigoError.SISTEMA_EXTERNO_DUPLICADO,
                codigo(() -> servicio.modificar(1, "pacs antiguo", TipoSistemaExterno.HCE, "https://x.example")));
    }

    @Test
    @DisplayName("CP-CU20-67: probar: responde, no responde (.invalid), inactivo o inexistente")
    void probar() {
        PruebaConexion ok = servicio.probarConexion(1);
        assertTrue(ok.correcta());
        assertEquals(LocalDateTime.of(2026, 12, 14, 21, 15), ok.sistema().ultimaPrueba());
        assertTrue(ok.mensaje().contains("HL7 FHIR"));
        assertEquals(CodigoError.SISTEMA_EXTERNO_INACTIVO, codigo(() -> servicio.probarConexion(2)));
        servicio.cambiarEstado(2, true);
        PruebaConexion mal = servicio.probarConexion(2);
        assertFalse(mal.correcta());
        assertTrue(mal.mensaje().contains("no responde"));
        assertEquals(EstadoConexion.FALLIDA, servicio.sistemas().get(1).estadoConexion());
        assertEquals(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, codigo(() -> servicio.probarConexion(9)));
        assertEquals(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, codigo(() -> servicio.cambiarEstado(9, true)));
    }

    @Test
    @DisplayName("CP-CU20-68: con la lista vacía el primer id es 1")
    void vacio() {
        ServicioIntegracionEnMemoria vacio = new ServicioIntegracionEnMemoria(List.of(), RELOJ);
        assertTrue(vacio.sistemas().isEmpty());
        assertEquals(1, vacio.crear("HCE", TipoSistemaExterno.HCE, "https://hce.example").id());
    }
}
