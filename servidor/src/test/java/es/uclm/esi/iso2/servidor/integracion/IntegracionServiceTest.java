package es.uclm.esi.iso2.servidor.integracion;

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
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

/** Reglas de CU20 con H2 y adaptadores simulados (DEC-154 y DEC-155). */
class IntegracionServiceTest {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    /** 14/12/2026 22:15:42: la prueba se guarda con la hora truncada a minutos. */
    private static final Clock RELOJ = Clock.fixed(ZonedDateTime.of(2026, 12, 14, 22, 15, 42, 0, ZONA).toInstant(), ZONA);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 22, 15);

    private FabricaConexiones conexiones;
    private IntegracionDAO dao;
    private IntegracionService servicio;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosIntegracion.nueva();
        dao = new IntegracionDAO(conexiones);
        servicio = new IntegracionService(dao, RegistroAdaptadores.conSimulados(), RELOJ);
    }

    private static void error(CodigoError codigo, String campo, Executable operacion) {
        IntegracionException e = assertThrows(IntegracionException.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(campo, e.detalle());
    }

    @Test
    @DisplayName("CP-CU20-26: listar devuelve todos los sistemas, activos o no")
    void listar() {
        assertEquals(3, servicio.listarSistemas().size());
    }

    @Test
    @DisplayName("CP-CU20-27: crear guarda el sistema activo y sin probar, sin los espacios de los extremos")
    void crear() {
        SistemaExterno s = servicio.crearSistema("  PACS nuevo  ", TipoSistemaExterno.RIS_PACS, " dicom://pacs.example:104 ");
        assertEquals("PACS nuevo", s.nombre());
        assertEquals("dicom://pacs.example:104", s.direccion());
        assertTrue(s.activo());
        assertEquals(EstadoConexion.SIN_PROBAR, s.estadoConexion());
        assertEquals(s, dao.buscar(s.id()).orElseThrow());
    }

    @Test
    @DisplayName("CP-CU20-28: crear con datos no válidos responde el campo, antes de mirar la base de datos")
    void crearNoValido() {
        error(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_NOMBRE,
                () -> servicio.crearSistema(" ", TipoSistemaExterno.HCE, "https://x.example"));
        error(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_TIPO,
                () -> servicio.crearSistema("Admisión", null, "https://x.example"));
        error(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_DIRECCION,
                () -> servicio.crearSistema("Admisión", TipoSistemaExterno.HCE, "dicom://x.example"));
        assertEquals(3, dao.listar().size());
    }

    @Test
    @DisplayName("CP-CU20-29: crear con un nombre que ya existe (sin distinguir mayúsculas) → SISTEMA_EXTERNO_DUPLICADO")
    void crearDuplicado() {
        error(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null,
                () -> servicio.crearSistema("pacs ANTIGUO", TipoSistemaExterno.RIS_PACS, "dicom://p.example"));
    }

    @Test
    @DisplayName("CP-CU20-30: modificar solo el nombre conserva la última prueba")
    void modificarNombre() {
        SistemaExterno s = servicio.modificarSistema(2, "Admisión central", TipoSistemaExterno.ADMISION,
                "mllp://admision.example:2575");
        assertEquals("Admisión central", s.nombre());
        assertEquals(EstadoConexion.CORRECTA, s.estadoConexion());
        assertEquals(LocalDateTime.of(2026, 12, 1, 10, 0), s.ultimaPrueba());
        assertEquals(s, dao.buscar(2).orElseThrow());
    }

    @Test
    @DisplayName("CP-CU20-31: modificar la dirección o el tipo deja el sistema sin probar (RN-04)")
    void modificarDireccionOTipo() {
        SistemaExterno s = servicio.modificarSistema(2, "Admisión", TipoSistemaExterno.ADMISION, "https://adm.example");
        assertEquals(EstadoConexion.SIN_PROBAR, s.estadoConexion());
        assertNull(s.ultimaPrueba());
        assertEquals(s, dao.buscar(2).orElseThrow());

        servicio.probarConexion(2);
        SistemaExterno otroTipo = servicio.modificarSistema(2, "Admisión", TipoSistemaExterno.HCE, "https://adm.example");
        assertEquals(EstadoConexion.SIN_PROBAR, otroTipo.estadoConexion());
    }

    @Test
    @DisplayName("CP-CU20-32: modificar con sus propios datos no da duplicado; con el nombre de otro, sí")
    void modificarDuplicado() {
        servicio.modificarSistema(1, "HISTORIA CLÍNICA", TipoSistemaExterno.HCE, "https://hce.example/fhir");
        error(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null,
                () -> servicio.modificarSistema(1, "admisión", TipoSistemaExterno.HCE, "https://hce.example/fhir"));
    }

    @Test
    @DisplayName("CP-CU20-33: modificar sin id, con datos no válidos o un sistema que no existe")
    void modificarErrores() {
        error(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_ID,
                () -> servicio.modificarSistema(null, "X", TipoSistemaExterno.HCE, "https://x.example"));
        error(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_NOMBRE,
                () -> servicio.modificarSistema(99, "x".repeat(101), TipoSistemaExterno.HCE, "https://x.example"));
        error(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null,
                () -> servicio.modificarSistema(99, "X", TipoSistemaExterno.HCE, "https://x.example"));
    }

    @Test
    @DisplayName("CP-CU20-34: activar y desactivar; pedir el estado que ya tiene no cambia nada")
    void cambiarEstado() {
        assertFalse(servicio.cambiarEstado(1, false).activo());
        assertFalse(dao.buscar(1).orElseThrow().activo());
        SistemaExterno igual = servicio.cambiarEstado(1, false);
        assertFalse(igual.activo());
        assertTrue(servicio.cambiarEstado(3, true).activo());
        error(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_ID, () -> servicio.cambiarEstado(null, true));
        error(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null, () -> servicio.cambiarEstado(99, true));
    }

    @Test
    @DisplayName("CP-CU20-35: probar un sistema que responde lo deja CORRECTA con la fecha truncada a minutos")
    void probarCorrecta() {
        PruebaConexion p = servicio.probarConexion(1);
        assertTrue(p.correcta());
        assertEquals(AHORA, p.sistema().ultimaPrueba());
        assertTrue(p.mensaje().contains("HL7 FHIR"), p.mensaje());
        assertEquals(p.sistema(), dao.buscar(1).orElseThrow());
    }

    @Test
    @DisplayName("CP-CU20-36: probar un sistema que no responde (dominio .invalid) lo deja FALLIDA, sin error")
    void probarFallida() {
        servicio.cambiarEstado(3, true);
        PruebaConexion p = servicio.probarConexion(3);
        assertFalse(p.correcta());
        assertEquals(EstadoConexion.FALLIDA, dao.buscar(3).orElseThrow().estadoConexion());
        assertEquals(AHORA, dao.buscar(3).orElseThrow().ultimaPrueba());
        assertTrue(p.mensaje().contains("no responde"), p.mensaje());
    }

    @Test
    @DisplayName("CP-CU20-37: probar un sistema desactivado → SISTEMA_EXTERNO_INACTIVO y no cambia su última prueba")
    void probarInactivo() {
        error(CodigoError.SISTEMA_EXTERNO_INACTIVO, null, () -> servicio.probarConexion(3));
        assertEquals(LocalDateTime.of(2026, 12, 2, 9, 30), dao.buscar(3).orElseThrow().ultimaPrueba());
        error(CodigoError.CAMPO_OBLIGATORIO, ProtocoloIntegracion.CAMPO_ID, () -> servicio.probarConexion(null));
        error(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null, () -> servicio.probarConexion(99));
    }

    @Test
    @DisplayName("CP-CU20-38: sin adaptador, si el adaptador falla o si no responde nada, la prueba es FALLIDA (RN-06)")
    void adaptadorQueFalla() {
        IntegracionService sinAdaptadores = new IntegracionService(dao, new RegistroAdaptadores(List.of()), RELOJ);
        PruebaConexion p = sinAdaptadores.probarConexion(1);
        assertFalse(p.correcta());
        assertTrue(p.mensaje().contains("adaptador"), p.mensaje());

        IntegracionService roto = new IntegracionService(dao, new RegistroAdaptadores(List.of(
                adaptador(TipoSistemaExterno.HCE, d -> {
                    throw new IllegalStateException("tiempo de espera agotado");
                }))), RELOJ);
        PruebaConexion p2 = roto.probarConexion(1);
        assertFalse(p2.correcta());
        assertTrue(p2.mensaje().contains("tiempo de espera agotado"), p2.mensaje());

        IntegracionService mudo = new IntegracionService(dao,
                new RegistroAdaptadores(List.of(adaptador(TipoSistemaExterno.HCE, d -> null))), RELOJ);
        assertFalse(mudo.probarConexion(1).correcta());
    }

    @Test
    @DisplayName("CP-CU20-39: el servicio usa el adaptador del tipo del sistema y le pasa su dirección")
    void usaElAdaptadorDelTipo() {
        AtomicInteger llamadas = new AtomicInteger();
        IAdaptadorSistemaExterno real = adaptador(TipoSistemaExterno.ADMISION, d -> {
            llamadas.incrementAndGet();
            assertEquals("mllp://admision.example:2575", d);
            return new RespuestaAdaptador(true, "ACK");
        });
        IntegracionService s = new IntegracionService(dao, new RegistroAdaptadores(List.of(
                new AdaptadorSimulado(TipoSistemaExterno.ADMISION), real)), RELOJ);
        assertEquals("ACK", s.probarConexion(2).mensaje());
        assertEquals(1, llamadas.get());
    }

    @Test
    @DisplayName("CP-CU20-40: si el sistema desaparece entre la lectura y la escritura → SISTEMA_EXTERNO_NO_ENCONTRADO")
    void desapareceAlEscribir() {
        IntegracionDAO fantasma = new IntegracionDAO(conexiones) {
            @Override
            public boolean actualizar(int id, String n, TipoSistemaExterno t, String d, boolean r) {
                return false;
            }

            @Override
            public boolean actualizarActivo(int id, boolean activo) {
                return false;
            }

            @Override
            public boolean guardarPrueba(int id, EstadoConexion e, LocalDateTime c) {
                return false;
            }
        };
        IntegracionService s = new IntegracionService(fantasma, RegistroAdaptadores.conSimulados(), RELOJ);
        error(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null,
                () -> s.modificarSistema(1, "Historia clínica", TipoSistemaExterno.HCE, "https://hce.example/fhir"));
        error(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null, () -> s.cambiarEstado(1, false));
        error(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null, () -> s.probarConexion(1));
    }

    private static IAdaptadorSistemaExterno adaptador(TipoSistemaExterno tipo,
            java.util.function.Function<String, RespuestaAdaptador> respuesta) {
        return new IAdaptadorSistemaExterno() {
            @Override
            public TipoSistemaExterno tipo() {
                return tipo;
            }

            @Override
            public RespuestaAdaptador comprobarConexion(String direccion) {
                return respuesta.apply(direccion);
            }
        };
    }
}
