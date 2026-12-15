package es.uclm.esi.iso2.comun.protocolo;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link ProtocoloIntegracion}: todos los tipos y estados,
 * fechas en los extremos del día, escapes y cada forma de mensaje mal formado, aislada. Complementan a
 * {@code ProtocoloIntegracionTest} (CP-CU20-13 a 17), que no se modifica.
 */
class ProtocoloIntegracionPruebasCU20Test {

    private static SistemaExterno sistema(String nombre, TipoSistemaExterno tipo, boolean activo,
            EstadoConexion estado, LocalDateTime fecha) {
        return new SistemaExterno(5, nombre, tipo, "https://x.example/fhir", activo, estado, fecha);
    }

    /** Campos de un sistema correcto, para estropear uno a uno. */
    private static List<String> camposValidos() {
        return new ArrayList<>(List.of("5", "HCE", "HCE", "https://x.example", "true", "SIN_PROBAR", ""));
    }

    private static List<String> conCampo(int posicion, String valor) {
        List<String> campos = camposValidos();
        campos.set(posicion, valor);
        return campos;
    }

    private static List<String> datos(String linea) {
        List<String> campos = Protocolo.descomponer(linea);
        assertEquals(Protocolo.OK, campos.get(0));
        return campos.subList(1, campos.size());
    }

    private static void assertNoValido(List<String> campos, String motivo) {
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemaDesdeCampos(campos), motivo);
    }

    @Test
    @DisplayName("CP-CU20-96: HCE activo, SIN_PROBAR y sin fecha → ida y vuelta idéntica y fecha vacía")
    void cp96HceSinProbarSinFecha() {
        SistemaExterno s = sistema("HCE", TipoSistemaExterno.HCE, true, EstadoConexion.SIN_PROBAR, null);

        List<String> campos = ProtocoloIntegracion.camposSistema(s);

        assertEquals("", campos.get(6));
        assertEquals(s, ProtocoloIntegracion.sistemaDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU20-97: ADMISION inactivo, CORRECTA a las 00:00 → fecha «2026-01-05T00:00» e ida y vuelta idéntica")
    void cp97FechaEnLaMedianoche() {
        SistemaExterno s = sistema("Adm", TipoSistemaExterno.ADMISION, false, EstadoConexion.CORRECTA,
                LocalDateTime.of(2026, 1, 5, 0, 0));

        List<String> campos = ProtocoloIntegracion.camposSistema(s);

        assertEquals("2026-01-05T00:00", campos.get(6));
        assertEquals(s, ProtocoloIntegracion.sistemaDesdeCampos(datos(ProtocoloIntegracion.respuestaSistema(s))));
    }

    @Test
    @DisplayName("CP-CU20-98: RIS_PACS FALLIDA a las 23:59 con «;», «\\» y salto de línea en el nombre → se recupera igual")
    void cp98NombreConSeparadoresYFechaAlFinalDelDia() {
        SistemaExterno s = sistema("Ñandú; \\ x\nsegunda línea", TipoSistemaExterno.RIS_PACS, true,
                EstadoConexion.FALLIDA, LocalDateTime.of(2026, 12, 31, 23, 59));

        String linea = ProtocoloIntegracion.respuestaSistema(s);

        assertFalse(linea.contains("\n"));
        assertEquals(s, ProtocoloIntegracion.sistemaDesdeCampos(datos(linea)));
    }

    @Test
    @DisplayName("CP-CU20-99: lista vacía («OK;0») y lista de 3 sistemas → misma lista y mismo orden")
    void cp99ListaVaciaYDeTres() {
        assertEquals("OK;0", ProtocoloIntegracion.respuestaSistemas(List.of()));
        assertEquals(List.of(), ProtocoloIntegracion.sistemasDesdeCampos(datos("OK;0")));

        List<SistemaExterno> tres = List.of(
                sistema("C", TipoSistemaExterno.HCE, true, EstadoConexion.SIN_PROBAR, null),
                sistema("A", TipoSistemaExterno.ADMISION, false, EstadoConexion.CORRECTA,
                        LocalDateTime.of(2026, 12, 1, 10, 0)),
                sistema("B", TipoSistemaExterno.RIS_PACS, true, EstadoConexion.FALLIDA,
                        LocalDateTime.of(2026, 12, 2, 9, 30)));
        assertEquals(tres, ProtocoloIntegracion.sistemasDesdeCampos(
                datos(ProtocoloIntegracion.respuestaSistemas(tres))));
    }

    @Test
    @DisplayName("CP-CU20-100: mensaje con «;», comillas y «\\», mensaje vacío y mensaje nulo → ida y vuelta; nulo → vacío")
    void cp100MensajeDeLaPrueba() {
        SistemaExterno s = sistema("HCE", TipoSistemaExterno.HCE, true, EstadoConexion.CORRECTA,
                LocalDateTime.of(2026, 12, 14, 10, 15));
        String texto = "Responde; \"ok\" \\ fin";

        assertEquals(new PruebaConexion(s, texto), ProtocoloIntegracion.pruebaDesdeCampos(
                datos(ProtocoloIntegracion.respuestaPrueba(new PruebaConexion(s, texto)))));
        assertEquals(new PruebaConexion(s, ""), ProtocoloIntegracion.pruebaDesdeCampos(
                datos(ProtocoloIntegracion.respuestaPrueba(new PruebaConexion(s, "")))));
        assertEquals(new PruebaConexion(s, ""), ProtocoloIntegracion.pruebaDesdeCampos(
                datos(ProtocoloIntegracion.respuestaPrueba(new PruebaConexion(s, null)))));
    }

    @Test
    @DisplayName("CP-CU20-101: n = 2 con los campos de un solo sistema → IllegalArgumentException")
    void cp101FaltanCampos() {
        List<String> campos = new ArrayList<>(List.of("2"));
        campos.addAll(camposValidos());

        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU20-102: n = -1 y n = x → IllegalArgumentException")
    void cp102NumeroDeSistemasNoValido() {
        for (String n : List.of("-1", "x")) {
            List<String> campos = new ArrayList<>(List.of(n));
            campos.addAll(camposValidos());
            assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(campos),
                    "n = " + n);
        }
    }

    @Test
    @DisplayName("CP-CU20-103: n = Integer.MAX_VALUE con 7 campos → IllegalArgumentException sin desbordar")
    void cp103NumeroDeSistemasEnElMaximoDeInt() {
        List<String> campos = new ArrayList<>(List.of(String.valueOf(Integer.MAX_VALUE)));
        campos.addAll(camposValidos());

        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU20-104: n = 1 con 8 campos (sobra uno) → IllegalArgumentException")
    void cp104SobranCampos() {
        List<String> campos = new ArrayList<>(List.of("1"));
        campos.addAll(camposValidos());
        campos.add("sobra");

        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.sistemasDesdeCampos(campos));
    }

    @Test
    @DisplayName("CP-CU20-105: fecha con segundos «2026-12-14T10:15:30» → IllegalArgumentException")
    void cp105FechaConSegundos() {
        assertNoValido(conCampo(6, "2026-12-14T10:15:30"), "fecha con segundos");
    }

    @Test
    @DisplayName("CP-CU20-106: fecha inexistente «2026-02-30T10:00» → IllegalArgumentException")
    void cp106FechaInexistente() {
        assertNoValido(conCampo(6, "2026-02-30T10:00"), "30 de febrero");
    }

    @Test
    @DisplayName("CP-CU20-107: hora «2026-12-14T24:00» → IllegalArgumentException")
    void cp107HoraVeinticuatro() {
        assertNoValido(conCampo(6, "2026-12-14T24:00"), "hora 24");
    }

    @Test
    @DisplayName("CP-CU20-108: fecha con formato de pantalla «14/12/2026 10:00» → IllegalArgumentException")
    void cp108FechaConFormatoDePantalla() {
        assertNoValido(conCampo(6, "14/12/2026 10:00"), "formato de pantalla");
    }

    @Test
    @DisplayName("CP-CU20-109: tipo «hce» (minúsculas) y tipo «FTP» → IllegalArgumentException")
    void cp109TipoNoValido() {
        assertNoValido(conCampo(2, "hce"), "minúsculas");
        assertNoValido(conCampo(2, "FTP"), "tipo desconocido");
    }

    @Test
    @DisplayName("CP-CU20-110: estado de conexión «OK» → IllegalArgumentException")
    void cp110EstadoNoValido() {
        assertNoValido(conCampo(5, "OK"), "estado desconocido");
    }

    @Test
    @DisplayName("CP-CU20-111: activo «TRUE», «1» y vacío → IllegalArgumentException")
    void cp111ActivoNoValido() {
        assertNoValido(conCampo(4, "TRUE"), "TRUE");
        assertNoValido(conCampo(4, "1"), "1");
        assertNoValido(conCampo(4, ""), "vacío");
    }

    @Test
    @DisplayName("CP-CU20-112: id vacío y id «x» → IllegalArgumentException")
    void cp112IdNoValido() {
        assertNoValido(conCampo(0, ""), "id vacío");
        assertNoValido(conCampo(0, "x"), "id no numérico");
    }

    @Test
    @DisplayName("CP-CU20-113: sistema con 6 y con 8 campos, prueba con 7 campos → IllegalArgumentException")
    void cp113NumeroDeCamposIncorrecto() {
        List<String> seis = camposValidos().subList(0, 6);
        List<String> ocho = camposValidos();
        ocho.add("sobra");

        assertNoValido(new ArrayList<>(seis), "6 campos");
        assertNoValido(ocho, "8 campos");
        assertThrows(IllegalArgumentException.class, () -> ProtocoloIntegracion.pruebaDesdeCampos(camposValidos()),
                "prueba sin mensaje");
    }

    @Test
    @DisplayName("CP-CU20-114: errores SISTEMA_EXTERNO_NO_ENCONTRADO, _DUPLICADO e _INACTIVO → Respuesta.leer los reconoce")
    void cp114CodigosDeError() {
        for (CodigoError codigo : List.of(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO,
                CodigoError.SISTEMA_EXTERNO_DUPLICADO, CodigoError.SISTEMA_EXTERNO_INACTIVO)) {
            Respuesta r = Respuesta.leer("ERROR;" + codigo.name());

            assertFalse(r.correcta(), codigo.name());
            assertEquals(codigo, r.codigo());
        }
    }
}
