package es.uclm.esi.iso2.servidor.configuracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Reglas de CU17 (DEC-147 a DEC-151) con una base de datos H2 con el mismo esquema que MySQL. */
class ConfiguracionServiceTest {

    private ConfiguracionService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ConfiguracionService(new ConfiguracionDAO(BaseDatosConfiguracion.nueva()));
    }

    private static TramoHorario t(int h1, int m1, int h2, int m2) {
        return new TramoHorario(LocalTime.of(h1, m1), LocalTime.of(h2, m2));
    }

    private void assertError(CodigoError codigo, String campo, Runnable operacion) {
        ConfiguracionException e = assertThrows(ConfiguracionException.class, operacion::run);
        assertEquals(codigo, e.codigo());
        assertEquals(campo, e.detalle());
    }

    private TipoPrueba tipo(int id) {
        return servicio.listarTiposPrueba().stream().filter(t -> t.id() == id).findFirst().orElseThrow();
    }

    private List<TramoSemanal> horarioDe(int dia) {
        return servicio.obtenerHorario().stream().filter(t -> t.dia() == dia).toList();
    }

    // ---- Tipos de prueba: listar ----

    @Test
    @DisplayName("Listar: devuelve todos los tipos, también el desactivado, ordenados por nombre")
    void listar() {
        List<TipoPrueba> tipos = servicio.listarTiposPrueba();
        assertEquals(List.of("Ecografía abdominal", "Gammagrafía", "Radiografía de tórax", "TAC craneal"),
                tipos.stream().map(TipoPrueba::nombre).toList());
        assertFalse(tipo(4).activo());
        assertEquals("Ayuno de 6 horas", tipo(2).preparacion());
        assertEquals("", tipo(1).preparacion());
        assertTrue(tipo(3).requiereContraste());
        assertTrue(tipo(3).requiereConsentimiento());
    }

    // ---- Tipos de prueba: crear ----

    @Test
    @DisplayName("Crear: guarda el tipo activo, sin espacios sobrantes, y aparece en el listado")
    void crear() {
        TipoPrueba creado = servicio.crearTipoPrueba("  Mamografía  ", 20, "  Sin desodorante  ", false, true);
        assertTrue(creado.id() > 4);
        assertEquals("Mamografía", creado.nombre());
        assertEquals(20, creado.duracionMinutos());
        assertEquals("Sin desodorante", creado.preparacion());
        assertFalse(creado.requiereContraste());
        assertTrue(creado.requiereConsentimiento());
        assertTrue(creado.activo());
        assertEquals(creado, tipo(creado.id()));
        assertEquals(5, servicio.listarTiposPrueba().size());
    }

    @Test
    @DisplayName("Crear: la preparación es opcional")
    void crearSinPreparacion() {
        TipoPrueba sinNada = servicio.crearTipoPrueba("Mamografía", 20, null, false, false);
        TipoPrueba enBlanco = servicio.crearTipoPrueba("Densitometría", 20, "   ", false, false);
        assertEquals("", sinNada.preparacion());
        assertEquals("", enBlanco.preparacion());
        assertEquals("", tipo(enBlanco.id()).preparacion());
    }

    @Test
    @DisplayName("Crear: los límites de nombre, duración y preparación se aceptan")
    void crearEnLosLimites() {
        servicio.crearTipoPrueba("a".repeat(100), 5, "x".repeat(500), false, false);
        servicio.crearTipoPrueba("b".repeat(100), 480, null, false, false);
        assertEquals(6, servicio.listarTiposPrueba().size());
    }

    @Test
    @DisplayName("Crear: los datos mal escritos dan error de campo y no se guarda nada")
    void crearConDatosMalos() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.crearTipoPrueba(null, 20, "", false, false));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.crearTipoPrueba("  ", 20, "", false, false));
        assertError(CodigoError.CAMPO_NO_VALIDO, "nombre",
                () -> servicio.crearTipoPrueba("a".repeat(101), 20, "", false, false));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "duracionMinutos",
                () -> servicio.crearTipoPrueba("Mamografía", null, "", false, false));
        for (int mala : new int[] {-5, 0, 4, 7, 481, 1000}) {
            assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos",
                    () -> servicio.crearTipoPrueba("Mamografía", mala, "", false, false));
        }
        assertError(CodigoError.CAMPO_NO_VALIDO, "preparacion",
                () -> servicio.crearTipoPrueba("Mamografía", 20, "x".repeat(501), false, false));
        assertEquals(4, servicio.listarTiposPrueba().size());
    }

    @Test
    @DisplayName("Crear: el orden de validación es nombre, duración, preparación y, por último, el nombre repetido")
    void crearOrdenDeValidacion() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.crearTipoPrueba("", 7, "x".repeat(501), false, false));
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos",
                () -> servicio.crearTipoPrueba("TAC craneal", 7, "x".repeat(501), false, false));
        assertError(CodigoError.CAMPO_NO_VALIDO, "preparacion",
                () -> servicio.crearTipoPrueba("TAC craneal", 20, "x".repeat(501), false, false));
    }

    @Test
    @DisplayName("Crear: un nombre repetido da TIPO_PRUEBA_DUPLICADO sin distinguir mayúsculas ni espacios, y no guarda")
    void crearDuplicado() {
        for (String repetido : new String[] {"TAC craneal", "tac craneal", "TAC CRANEAL", "  TAC craneal ", "Gammagrafía"}) {
            assertError(CodigoError.TIPO_PRUEBA_DUPLICADO, null,
                    () -> servicio.crearTipoPrueba(repetido, 20, "", false, false));
        }
        assertEquals(4, servicio.listarTiposPrueba().size());
    }

    // ---- Tipos de prueba: modificar ----

    @Test
    @DisplayName("Modificar: cambia los datos y conserva si está activo o no")
    void modificar() {
        TipoPrueba modificado = servicio.modificarTipoPrueba(2, " Ecografía de abdomen ", 45, " Ayuno de 8 horas ", true, true);
        assertEquals(new TipoPrueba(2, "Ecografía de abdomen", 45, "Ayuno de 8 horas", true, true, true), modificado);
        assertEquals(modificado, tipo(2));
        TipoPrueba inactivo = servicio.modificarTipoPrueba(4, "Gammagrafía ósea", 60, null, false, false);
        assertFalse(inactivo.activo());
        assertEquals("", inactivo.preparacion());
        assertEquals(inactivo, tipo(4));
    }

    @Test
    @DisplayName("Modificar: dejar el mismo nombre, o cambiar solo las mayúsculas del propio, no es un duplicado")
    void modificarConsigoMismo() {
        assertEquals(60, servicio.modificarTipoPrueba(3, "TAC craneal", 60, "Retirar objetos metálicos", true, true)
                .duracionMinutos());
        assertEquals("tac CRANEAL", servicio.modificarTipoPrueba(3, "tac CRANEAL", 60, "", true, true).nombre());
        assertEquals("tac CRANEAL", tipo(3).nombre());
    }

    @Test
    @DisplayName("Modificar: el nombre de otro tipo da TIPO_PRUEBA_DUPLICADO y no cambia nada")
    void modificarDuplicado() {
        TipoPrueba antes = tipo(2);
        assertError(CodigoError.TIPO_PRUEBA_DUPLICADO, null,
                () -> servicio.modificarTipoPrueba(2, "radiografía de tórax", 45, "", true, true));
        assertEquals(antes, tipo(2));
    }

    @Test
    @DisplayName("Modificar: sin identificador es obligatorio, y uno que no existe da TIPO_PRUEBA_NO_ENCONTRADO")
    void modificarIdentificador() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba",
                () -> servicio.modificarTipoPrueba(null, "Rx", 15, "", false, false));
        assertError(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null,
                () -> servicio.modificarTipoPrueba(99, "Rx", 15, "", false, false));
        assertError(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null,
                () -> servicio.modificarTipoPrueba(-1, "Rx", 15, "", false, false));
    }

    @Test
    @DisplayName("Modificar: un dato mal escrito se avisa antes que un tipo que no existe")
    void modificarOrdenDeValidacion() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "nombre", () -> servicio.modificarTipoPrueba(99, "", 15, "", false, false));
        assertError(CodigoError.CAMPO_NO_VALIDO, "duracionMinutos",
                () -> servicio.modificarTipoPrueba(99, "Rx", 14, "", false, false));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba",
                () -> servicio.modificarTipoPrueba(null, "", 14, "", false, false));
    }

    // ---- Tipos de prueba: activar y desactivar ----

    @Test
    @DisplayName("Estado: se desactiva y se vuelve a activar un tipo, sin cambiar sus datos")
    void cambiarEstado() {
        TipoPrueba antes = tipo(3);
        TipoPrueba desactivado = servicio.cambiarEstadoTipoPrueba(3, false);
        assertFalse(desactivado.activo());
        assertEquals(new TipoPrueba(3, antes.nombre(), antes.duracionMinutos(), antes.preparacion(),
                antes.requiereContraste(), antes.requiereConsentimiento(), false), desactivado);
        assertFalse(tipo(3).activo());
        assertEquals(antes, servicio.cambiarEstadoTipoPrueba(3, true));
        assertEquals(antes, tipo(3));
    }

    @Test
    @DisplayName("Estado: pedir el estado que ya tiene no es un error y lo deja como estaba")
    void cambiarEstadoIdempotente() {
        TipoPrueba activo = tipo(1);
        assertEquals(activo, servicio.cambiarEstadoTipoPrueba(1, true));
        TipoPrueba inactivo = tipo(4);
        assertEquals(inactivo, servicio.cambiarEstadoTipoPrueba(4, false));
        assertEquals(inactivo, tipo(4));
    }

    @Test
    @DisplayName("Estado: sin identificador es obligatorio y uno que no existe da TIPO_PRUEBA_NO_ENCONTRADO")
    void cambiarEstadoIdentificador() {
        assertError(CodigoError.CAMPO_OBLIGATORIO, "idTipoPrueba", () -> servicio.cambiarEstadoTipoPrueba(null, true));
        assertError(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, null, () -> servicio.cambiarEstadoTipoPrueba(99, true));
    }

    // ---- Horario ----

    @Test
    @DisplayName("Horario: se obtiene completo y ordenado; sábado y domingo no tienen tramos")
    void obtenerHorario() {
        List<TramoSemanal> horario = servicio.obtenerHorario();
        assertEquals(5, horario.size());
        for (int i = 0; i < 5; i++) {
            assertEquals(new TramoSemanal(i + 1, LocalTime.of(8, 0), LocalTime.of(20, 0)), horario.get(i));
        }
        assertTrue(horarioDe(6).isEmpty());
        assertTrue(horarioDe(7).isEmpty());
    }

    @Test
    @DisplayName("Horario: guardar un día lo sustituye entero y deja los demás como estaban")
    void guardarSustituye() {
        List<TramoSemanal> resultado = servicio.guardarHorarioDia(1, List.of(t(16, 0, 20, 0), t(8, 0, 14, 0)));
        assertEquals(List.of(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(14, 0)),
                new TramoSemanal(1, LocalTime.of(16, 0), LocalTime.of(20, 0))), horarioDe(1));
        assertEquals(servicio.obtenerHorario(), resultado);
        assertEquals(6, resultado.size());
        for (int dia = 2; dia <= 5; dia++) {
            assertEquals(List.of(new TramoSemanal(dia, LocalTime.of(8, 0), LocalTime.of(20, 0))), horarioDe(dia));
        }
    }

    @Test
    @DisplayName("Horario: un día sin tramos queda cerrado")
    void guardarCierraElDia() {
        List<TramoSemanal> resultado = servicio.guardarHorarioDia(2, List.of());
        assertTrue(horarioDe(2).isEmpty());
        assertEquals(4, resultado.size());
    }

    @Test
    @DisplayName("Horario: se puede abrir un día que estaba cerrado")
    void guardarAbreElDia() {
        servicio.guardarHorarioDia(6, List.of(t(9, 0, 13, 30)));
        assertEquals(List.of(new TramoSemanal(6, LocalTime.of(9, 0), LocalTime.of(13, 30))), horarioDe(6));
    }

    @Test
    @DisplayName("Horario: guardar dos veces lo mismo deja el mismo horario")
    void guardarEsRepetible() {
        servicio.guardarHorarioDia(3, List.of(t(8, 0, 12, 0), t(13, 0, 18, 0)));
        List<TramoSemanal> primero = servicio.obtenerHorario();
        assertEquals(primero, servicio.guardarHorarioDia(3, List.of(t(8, 0, 12, 0), t(13, 0, 18, 0))));
    }

    @Test
    @DisplayName("Horario: dos tramos que se tocan se guardan")
    void guardarTramosQueSeTocan() {
        servicio.guardarHorarioDia(4, List.of(t(8, 0, 14, 0), t(14, 0, 20, 0)));
        assertEquals(2, horarioDe(4).size());
    }

    @Test
    @DisplayName("Horario: tramos solapados dan HORARIO_SOLAPADO y el día no cambia")
    void guardarSolapado() {
        List<TramoSemanal> antes = servicio.obtenerHorario();
        assertError(CodigoError.HORARIO_SOLAPADO, "tramos",
                () -> servicio.guardarHorarioDia(1, List.of(t(8, 0, 14, 0), t(13, 55, 20, 0))));
        assertError(CodigoError.HORARIO_SOLAPADO, "tramos",
                () -> servicio.guardarHorarioDia(1, List.of(t(8, 0, 10, 0), t(8, 0, 12, 0))));
        assertEquals(antes, servicio.obtenerHorario());
    }

    @Test
    @DisplayName("Horario: día y tramos mal escritos dan error de campo y no cambian nada")
    void guardarConDatosMalos() {
        List<TramoSemanal> antes = servicio.obtenerHorario();
        assertError(CodigoError.CAMPO_OBLIGATORIO, "dia", () -> servicio.guardarHorarioDia(null, List.of()));
        assertError(CodigoError.CAMPO_NO_VALIDO, "dia", () -> servicio.guardarHorarioDia(0, List.of()));
        assertError(CodigoError.CAMPO_NO_VALIDO, "dia", () -> servicio.guardarHorarioDia(8, List.of()));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "tramos", () -> servicio.guardarHorarioDia(1, null));
        assertError(CodigoError.CAMPO_NO_VALIDO, "tramos", () -> servicio.guardarHorarioDia(1, List.of(t(12, 0, 8, 0))));
        assertError(CodigoError.CAMPO_NO_VALIDO, "tramos", () -> servicio.guardarHorarioDia(1, List.of(t(8, 3, 12, 0))));
        assertError(CodigoError.CAMPO_NO_VALIDO, "tramos", () -> servicio.guardarHorarioDia(1,
                List.of(t(6, 0, 7, 0), t(8, 0, 9, 0), t(10, 0, 11, 0), t(12, 0, 13, 0), t(14, 0, 15, 0))));
        assertError(CodigoError.CAMPO_OBLIGATORIO, "tramos",
                () -> servicio.guardarHorarioDia(1, List.of(new TramoHorario(null, LocalTime.of(9, 0)))));
        assertEquals(antes, servicio.obtenerHorario());
    }

    @Test
    @DisplayName("Horario: se valida primero el día y después los tramos")
    void guardarOrdenDeValidacion() {
        assertError(CodigoError.CAMPO_NO_VALIDO, "dia", () -> servicio.guardarHorarioDia(9, List.of(t(12, 0, 8, 0))));
    }
}
