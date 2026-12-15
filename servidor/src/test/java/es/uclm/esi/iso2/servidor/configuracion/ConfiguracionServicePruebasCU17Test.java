package es.uclm.esi.iso2.servidor.configuracion;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;
import es.uclm.esi.iso2.servidor.solicitudes.CatalogoPruebasDAO;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas de CU17 «Configurar parámetros del sistema» (DEC-052), hechas por Álvaro sobre el
 * código de Alberto. Casos CP-CU17-01 a CP-CU17-43 del plan aprobado: el servicio y el DAO con una base
 * de datos H2 (la de {@link BaseDatosConfiguracion}): tipos 1 «Radiografía de tórax», 2 «Ecografía
 * abdominal», 3 «TAC craneal» y 4 «Gammagrafía» (desactivado); horario de lunes a viernes de 08:00 a
 * 20:00.
 */
class ConfiguracionServicePruebasCU17Test {

    private FabricaConexiones conexiones;
    private ConfiguracionDAO dao;
    private IConfiguracionService servicio;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosConfiguracion.nueva();
        dao = new ConfiguracionDAO(conexiones);
        servicio = new ConfiguracionService(dao);
    }

    // ---- Auxiliares ----

    private static void assertError(CodigoError codigo, String campo, Executable operacion) {
        ConfiguracionException e = assertThrows(ConfiguracionException.class, operacion);
        assertEquals(codigo, e.codigo(), "código");
        assertEquals(campo, e.detalle(), "campo");
    }

    private static String texto(int longitud) {
        return "a".repeat(longitud);
    }

    private static TramoHorario tramo(String apertura, String cierre) {
        return new TramoHorario(LocalTime.parse(apertura), LocalTime.parse(cierre));
    }

    private TipoPrueba tipo(int id) {
        return dao.buscarTipo(id).orElseThrow();
    }

    private List<TramoHorario> tramosDel(int dia) {
        return servicio.obtenerHorario().stream().filter(t -> t.dia() == dia).map(TramoSemanal::tramo).toList();
    }

    private static final List<TramoHorario> JORNADA = List.of(tramo("08:00", "20:00"));

    // ---- Crear un tipo de prueba ----

    @Test
    @DisplayName("CP-CU17-01: crear un tipo con datos normales → queda activo y aparece en el listado")
    void cp01CrearValido() {
        TipoPrueba creado = servicio.crearTipoPrueba("Densitometría ósea", 20, "Sin calcio 24 h", false, true);

        assertAll(
                () -> assertTrue(creado.id() > 4, "id nuevo"),
                () -> assertEquals("Densitometría ósea", creado.nombre()),
                () -> assertEquals(20, creado.duracionMinutos()),
                () -> assertEquals("Sin calcio 24 h", creado.preparacion()),
                () -> assertFalse(creado.requiereContraste()),
                () -> assertTrue(creado.requiereConsentimiento()),
                () -> assertTrue(creado.activo(), "activo al crearlo"),
                () -> assertEquals(creado, tipo(creado.id())),
                () -> assertTrue(servicio.listarTiposPrueba().contains(creado)));
    }

    @Test
    @DisplayName("CP-CU17-02: límites mínimos (nombre de 1 carácter, 5 minutos, sin preparación) → se crea")
    void cp02LimitesMinimos() {
        TipoPrueba creado = servicio.crearTipoPrueba("X", 5, "", false, false);

        assertEquals(new TipoPrueba(creado.id(), "X", 5, "", false, false, true), tipo(creado.id()));
    }

    @Test
    @DisplayName("CP-CU17-03: límites máximos (nombre de 100, 480 minutos, preparación de 500) → se crea")
    void cp03LimitesMaximos() {
        TipoPrueba creado = servicio.crearTipoPrueba(texto(100), 480, "p".repeat(500), true, true);

        TipoPrueba guardado = tipo(creado.id());
        assertAll(
                () -> assertEquals(100, guardado.nombre().length()),
                () -> assertEquals(480, guardado.duracionMinutos()),
                () -> assertEquals(500, guardado.preparacion().length()));
    }

    @Test
    @DisplayName("CP-CU17-04: 100 y 500 caracteres con espacios en los extremos → se crea sin esos espacios")
    void cp04EspaciosEnLosExtremos() {
        TipoPrueba creado = servicio.crearTipoPrueba("  " + texto(100) + "  ", 30, "  " + "p".repeat(500) + "  ",
                false, false);

        assertAll(
                () -> assertEquals(texto(100), tipo(creado.id()).nombre()),
                () -> assertEquals("p".repeat(500), tipo(creado.id()).preparacion()));
    }

    @Test
    @DisplayName("CP-CU17-05: nombre nulo → CAMPO_OBLIGATORIO;nombre y no se guarda nada")
    void cp05NombreNulo() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.crearTipoPrueba(null, 20, "", false, false));
        assertEquals(4, servicio.listarTiposPrueba().size());
    }

    @Test
    @DisplayName("CP-CU17-06: nombre con solo espacios → CAMPO_OBLIGATORIO;nombre")
    void cp06NombreEnBlanco() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.crearTipoPrueba("   ", 20, "", false, false));
    }

    @Test
    @DisplayName("CP-CU17-07: nombre de 101 caracteres → CAMPO_NO_VALIDO;nombre")
    void cp07NombreDemasiadoLargo() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "nombre",
                () -> servicio.crearTipoPrueba(texto(101), 20, "", false, false));
    }

    @Test
    @DisplayName("CP-CU17-08: duración nula → CAMPO_OBLIGATORIO;duracionMinutos")
    void cp08DuracionNula() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "duracionMinutos",
                () -> servicio.crearTipoPrueba("Densitometría", null, "", false, false));
    }

    @ParameterizedTest(name = "CP-CU17-09: duración {0} → CAMPO_NO_VALIDO;duracionMinutos")
    @ValueSource(ints = {0, 4, 481, 485, 7, -5})
    @DisplayName("CP-CU17-09: duraciones fuera de 5..480 o que no son múltiplo de 5 → CAMPO_NO_VALIDO")
    void cp09DuracionNoValida(int minutos) {
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos",
                () -> servicio.crearTipoPrueba("Densitometría", minutos, "", false, false));
        assertEquals(4, servicio.listarTiposPrueba().size());
    }

    @Test
    @DisplayName("CP-CU17-10: preparación de 501 caracteres → CAMPO_NO_VALIDO;preparacion")
    void cp10PreparacionDemasiadoLarga() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "preparacion",
                () -> servicio.crearTipoPrueba("Densitometría", 20, "p".repeat(501), false, false));
    }

    @Test
    @DisplayName("CP-CU17-11: nombre de otro tipo con otras mayúsculas y espacios → TIPO_PRUEBA_DUPLICADO (FA-02)")
    void cp11NombreDuplicado() {
        assertError(CodigoError.TIPO_PRUEBA_DUPLICADO, null,
                () -> servicio.crearTipoPrueba("  ecografía ABDOMINAL ", 20, "", false, false));
        assertEquals(4, servicio.listarTiposPrueba().size());
    }

    @Test
    @DisplayName("CP-CU17-12: nombre de un tipo desactivado → TIPO_PRUEBA_DUPLICADO")
    void cp12NombreDeTipoDesactivado() {
        assertError(CodigoError.TIPO_PRUEBA_DUPLICADO, null,
                () -> servicio.crearTipoPrueba("GAMMAGRAFÍA", 20, "", false, false));
    }

    @Test
    @DisplayName("CP-CU17-13: nombre repetido y duración mal escrita → primero el campo (RN-10)")
    void cp13OrdenDeValidacionAlCrear() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos",
                () -> servicio.crearTipoPrueba("TAC craneal", 3, "", false, false));
    }

    @Test
    @DisplayName("CP-CU17-14: alta simultánea que se salta la comprobación previa → la restricción UNIQUE da TIPO_PRUEBA_DUPLICADO (FA-06)")
    void cp14AltaSimultanea() {
        assertError(CodigoError.TIPO_PRUEBA_DUPLICADO, null,
                () -> dao.insertarTipo("TAC craneal", 30, "", false, false));
        assertEquals(4, servicio.listarTiposPrueba().size());
    }

    // ---- Modificar un tipo de prueba ----

    @Test
    @DisplayName("CP-CU17-15: modificar un tipo activo → cambian sus datos y sigue activo")
    void cp15ModificarActivo() {
        TipoPrueba modificado = servicio.modificarTipoPrueba(3, "TAC craneal con contraste", 45, "Ayuno 4 h", false, true);

        TipoPrueba esperado = new TipoPrueba(3, "TAC craneal con contraste", 45, "Ayuno 4 h", false, true, true);
        assertEquals(esperado, modificado);
        assertEquals(esperado, tipo(3));
    }

    @Test
    @DisplayName("CP-CU17-16: modificar un tipo desactivado → cambian sus datos y sigue desactivado (RN-06)")
    void cp16ModificarDesactivado() {
        servicio.modificarTipoPrueba(4, "Gammagrafía ósea", 60, "", false, true);

        assertEquals(new TipoPrueba(4, "Gammagrafía ósea", 60, "", false, true, false), tipo(4));
    }

    @Test
    @DisplayName("CP-CU17-17: el propio nombre con otras mayúsculas → no es un duplicado")
    void cp17PropioNombre() {
        servicio.modificarTipoPrueba(3, "tac CRANEAL", 30, "Retirar objetos metálicos", true, true);

        assertEquals("tac CRANEAL", tipo(3).nombre());
    }

    @Test
    @DisplayName("CP-CU17-18: el nombre de otro tipo → TIPO_PRUEBA_DUPLICADO y el tipo no cambia")
    void cp18ModificarConNombreDeOtro() {
        TipoPrueba antes = tipo(3);

        assertError(CodigoError.TIPO_PRUEBA_DUPLICADO, null,
                () -> servicio.modificarTipoPrueba(3, "Radiografía de tórax", 30, "", false, false));
        assertEquals(antes, tipo(3));
    }

    @Test
    @DisplayName("CP-CU17-19: modificar sin identificador → CAMPO_OBLIGATORIO;idTipoPrueba")
    void cp19ModificarSinId() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba",
                () -> servicio.modificarTipoPrueba(null, "Nuevo", 20, "", false, false));
    }

    @Test
    @DisplayName("CP-CU17-20: modificar un tipo que no existe → TIPO_PRUEBA_NO_ENCONTRADO (FA-03)")
    void cp20ModificarInexistente() {
        assertError(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null,
                () -> servicio.modificarTipoPrueba(99, "Nuevo", 20, "", false, false));
    }

    @Test
    @DisplayName("CP-CU17-21: tipo inexistente y duración mal escrita → primero el campo (RN-10)")
    void cp21OrdenDeValidacionAlModificar() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos",
                () -> servicio.modificarTipoPrueba(99, "Nuevo", 3, "", false, false));
    }

    @Test
    @DisplayName("CP-CU17-22: modificar con el nombre vacío → CAMPO_OBLIGATORIO;nombre y no cambia nada")
    void cp22ModificarNombreVacio() {
        TipoPrueba antes = tipo(2);

        assertError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.modificarTipoPrueba(2, "", 30, "", false, false));
        assertEquals(antes, tipo(2));
    }

    // ---- Activar y desactivar ----

    @Test
    @DisplayName("CP-CU17-23: desactivar un tipo → CU06 deja de ofrecerlo; activarlo → lo vuelve a ofrecer (CA-07)")
    void cp23DesactivarYActivar() {
        CatalogoPruebasDAO catalogoCu06 = new CatalogoPruebasDAO(conexiones);
        TipoPrueba antes = tipo(1);
        assertTrue(catalogoCu06.listarActivos().stream().anyMatch(t -> t.id() == 1), "CU06 lo ofrece al principio");

        TipoPrueba desactivado = servicio.cambiarEstadoTipoPrueba(1, false);

        assertAll(
                () -> assertFalse(desactivado.activo()),
                () -> assertEquals(antes.nombre(), tipo(1).nombre(), "los datos no cambian"),
                () -> assertEquals(antes.duracionMinutos(), tipo(1).duracionMinutos()),
                () -> assertFalse(catalogoCu06.listarActivos().stream().anyMatch(t -> t.id() == 1), "CU06 ya no lo ofrece"));

        assertTrue(servicio.cambiarEstadoTipoPrueba(1, true).activo());
        assertTrue(catalogoCu06.listarActivos().stream().anyMatch(t -> t.id() == 1), "CU06 lo vuelve a ofrecer");
        assertEquals(antes, tipo(1));
    }

    @Test
    @DisplayName("CP-CU17-24: desactivar un tipo que ya está desactivado → no es un error y no cambia (FA-05)")
    void cp24MismoEstado() {
        TipoPrueba antes = tipo(4);

        assertEquals(antes, servicio.cambiarEstadoTipoPrueba(4, false));
        assertEquals(antes, tipo(4));
    }

    @Test
    @DisplayName("CP-CU17-25: cambiar el estado sin id o con un id que no existe → CAMPO_OBLIGATORIO / TIPO_PRUEBA_NO_ENCONTRADO")
    void cp25EstadoIdNoValido() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba", () -> servicio.cambiarEstadoTipoPrueba(null, false));
        assertError(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null, () -> servicio.cambiarEstadoTipoPrueba(99, false));
    }

    // ---- Listar ----

    @Test
    @DisplayName("CP-CU17-26: listar → los 4 tipos, también el desactivado, ordenados por nombre (CA-01)")
    void cp26Listar() {
        List<String> nombres = servicio.listarTiposPrueba().stream().map(TipoPrueba::nombre).toList();

        assertEquals(List.of("Ecografía abdominal", "Gammagrafía", "Radiografía de tórax", "TAC craneal"), nombres);
    }

    @Test
    @DisplayName("CP-CU17-27: listar sin ningún tipo configurado → lista vacía (FA-07)")
    void cp27ListarSinTipos() {
        FabricaConexiones vacia = FabricaConexiones.jdbc(
                "jdbc:h2:mem:configuracionVaciaCU17;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(vacia, "/sql/01_esquema.sql");

        assertTrue(new ConfiguracionService(new ConfiguracionDAO(vacia)).listarTiposPrueba().isEmpty());
    }

    // ---- Horario del centro ----

    @Test
    @DisplayName("CP-CU17-28: obtener el horario → 5 tramos de lunes a viernes de 08:00 a 20:00")
    void cp28ObtenerHorario() {
        List<TramoSemanal> esperado = new ArrayList<>();
        for (int dia = 1; dia <= 5; dia++) {
            esperado.add(new TramoSemanal(dia, LocalTime.of(8, 0), LocalTime.of(20, 0)));
        }
        assertEquals(esperado, servicio.obtenerHorario());
    }

    @Test
    @DisplayName("CP-CU17-29: dos tramos que solo se tocan el lunes → se guardan y los demás días no cambian")
    void cp29TramosQueSeTocan() {
        List<TramoHorario> lunes = List.of(tramo("08:00", "14:00"), tramo("14:00", "20:00"));

        servicio.guardarHorarioDia(1, lunes);

        assertEquals(lunes, tramosDel(1));
        for (int dia = 2; dia <= 5; dia++) {
            assertEquals(JORNADA, tramosDel(dia), "día " + dia);
        }
    }

    @Test
    @DisplayName("CP-CU17-30: 4 tramos desordenados el domingo, con 00:00 y 23:55 → se guardan y se devuelven en orden")
    void cp30CuatroTramosEnLosLimites() {
        List<TramoSemanal> horario = servicio.guardarHorarioDia(7, List.of(tramo("23:50", "23:55"),
                tramo("00:00", "00:05"), tramo("12:00", "18:00"), tramo("06:00", "12:00")));

        List<TramoHorario> domingo = horario.stream().filter(t -> t.dia() == 7).map(TramoSemanal::tramo).toList();
        assertEquals(List.of(tramo("00:00", "00:05"), tramo("06:00", "12:00"), tramo("12:00", "18:00"),
                tramo("23:50", "23:55")), domingo);
    }

    @Test
    @DisplayName("CP-CU17-31: guardar el miércoles sin tramos → queda cerrado y los demás igual (FA-09)")
    void cp31CerrarUnDia() {
        servicio.guardarHorarioDia(3, List.of());

        assertTrue(tramosDel(3).isEmpty());
        assertEquals(4, servicio.obtenerHorario().size());
    }

    @Test
    @DisplayName("CP-CU17-32: abrir el sábado, que estaba cerrado")
    void cp32AbrirUnDiaCerrado() {
        servicio.guardarHorarioDia(6, List.of(tramo("09:00", "13:00")));

        assertEquals(List.of(tramo("09:00", "13:00")), tramosDel(6));
    }

    @Test
    @DisplayName("CP-CU17-33: día nulo → CAMPO_OBLIGATORIO;dia")
    void cp33DiaNulo() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "dia", () -> servicio.guardarHorarioDia(null, JORNADA));
    }

    @ParameterizedTest(name = "CP-CU17-34: día {0} → CAMPO_NO_VALIDO;dia")
    @ValueSource(ints = {0, 8})
    @DisplayName("CP-CU17-34: día fuera de 1..7 → CAMPO_NO_VALIDO;dia")
    void cp34DiaFueraDeRango(int dia) {
        assertError(CodigoError.CAMPO_NO_VALIDO, "dia", () -> servicio.guardarHorarioDia(dia, JORNADA));
    }

    @Test
    @DisplayName("CP-CU17-35: lista de tramos nula → CAMPO_OBLIGATORIO;tramos")
    void cp35TramosNulos() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "tramos", () -> servicio.guardarHorarioDia(1, null));
    }

    @Test
    @DisplayName("CP-CU17-36: 5 tramos sin solapes → CAMPO_NO_VALIDO;tramos")
    void cp36CincoTramos() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "tramos", () -> servicio.guardarHorarioDia(1, List.of(
                tramo("08:00", "09:00"), tramo("10:00", "11:00"), tramo("12:00", "13:00"),
                tramo("14:00", "15:00"), tramo("16:00", "17:00"))));
        assertEquals(JORNADA, tramosDel(1));
    }

    @Test
    @DisplayName("CP-CU17-37: tramo sin hora de apertura → CAMPO_OBLIGATORIO;tramos")
    void cp37TramoSinApertura() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "tramos",
                () -> servicio.guardarHorarioDia(1, List.of(new TramoHorario(null, LocalTime.of(14, 0)))));
    }

    @ParameterizedTest(name = "CP-CU17-38: tramo {0}-{1} → CAMPO_NO_VALIDO;tramos")
    @org.junit.jupiter.params.provider.CsvSource({
        "08:03, 14:00",
        "08:00:30, 14:00",
        "14:00, 08:00",
        "08:00, 08:00"
    })
    @DisplayName("CP-CU17-38: tramos mal escritos o con la apertura no anterior al cierre → CAMPO_NO_VALIDO")
    void cp38TramoNoValido(String apertura, String cierre) {
        assertError(CodigoError.CAMPO_NO_VALIDO, "tramos",
                () -> servicio.guardarHorarioDia(1, List.of(tramo(apertura, cierre))));
        assertEquals(JORNADA, tramosDel(1));
    }

    @Test
    @DisplayName("CP-CU17-39: solape parcial escrito desordenado → HORARIO_SOLAPADO;tramos y el día no cambia (FA-04)")
    void cp39SolapeParcial() {
        assertError(CodigoError.HORARIO_SOLAPADO, "tramos",
                () -> servicio.guardarHorarioDia(1, List.of(tramo("14:00", "20:00"), tramo("08:00", "15:00"))));
        assertEquals(JORNADA, tramosDel(1));
    }

    @Test
    @DisplayName("CP-CU17-40: un tramo dentro de otro → HORARIO_SOLAPADO;tramos")
    void cp40TramoContenido() {
        assertError(CodigoError.HORARIO_SOLAPADO, "tramos",
                () -> servicio.guardarHorarioDia(2, List.of(tramo("08:00", "20:00"), tramo("10:00", "12:00"))));
    }

    @Test
    @DisplayName("CP-CU17-41: solape de solo 5 minutos → HORARIO_SOLAPADO;tramos")
    void cp41SolapeMinimo() {
        assertError(CodigoError.HORARIO_SOLAPADO, "tramos",
                () -> servicio.guardarHorarioDia(2, List.of(tramo("08:00", "14:05"), tramo("14:00", "20:00"))));
    }

    @Test
    @DisplayName("CP-CU17-42: si la BD rechaza un tramo a mitad de guardar, el día se queda como estaba (RN-09)")
    void cp42GuardarEsTodoONada() {
        assertThrows(ErrorPersistencia.class,
                () -> dao.reemplazarDia(1, List.of(tramo("09:00", "10:00"), tramo("09:00", "11:00"))));

        assertEquals(JORNADA, tramosDel(1));
    }

    @Test
    @DisplayName("CP-CU17-43: los datos se conservan al «reiniciar» (servicio y DAO nuevos sobre la misma BD)")
    void cp43DatosTrasReiniciar() {
        TipoPrueba creado = servicio.crearTipoPrueba("Densitometría ósea", 20, "", false, false);
        servicio.guardarHorarioDia(6, List.of(tramo("09:00", "13:00")));

        IConfiguracionService reiniciado = new ConfiguracionService(new ConfiguracionDAO(conexiones));

        assertTrue(reiniciado.listarTiposPrueba().contains(creado));
        assertTrue(reiniciado.obtenerHorario().contains(new TramoSemanal(6, LocalTime.of(9, 0), LocalTime.of(13, 0))));
    }
}
