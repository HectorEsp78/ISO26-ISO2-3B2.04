package es.uclm.esi.iso2.cliente.servicio;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.*;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link ServicioIntegracionEnMemoria}: el modo sin servidor
 * debe aplicar las mismas reglas que el servidor (nombre, RN-04, hora de la prueba y {@code .invalid}).
 * Complementan a {@code ServicioIntegracionEnMemoriaTest} (CP-CU20-64 a 68), que no se modifica.
 */
class ServicioIntegracionEnMemoriaPruebasCU20Test {

    private static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-14T21:15:42Z"), ZoneOffset.UTC);
    private static final LocalDateTime PRUEBA_ADMISION = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final LocalDateTime PRUEBA_PACS = LocalDateTime.of(2026, 12, 2, 9, 30);
    private static final String URL_VALIDA = "https://x.example";

    private ServicioIntegracionEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = servicioCon(RELOJ);
    }

    private static ServicioIntegracionEnMemoria servicioCon(Clock reloj) {
        return new ServicioIntegracionEnMemoria(List.of(
                new SistemaExterno(1, "Admisión del hospital", TipoSistemaExterno.ADMISION, "mllp://adm.example:2575",
                        true, EstadoConexion.CORRECTA, PRUEBA_ADMISION),
                new SistemaExterno(2, "PACS antiguo", TipoSistemaExterno.RIS_PACS, "dicom://pacs.invalid:104",
                        false, EstadoConexion.FALLIDA, PRUEBA_PACS),
                new SistemaExterno(3, "Historia clínica", TipoSistemaExterno.HCE, "https://hce.example/fhir",
                        true, EstadoConexion.SIN_PROBAR, null)), reloj);
    }

    private static ExcepcionServicioIntegracion fallo(Runnable operacion) {
        return assertThrows(ExcepcionServicioIntegracion.class, operacion::run);
    }

    private SistemaExterno buscar(int id) {
        return servicio.sistemas().stream().filter(s -> s.id() == id).findFirst().orElseThrow();
    }

    @Test
    @DisplayName("CP-CU20-182: nombre «Admision del hospital» sin tilde aunque exista «Admisión del hospital» → se crea")
    void cp182NombreSinTilde() {
        SistemaExterno s = servicio.crear("Admision del hospital", TipoSistemaExterno.HCE, URL_VALIDA);

        assertEquals(4, s.id());
        assertEquals(4, servicio.sistemas().size());
    }

    @Test
    @DisplayName("CP-CU20-183: misma dirección con espacios y solo cambia el tipo → conserva la prueba / queda SIN_PROBAR")
    void cp183SinCambioYCambioDeTipo() {
        SistemaExterno igual = servicio.modificar(1, "Admisión del hospital", TipoSistemaExterno.ADMISION,
                "  mllp://adm.example:2575  ");

        assertEquals(EstadoConexion.CORRECTA, igual.estadoConexion());
        assertEquals(PRUEBA_ADMISION, igual.ultimaPrueba());

        servicio.probarConexion(3);
        SistemaExterno otroTipo = servicio.modificar(3, "Historia clínica", TipoSistemaExterno.ADMISION,
                "https://hce.example/fhir");

        assertEquals(EstadoConexion.SIN_PROBAR, otroTipo.estadoConexion());
        assertNull(otroTipo.ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-184: modificar solo el nombre de un sistema desactivado → se puede y sigue desactivado")
    void cp184ModificarUnSistemaDesactivado() {
        servicio.modificar(2, "PACS retirado", TipoSistemaExterno.RIS_PACS, "dicom://pacs.invalid:104");

        SistemaExterno s = buscar(2);
        assertEquals("PACS retirado", s.nombre());
        assertFalse(s.activo());
        assertEquals(EstadoConexion.FALLIDA, s.estadoConexion());
        assertEquals(PRUEBA_PACS, s.ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-185: desactivar y reactivar un sistema probado, y probar el desactivado → conserva resultado y fecha; SISTEMA_EXTERNO_INACTIVO")
    void cp185CambiarElEstadoConservaLaPrueba() {
        servicio.cambiarEstado(1, false);
        assertEquals(EstadoConexion.CORRECTA, buscar(1).estadoConexion());
        assertEquals(PRUEBA_ADMISION, buscar(1).ultimaPrueba());
        assertEquals(CodigoError.SISTEMA_EXTERNO_INACTIVO, fallo(() -> servicio.probarConexion(1)).codigo());

        servicio.cambiarEstado(1, true);

        assertTrue(buscar(1).activo());
        assertEquals(EstadoConexion.CORRECTA, buscar(1).estadoConexion());
        assertEquals(PRUEBA_ADMISION, buscar(1).ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-186: reloj a las 23:59:59.999 y a las 00:00:00 → fechas 23:59 y 00:00")
    void cp186FechaTruncadaALosMinutos() {
        ServicioIntegracionEnMemoria finDeDia = servicioCon(
                Clock.fixed(Instant.parse("2026-12-14T23:59:59.999Z"), ZoneOffset.UTC));
        ServicioIntegracionEnMemoria medianoche = servicioCon(
                Clock.fixed(Instant.parse("2026-12-14T00:00:00Z"), ZoneOffset.UTC));

        assertEquals(LocalDateTime.of(2026, 12, 14, 23, 59), finDeDia.probarConexion(1).sistema().ultimaPrueba());
        assertEquals(LocalDateTime.of(2026, 12, 14, 0, 0), medianoche.probarConexion(1).sistema().ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-187: «.invalid» solo en la ruta o en las credenciales → CORRECTA")
    void cp187InvalidFueraDelServidor() {
        SistemaExterno ruta = servicio.crear("Ruta", TipoSistemaExterno.HCE, "https://ok.example/pacs.invalid");
        SistemaExterno credenciales = servicio.crear("Credenciales", TipoSistemaExterno.HCE,
                "https://pacs.invalid@ok.example/");

        assertEquals(EstadoConexion.CORRECTA, servicio.probarConexion(ruta.id()).sistema().estadoConexion());
        assertEquals(EstadoConexion.CORRECTA, servicio.probarConexion(credenciales.id()).sistema().estadoConexion());
    }

    @Test
    @DisplayName("CP-CU20-188: crear con nombre vacío, de 101, tipo nulo, dirección vacía, «ftp://» y con espacio interior → mismo código y campo que el servidor")
    void cp188CrearConDatosNoValidos() {
        assertFallo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_NOMBRE,
                () -> servicio.crear(" ", TipoSistemaExterno.HCE, URL_VALIDA));
        assertFallo(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_NOMBRE,
                () -> servicio.crear("n".repeat(101), TipoSistemaExterno.HCE, URL_VALIDA));
        assertFallo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_TIPO,
                () -> servicio.crear("Nuevo", null, URL_VALIDA));
        assertFallo(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_DIRECCION,
                () -> servicio.crear("Nuevo", TipoSistemaExterno.HCE, ""));
        assertFallo(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_DIRECCION,
                () -> servicio.crear("Nuevo", TipoSistemaExterno.HCE, "ftp://x.example"));
        assertFallo(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_DIRECCION,
                () -> servicio.crear("Nuevo", TipoSistemaExterno.HCE, "https://x.example/a b"));
        assertEquals(3, servicio.sistemas().size());
    }

    private static void assertFallo(CodigoError codigo, String campo, Runnable operacion) {
        ExcepcionServicioIntegracion e = fallo(operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(campo, e.detalle());
    }

    @Test
    @DisplayName("CP-CU20-189: crear «ADMISIÓN DEL HOSPITAL» y «  PACS antiguo  » (desactivado) → SISTEMA_EXTERNO_DUPLICADO")
    void cp189NombresRepetidos() {
        assertEquals(CodigoError.SISTEMA_EXTERNO_DUPLICADO,
                fallo(() -> servicio.crear("ADMISIÓN DEL HOSPITAL", TipoSistemaExterno.HCE, URL_VALIDA)).codigo());
        assertEquals(CodigoError.SISTEMA_EXTERNO_DUPLICADO,
                fallo(() -> servicio.crear("  PACS antiguo  ", TipoSistemaExterno.HCE, URL_VALIDA)).codigo());
    }

    @Test
    @DisplayName("CP-CU20-190: modificar, cambiar estado y probar con el id 99 → SISTEMA_EXTERNO_NO_ENCONTRADO")
    void cp190IdQueNoExiste() {
        assertEquals(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO,
                fallo(() -> servicio.modificar(99, "Otro", TipoSistemaExterno.HCE, URL_VALIDA)).codigo());
        assertEquals(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, fallo(() -> servicio.cambiarEstado(99, true)).codigo());
        assertEquals(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, fallo(() -> servicio.probarConexion(99)).codigo());
    }

    @Test
    @DisplayName("CP-CU20-191: probar «.invalid» con puerto y con ruta y consulta → FALLIDA")
    void cp191InvalidConPuertoYConRuta() {
        SistemaExterno puerto = servicio.crear("Con puerto", TipoSistemaExterno.RIS_PACS, "dicom://x.invalid:104");
        SistemaExterno ruta = servicio.crear("Con ruta", TipoSistemaExterno.HCE, "https://x.invalid/fhir?x=1");

        PruebaConexion p1 = servicio.probarConexion(puerto.id());
        PruebaConexion p2 = servicio.probarConexion(ruta.id());

        assertEquals(EstadoConexion.FALLIDA, p1.sistema().estadoConexion());
        assertEquals(EstadoConexion.FALLIDA, p2.sistema().estadoConexion());
    }
}
