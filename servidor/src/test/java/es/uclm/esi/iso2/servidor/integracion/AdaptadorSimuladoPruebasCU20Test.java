package es.uclm.esi.iso2.servidor.integracion;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link AdaptadorSimulado}: cuándo el sistema simulado
 * responde y cuándo no (RN-06 y RN-07), mirando solo el servidor de la dirección. Complementan a
 * {@code AdaptadoresTest} (CP-CU20-41 a 43), que no se modifica.
 */
class AdaptadorSimuladoPruebasCU20Test {

    private static RespuestaAdaptador comprobar(TipoSistemaExterno tipo, String direccion) {
        return new AdaptadorSimulado(tipo).comprobarConexion(direccion);
    }

    @Test
    @DisplayName("CP-CU20-115: IPv4, IPv6 y localhost → correcta, y el mensaje cita el estándar y el servidor")
    void cp115ServidoresQueResponden() {
        RespuestaAdaptador ipv4 = comprobar(TipoSistemaExterno.HCE, "https://10.0.0.5/x");
        RespuestaAdaptador ipv6 = comprobar(TipoSistemaExterno.HCE, "https://[::1]:8443/x");
        RespuestaAdaptador local = comprobar(TipoSistemaExterno.HCE, "http://localhost");

        assertTrue(ipv4.correcta());
        assertTrue(ipv4.detalle().contains("HL7 FHIR") && ipv4.detalle().contains("10.0.0.5"), ipv4.detalle());
        assertTrue(ipv6.correcta());
        assertTrue(ipv6.detalle().contains("HL7 FHIR") && ipv6.detalle().contains("[::1]"), ipv6.detalle());
        assertTrue(local.correcta());
        assertTrue(local.detalle().contains("HL7 FHIR") && local.detalle().contains("localhost"), local.detalle());
    }

    @Test
    @DisplayName("CP-CU20-116: «invalid» dentro del nombre y no como final (3 direcciones) → correcta")
    void cp116InvalidDentroDelNombre() {
        for (String direccion : new String[] {"https://x-invalid.example", "https://invalid.example",
            "https://a.invalid.example"}) {
            assertTrue(comprobar(TipoSistemaExterno.RIS_PACS, direccion).correcta(), direccion);
        }
    }

    @Test
    @DisplayName("CP-CU20-117: «.invalid» solo en la ruta → correcta")
    void cp117InvalidSoloEnLaRuta() {
        assertTrue(comprobar(TipoSistemaExterno.HCE, "https://ok.example/pacs.invalid").correcta());
    }

    @Test
    @DisplayName("CP-CU20-118: «.invalid» en las credenciales y servidor «ok.example» → correcta")
    void cp118InvalidEnLasCredenciales() {
        assertTrue(comprobar(TipoSistemaExterno.HCE, "https://pacs.invalid@ok.example/").correcta());
    }

    @Test
    @DisplayName("CP-CU20-119: servidor .invalid con subdominios, con puerto y con ruta y consulta (3 direcciones) → no correcta")
    void cp119InvalidConPuertoYRuta() {
        for (String direccion : new String[] {"https://a.b.c.invalid", "dicom://pacs.invalid:104",
            "https://pacs.invalid/fhir?x=1"}) {
            RespuestaAdaptador r = comprobar(TipoSistemaExterno.RIS_PACS, direccion);

            assertFalse(r.correcta(), direccion);
            assertTrue(r.detalle().contains("no responde"), r.detalle());
        }
    }

    @Test
    @DisplayName("CP-CU20-120: «.invalid» como servidor real y no como credenciales → no correcta")
    void cp120InvalidComoServidorTrasLasCredenciales() {
        assertFalse(comprobar(TipoSistemaExterno.HCE, "https://ok.example@pacs.invalid/").correcta());
    }
}
