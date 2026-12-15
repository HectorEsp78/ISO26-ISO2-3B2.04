package es.uclm.esi.iso2.servidor.integracion;

import static org.junit.jupiter.api.Assertions.*;

import es.uclm.esi.iso2.comun.dominio.EstadoConexion;
import es.uclm.esi.iso2.comun.dominio.PruebaConexion;
import es.uclm.esi.iso2.comun.dominio.SistemaExterno;
import es.uclm.esi.iso2.comun.dominio.TipoSistemaExterno;
import es.uclm.esi.iso2.comun.dominio.ValidadorSistemaExterno;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloIntegracion;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.function.Executable;

/**
 * Pruebas cruzadas de CU20 (DEC-052) sobre {@link IntegracionService} con H2 y adaptadores simulados:
 * límites de los datos contra las columnas, comparación del nombre, qué cambios reinician la prueba
 * (RN-04), orden de las comprobaciones, hora de la prueba y datos de {@code 02_datos.sql}. Complementan
 * a {@code IntegracionServiceTest} (CP-CU20-26 a 40), que no se modifica.
 */
class IntegracionServicePruebasCU20Test {

    private static final ZoneId ZONA = ZoneId.of("Europe/Madrid");
    private static final Clock RELOJ = reloj(22, 15, 42, 0);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 14, 22, 15);
    private static final LocalDateTime PRUEBA_ADMISION = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final LocalDateTime PRUEBA_PACS = LocalDateTime.of(2026, 12, 2, 9, 30);

    private FabricaConexiones conexiones;
    private IntegracionDAO dao;
    private IntegracionService servicio;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosIntegracion.nueva();
        dao = new IntegracionDAO(conexiones);
        servicio = new IntegracionService(dao, RegistroAdaptadores.conSimulados(), RELOJ);
    }

    private static Clock reloj(int hora, int minuto, int segundo, int nanos) {
        return Clock.fixed(ZonedDateTime.of(2026, 12, 14, hora, minuto, segundo, nanos, ZONA).toInstant(), ZONA);
    }

    private static void error(CodigoError codigo, String campo, Executable operacion) {
        IntegracionException e = assertThrows(IntegracionException.class, operacion);
        assertEquals(codigo, e.codigo());
        assertEquals(campo, e.detalle());
    }

    private static String direccionDeLongitud(int longitud) {
        String base = "https://h.example/";
        return base + "p".repeat(longitud - base.length());
    }

    private static IAdaptadorSistemaExterno adaptador(TipoSistemaExterno tipo,
            Function<String, RespuestaAdaptador> respuesta) {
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

    private IntegracionService servicioCon(Clock reloj, IAdaptadorSistemaExterno... adaptadores) {
        return new IntegracionService(dao, new RegistroAdaptadores(List.of(adaptadores)), reloj);
    }

    // ---- Altas válidas ----

    @Test
    @DisplayName("CP-CU20-123: nombre de 100 caracteres y dirección de 255 caben en la base de datos y se leen igual")
    void cp123LongitudesMaximasEnLaBaseDeDatos() {
        String nombre = "n".repeat(100);
        String direccion = direccionDeLongitud(255);

        SistemaExterno creado = servicio.crearSistema(nombre, TipoSistemaExterno.HCE, direccion);

        assertEquals(creado, dao.buscar(creado.id()).orElseThrow());
        assertEquals(100, dao.buscar(creado.id()).orElseThrow().nombre().length());
        assertEquals(255, dao.buscar(creado.id()).orElseThrow().direccion().length());
    }

    @Test
    @DisplayName("CP-CU20-124: nombre «Z» con ADMISION → activo, SIN_PROBAR y sin fecha")
    void cp124NombreDeUnCaracter() {
        SistemaExterno s = servicio.crearSistema("Z", TipoSistemaExterno.ADMISION, "mllp://z.example");

        assertTrue(s.activo());
        assertEquals(EstadoConexion.SIN_PROBAR, s.estadoConexion());
        assertNull(s.ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-125: nombre con «;» y «\\» y tilde → se guarda y se lee igual")
    void cp125NombreConSeparadores() {
        SistemaExterno s = servicio.crearSistema("Ñandú; \\ x", TipoSistemaExterno.RIS_PACS, "dicom://p.example");

        assertEquals(s, dao.buscar(s.id()).orElseThrow());
        assertEquals("Ñandú; \\ x", dao.buscar(s.id()).orElseThrow().nombre());
    }

    @Test
    @DisplayName("CP-CU20-126: «Admision» sin tilde aunque exista «Admisión» → no es duplicado")
    void cp126NombreSinTilde() {
        SistemaExterno s = servicio.crearSistema("Admision", TipoSistemaExterno.HCE, "https://x.example");

        assertEquals(4, s.id());
        assertEquals(4, dao.listar().size());
    }

    // ---- Altas no válidas ----

    @Test
    @DisplayName("CP-CU20-127: nombre «ADMISIÓN» y existe «Admisión» → SISTEMA_EXTERNO_DUPLICADO")
    void cp127DuplicadoEnMayusculas() {
        error(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null,
                () -> servicio.crearSistema("ADMISIÓN", TipoSistemaExterno.HCE, "https://x.example"));
    }

    @Test
    @DisplayName("CP-CU20-128: nombre «  Admisión  » con espacios en los extremos → SISTEMA_EXTERNO_DUPLICADO")
    void cp128DuplicadoConEspacios() {
        error(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null,
                () -> servicio.crearSistema("  Admisión  ", TipoSistemaExterno.HCE, "https://x.example"));
    }

    @Test
    @DisplayName("CP-CU20-129: nombre «pacs antiguo» y existe «PACS antiguo» desactivado → SISTEMA_EXTERNO_DUPLICADO")
    void cp129DuplicadoConUnSistemaDesactivado() {
        error(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null,
                () -> servicio.crearSistema("pacs antiguo", TipoSistemaExterno.HCE, "https://x.example"));
    }

    @Test
    @DisplayName("CP-CU20-130: otra alta del mismo nombre justo antes (el DAO dice «libre») → SISTEMA_EXTERNO_DUPLICADO por la restricción UNIQUE")
    void cp130DuplicadoPorLaRestriccionUnique() {
        IntegracionDAO ciego = new IntegracionDAO(conexiones) {
            @Override
            public boolean existeNombre(String nombre, int exceptoId) {
                return false;
            }
        };
        IntegracionService sinComprobar = new IntegracionService(ciego, RegistroAdaptadores.conSimulados(), RELOJ);

        error(CodigoError.SISTEMA_EXTERNO_DUPLICADO, null,
                () -> sinComprobar.crearSistema("Admisión", TipoSistemaExterno.ADMISION, "mllp://otra.example"));
        assertEquals(3, dao.listar().size());
    }

    @Test
    @DisplayName("CP-CU20-131: nombre repetido y dirección no válida → CAMPO_NO_VALIDO · direccion (los campos van antes que la base de datos)")
    void cp131LosCamposVanAntesQueElDuplicado() {
        error(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_DIRECCION,
                () -> servicio.crearSistema("Admisión", TipoSistemaExterno.HCE, "ftp://x.example"));
    }

    // ---- Modificaciones (RN-04) ----

    @Test
    @DisplayName("CP-CU20-132: modificar el sistema 2 sin ningún cambio → conserva CORRECTA y la fecha, también en la base de datos")
    void cp132ModificarSinCambios() {
        SistemaExterno m = servicio.modificarSistema(2, "Admisión", TipoSistemaExterno.ADMISION,
                "mllp://admision.example:2575");

        assertEquals(EstadoConexion.CORRECTA, m.estadoConexion());
        assertEquals(PRUEBA_ADMISION, m.ultimaPrueba());
        assertEquals(m, dao.buscar(2).orElseThrow());
    }

    @Test
    @DisplayName("CP-CU20-133: misma dirección con espacios en los extremos → no cuenta como cambio y conserva la prueba")
    void cp133DireccionConEspacios() {
        SistemaExterno m = servicio.modificarSistema(2, "Admisión", TipoSistemaExterno.ADMISION,
                "  mllp://admision.example:2575  ");

        assertEquals(EstadoConexion.CORRECTA, m.estadoConexion());
        assertEquals(PRUEBA_ADMISION, dao.buscar(2).orElseThrow().ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-134: solo cambia el tipo de un sistema probado (HCE → ADMISION) → SIN_PROBAR y sin fecha")
    void cp134SoloCambiaElTipo() {
        servicio.probarConexion(1);

        SistemaExterno m = servicio.modificarSistema(1, "Historia clínica", TipoSistemaExterno.ADMISION,
                "https://hce.example/fhir");

        assertEquals(EstadoConexion.SIN_PROBAR, m.estadoConexion());
        assertNull(m.ultimaPrueba());
        assertEquals(m, dao.buscar(1).orElseThrow());
    }

    @Test
    @DisplayName("CP-CU20-135: solo cambia la dirección de un sistema probado → SIN_PROBAR y sin fecha")
    void cp135SoloCambiaLaDireccion() {
        servicio.probarConexion(1);

        SistemaExterno m = servicio.modificarSistema(1, "Historia clínica", TipoSistemaExterno.HCE,
                "https://hce2.example/fhir");

        assertEquals(EstadoConexion.SIN_PROBAR, m.estadoConexion());
        assertNull(dao.buscar(1).orElseThrow().ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-136: cambia la dirección del sistema 3 (FALLIDA y desactivado) → SIN_PROBAR, sin fecha y sigue desactivado")
    void cp136CambiaLaDireccionDeUnSistemaDesactivado() {
        SistemaExterno m = servicio.modificarSistema(3, "PACS antiguo", TipoSistemaExterno.RIS_PACS,
                "dicom://pacs2.invalid:104");

        assertEquals(EstadoConexion.SIN_PROBAR, m.estadoConexion());
        assertNull(m.ultimaPrueba());
        assertFalse(dao.buscar(3).orElseThrow().activo());
    }

    @Test
    @DisplayName("CP-CU20-137: solo cambia el nombre del sistema 3 (FALLIDA y desactivado) → conserva FALLIDA, la fecha y sigue desactivado")
    void cp137SoloCambiaElNombreDeUnSistemaDesactivado() {
        servicio.modificarSistema(3, "PACS retirado", TipoSistemaExterno.RIS_PACS, "dicom://pacs.invalid:104");

        SistemaExterno guardado = dao.buscar(3).orElseThrow();
        assertEquals("PACS retirado", guardado.nombre());
        assertEquals(EstadoConexion.FALLIDA, guardado.estadoConexion());
        assertEquals(PRUEBA_PACS, guardado.ultimaPrueba());
        assertFalse(guardado.activo());
    }

    @Test
    @DisplayName("CP-CU20-138: id 99 que no existe con dirección «ftp://x» → CAMPO_NO_VALIDO (los campos van antes que la existencia)")
    void cp138LosCamposVanAntesQueLaExistencia() {
        error(CodigoError.CAMPO_NO_VALIDO, ProtocoloIntegracion.CAMPO_DIRECCION,
                () -> servicio.modificarSistema(99, "Otro", TipoSistemaExterno.HCE, "ftp://x"));
    }

    @Test
    @DisplayName("CP-CU20-139: id 99 que no existe con el nombre de otro sistema → SISTEMA_EXTERNO_NO_ENCONTRADO (la existencia va antes que el duplicado)")
    void cp139LaExistenciaVaAntesQueElDuplicado() {
        error(CodigoError.SISTEMA_EXTERNO_NO_ENCONTRADO, null,
                () -> servicio.modificarSistema(99, "Admisión", TipoSistemaExterno.HCE, "https://x.example"));
    }

    // ---- Estado y prueba de conexión ----

    @Test
    @DisplayName("CP-CU20-140: desactivar y reactivar el sistema 2 → conserva el resultado y la fecha de la última prueba")
    void cp140CambiarElEstadoConservaLaPrueba() {
        SistemaExterno desactivado = servicio.cambiarEstado(2, false);
        SistemaExterno enBd = dao.buscar(2).orElseThrow();

        assertFalse(enBd.activo());
        assertEquals(EstadoConexion.CORRECTA, enBd.estadoConexion());
        assertEquals(PRUEBA_ADMISION, enBd.ultimaPrueba());
        assertEquals(enBd, desactivado);

        servicio.cambiarEstado(2, true);
        enBd = dao.buscar(2).orElseThrow();

        assertTrue(enBd.activo());
        assertEquals(EstadoConexion.CORRECTA, enBd.estadoConexion());
        assertEquals(PRUEBA_ADMISION, enBd.ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-141: desactivar, probar, activar y probar → SISTEMA_EXTERNO_INACTIVO y después CORRECTA")
    void cp141ProbarSoloCuandoEstaActivo() {
        servicio.cambiarEstado(1, false);
        error(CodigoError.SISTEMA_EXTERNO_INACTIVO, null, () -> servicio.probarConexion(1));
        assertEquals(EstadoConexion.SIN_PROBAR, dao.buscar(1).orElseThrow().estadoConexion());

        servicio.cambiarEstado(1, true);

        assertTrue(servicio.probarConexion(1).correcta());
        assertEquals(EstadoConexion.CORRECTA, dao.buscar(1).orElseThrow().estadoConexion());
    }

    @Test
    @DisplayName("CP-CU20-142: reloj a las 23:59:59.999 → la fecha de la prueba es 23:59 (trunca, no redondea)")
    void cp142FechaTruncadaAlFinalDelMinuto() {
        IntegracionService s = new IntegracionService(dao, RegistroAdaptadores.conSimulados(),
                reloj(23, 59, 59, 999_000_000));

        PruebaConexion p = s.probarConexion(1);

        assertEquals(LocalDateTime.of(2026, 12, 14, 23, 59), p.sistema().ultimaPrueba());
        assertEquals(LocalDateTime.of(2026, 12, 14, 23, 59), dao.buscar(1).orElseThrow().ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-143: reloj a las 00:00:00 → la fecha de la prueba es 00:00 exacta")
    void cp143FechaEnLaMedianoche() {
        IntegracionService s = new IntegracionService(dao, RegistroAdaptadores.conSimulados(), reloj(0, 0, 0, 0));

        s.probarConexion(1);

        assertEquals(LocalDateTime.of(2026, 12, 14, 0, 0), dao.buscar(1).orElseThrow().ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-144: dos pruebas seguidas, primero falla y luego responde → la última sustituye resultado y fecha")
    void cp144LaUltimaPruebaSustituyeALaAnterior() {
        IntegracionService primera = servicioCon(reloj(10, 0, 0, 0),
                adaptador(TipoSistemaExterno.HCE, d -> new RespuestaAdaptador(false, "caído")));
        IntegracionService segunda = servicioCon(reloj(10, 30, 0, 0),
                adaptador(TipoSistemaExterno.HCE, d -> new RespuestaAdaptador(true, "ok")));

        primera.probarConexion(1);
        assertEquals(EstadoConexion.FALLIDA, dao.buscar(1).orElseThrow().estadoConexion());
        segunda.probarConexion(1);

        SistemaExterno s = dao.buscar(1).orElseThrow();
        assertEquals(EstadoConexion.CORRECTA, s.estadoConexion());
        assertEquals(LocalDateTime.of(2026, 12, 14, 10, 30), s.ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-145: probar el sistema 1 no cambia su nombre, tipo, dirección ni activo en la base de datos")
    void cp145ProbarSoloCambiaLaPrueba() {
        SistemaExterno antes = dao.buscar(1).orElseThrow();

        servicio.probarConexion(1);

        SistemaExterno despues = dao.buscar(1).orElseThrow();
        assertEquals(antes.nombre(), despues.nombre());
        assertEquals(antes.tipo(), despues.tipo());
        assertEquals(antes.direccion(), despues.direccion());
        assertEquals(antes.activo(), despues.activo());
        assertEquals(AHORA, despues.ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-146: adaptador que devuelve el detalle nulo → CORRECTA guardada y sin excepción")
    void cp146DetalleNulo() {
        IntegracionService s = servicioCon(RELOJ,
                adaptador(TipoSistemaExterno.HCE, d -> new RespuestaAdaptador(true, null)));

        PruebaConexion p = s.probarConexion(1);

        assertTrue(p.correcta());
        assertEquals(EstadoConexion.CORRECTA, dao.buscar(1).orElseThrow().estadoConexion());
    }

    @Test
    @DisplayName("CP-CU20-147: adaptador que lanza una RuntimeException sin mensaje → FALLIDA guardada y mensaje no nulo")
    void cp147ExcepcionSinMensaje() {
        IntegracionService s = servicioCon(RELOJ, adaptador(TipoSistemaExterno.HCE, d -> {
            throw new RuntimeException();
        }));

        PruebaConexion p = s.probarConexion(1);

        assertFalse(p.correcta());
        assertNotNull(p.mensaje());
        assertEquals(EstadoConexion.FALLIDA, dao.buscar(1).orElseThrow().estadoConexion());
    }

    @Test
    @DisplayName("CP-CU20-148: dirección guardada sin esquema («hce.example») → FALLIDA, sin excepción hacia el cliente")
    void cp148DireccionGuardadaSinEsquema() {
        dao.actualizar(1, "Historia clínica", TipoSistemaExterno.HCE, "hce.example", false);

        PruebaConexion p = servicio.probarConexion(1);

        assertFalse(p.correcta());
        assertEquals(EstadoConexion.FALLIDA, dao.buscar(1).orElseThrow().estadoConexion());
        assertEquals(AHORA, dao.buscar(1).orElseThrow().ultimaPrueba());
    }

    @Test
    @DisplayName("CP-CU20-149: los 4 sistemas de 02_datos.sql cumplen las reglas; los 3 activos responden y «PACS antiguo» da INACTIVO y, al activarlo, FALLIDA")
    void cp149DatosDeEjemploDelScript() {
        FabricaConexiones real = FabricaConexiones.jdbc("jdbc:h2:mem:cu20datos;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(real, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(real, "/sql/02_datos.sql");
        IntegracionService s = new IntegracionService(new IntegracionDAO(real), RegistroAdaptadores.conSimulados(),
                RELOJ);

        List<SistemaExterno> sistemas = s.listarSistemas();

        assertEquals(4, sistemas.size());
        Set<String> nombres = new HashSet<>();
        for (SistemaExterno x : sistemas) {
            assertEquals(java.util.Optional.empty(),
                    ValidadorSistemaExterno.validarDatos(x.nombre(), x.tipo(), x.direccion()), x.nombre());
            assertTrue(nombres.add(x.nombre().toLowerCase()), "nombre repetido: " + x.nombre());
        }
        for (SistemaExterno x : sistemas) {
            if (x.activo()) {
                assertTrue(s.probarConexion(x.id()).correcta(), x.nombre());
            }
        }
        SistemaExterno antiguo = sistemas.stream().filter(x -> !x.activo()).findFirst().orElseThrow();
        assertEquals("PACS antiguo", antiguo.nombre());
        error(CodigoError.SISTEMA_EXTERNO_INACTIVO, null, () -> s.probarConexion(antiguo.id()));
        s.cambiarEstado(antiguo.id(), true);
        assertFalse(s.probarConexion(antiguo.id()).correcta());
    }
}
