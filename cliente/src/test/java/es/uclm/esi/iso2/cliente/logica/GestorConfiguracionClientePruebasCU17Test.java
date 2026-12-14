package es.uclm.esi.iso2.cliente.logica;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.cliente.servicio.ExcepcionServicioConfiguracion;
import es.uclm.esi.iso2.cliente.servicio.ServicioConfiguracion;
import es.uclm.esi.iso2.cliente.servicio.ServicioConfiguracionEnMemoria;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.TramoHorario;
import es.uclm.esi.iso2.comun.dominio.TramoSemanal;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Pruebas cruzadas de CU17 (DEC-052), casos CP-CU17-54 a CP-CU17-70: el gestor del cliente con el
 * servicio en memoria de Alberto (datos de ejemplo: 6 tipos, «Gammagrafía» desactivada, y horario de
 * lunes a viernes) envuelto en un doble que cuenta las llamadas y puede simular un error del servidor.
 */
class GestorConfiguracionClientePruebasCU17Test {

    /** Doble de prueba: delega en el servicio en memoria, cuenta las llamadas y puede fallar a propósito. */
    private static final class ServicioContador implements ServicioConfiguracion {
        private final ServicioConfiguracion real = ServicioConfiguracionEnMemoria.conDatosDeEjemplo();
        private int llamadas;
        private ExcepcionServicioConfiguracion fallo;
        private boolean sinTipos;

        private void contar() {
            llamadas++;
            if (fallo != null) {
                throw fallo;
            }
        }

        @Override
        public List<TipoPrueba> tiposPrueba() {
            contar();
            return sinTipos ? List.of() : real.tiposPrueba();
        }

        @Override
        public TipoPrueba crearTipo(String nombre, int duracion, String preparacion, boolean contraste,
                boolean consentimiento) {
            contar();
            return real.crearTipo(nombre, duracion, preparacion, contraste, consentimiento);
        }

        @Override
        public TipoPrueba modificarTipo(int id, String nombre, int duracion, String preparacion, boolean contraste,
                boolean consentimiento) {
            contar();
            return real.modificarTipo(id, nombre, duracion, preparacion, contraste, consentimiento);
        }

        @Override
        public TipoPrueba cambiarEstadoTipo(int id, boolean activo) {
            contar();
            return real.cambiarEstadoTipo(id, activo);
        }

        @Override
        public List<TramoSemanal> horario() {
            contar();
            return real.horario();
        }

        @Override
        public List<TramoSemanal> guardarHorarioDia(int dia, List<TramoHorario> tramos) {
            contar();
            return real.guardarHorarioDia(dia, tramos);
        }
    }

    private static final TipoPrueba RADIOGRAFIA =
            new TipoPrueba(1, "Radiografía de tórax", 15, "No requiere preparación", false, false, true);
    private static final TipoPrueba GAMMAGRAFIA = new TipoPrueba(6, "Gammagrafía", 45, "", false, true, false);

    private ServicioContador servicio;
    private GestorConfiguracionCliente gestor;

    @BeforeEach
    void preparar() {
        servicio = new ServicioContador();
        gestor = new GestorConfiguracionCliente(servicio);
    }

    private static TramoHorario tramo(String apertura, String cierre) {
        return new TramoHorario(LocalTime.parse(apertura), LocalTime.parse(cierre));
    }

    // ---- Tipos de prueba ----

    @Test
    @DisplayName("CP-CU17-54: crear con la duración « 30 » y espacios en la preparación → «Tipo de prueba creado.»")
    void cp54CrearValido() {
        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("Densitometría", " 30 ", "  Sin calcio  ", false, true);

        assertAll(
                () -> assertTrue(r.exito()),
                () -> assertEquals(MensajesConfiguracion.TIPO_CREADO, r.mensaje()),
                () -> assertEquals(30, r.valor().duracionMinutos()),
                () -> assertEquals("Sin calcio", r.valor().preparacion()),
                () -> assertTrue(r.valor().activo()));
    }

    @Test
    @DisplayName("CP-CU17-55: duración «treinta» → error en la duración con el formato esperado y sin llamar al servidor")
    void cp55DuracionNoNumerica() {
        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("Densitometría", "treinta", "", false, false);

        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals("duracionMinutos", r.campoConError()),
                () -> assertTrue(r.mensaje().contains("entre 5 y 480, de 5 en 5"), r.mensaje()),
                () -> assertEquals(0, servicio.llamadas));
    }

    @Test
    @DisplayName("CP-CU17-56: duración vacía → «Falta el campo obligatorio «Duración».»")
    void cp56DuracionVacia() {
        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("Densitometría", "", "", false, false);

        assertEquals("Falta el campo obligatorio «Duración».", r.mensaje());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU17-57: nombre vacío y duración «abc» → se avisa primero del nombre (orden del formulario)")
    void cp57OrdenDelFormulario() {
        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("", "abc", "", false, false);

        assertEquals("nombre", r.campoConError());
        assertEquals("Falta el campo obligatorio «Nombre».", r.mensaje());
    }

    @Test
    @DisplayName("CP-CU17-58: nombre de otro tipo con otras mayúsculas → «Ya hay un tipo de prueba con ese nombre.»")
    void cp58NombreDuplicado() {
        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("radiografía DE TÓRAX", "20", "", false, false);

        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals("Ya hay un tipo de prueba con ese nombre.", r.mensaje()),
                () -> assertEquals("nombre", r.campoConError()));
    }

    @Test
    @DisplayName("CP-CU17-59: modificar o cambiar el estado sin elegir un tipo → falta «Tipo de prueba» y no llama al servidor")
    void cp59SinTipoElegido() {
        ResultadoConfiguracion<TipoPrueba> modificar = gestor.modificarTipo(null, "Nuevo", "20", "", false, false);
        ResultadoConfiguracion<TipoPrueba> estado = gestor.cambiarEstado(null, false);

        assertAll(
                () -> assertEquals("Falta el campo obligatorio «Tipo de prueba».", modificar.mensaje()),
                () -> assertEquals("idTipoPrueba", modificar.campoConError()),
                () -> assertEquals("Falta el campo obligatorio «Tipo de prueba».", estado.mensaje()),
                () -> assertEquals(0, servicio.llamadas));
    }

    @Test
    @DisplayName("CP-CU17-60: desactivar un tipo activo y activar uno desactivado → sus mensajes")
    void cp60ActivarYDesactivar() {
        ResultadoConfiguracion<TipoPrueba> desactivar = gestor.cambiarEstado(RADIOGRAFIA, false);
        ResultadoConfiguracion<TipoPrueba> activar = gestor.cambiarEstado(GAMMAGRAFIA, true);

        assertAll(
                () -> assertEquals(MensajesConfiguracion.TIPO_DESACTIVADO, desactivar.mensaje()),
                () -> assertFalse(desactivar.valor().activo()),
                () -> assertEquals(MensajesConfiguracion.TIPO_ACTIVADO, activar.mensaje()),
                () -> assertTrue(activar.valor().activo()));
    }

    @Test
    @DisplayName("CP-CU17-61: el tipo ya no existe → «Ese tipo de prueba ya no existe. Actualiza la lista.» (FA-03)")
    void cp61TipoQueYaNoExiste() {
        TipoPrueba borrado = new TipoPrueba(99, "Antiguo", 20, "", false, false, true);

        ResultadoConfiguracion<TipoPrueba> r = gestor.modificarTipo(borrado, "Antiguo", "20", "", false, false);

        assertEquals("Ese tipo de prueba ya no existe. Actualiza la lista.", r.mensaje());
        assertEquals(null, r.campoConError());
    }

    @Test
    @DisplayName("CP-CU17-62: no hay ningún tipo → éxito con «No hay ningún tipo de prueba configurado.» (FA-07)")
    void cp62SinTipos() {
        servicio.sinTipos = true;

        ResultadoConfiguracion<List<TipoPrueba>> r = gestor.tiposPrueba();

        assertTrue(r.exito());
        assertEquals(MensajesConfiguracion.SIN_TIPOS, r.mensaje());
    }

    @Test
    @DisplayName("CP-CU17-63: sin conexión al crear o al guardar el horario → sinConexion y el mensaje de falta de conexión (FA-08)")
    void cp63SinConexion() {
        servicio.fallo = new ExcepcionServicioConfiguracion(CodigoError.SIN_CONEXION);

        ResultadoConfiguracion<TipoPrueba> crear = gestor.crearTipo("Densitometría", "20", "", false, false);
        ResultadoConfiguracion<List<TramoSemanal>> horario = gestor.guardarHorarioDia(1, "08:00-14:00");

        assertAll(
                () -> assertTrue(crear.sinConexion()),
                () -> assertFalse(crear.exito()),
                () -> assertTrue(crear.mensaje().startsWith("No hay conexión con el servidor"), crear.mensaje()),
                () -> assertTrue(horario.sinConexion()));
    }

    @Test
    @DisplayName("CP-CU17-64: el servidor responde CAMPO_NO_VALIDO;preparacion → se señala «Preparación»")
    void cp64ErrorDeCampoDelServidor() {
        servicio.fallo = new ExcepcionServicioConfiguracion(CodigoError.CAMPO_NO_VALIDO, "preparacion", null);

        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("Densitometría", "20", "algo", false, false);

        assertEquals("preparacion", r.campoConError());
        assertEquals("El campo «Preparación» no es válido: debe ser un texto de hasta 500 caracteres.", r.mensaje());
    }

    // ---- Horario ----

    @Test
    @DisplayName("CP-CU17-65: guardar el horario sin elegir día → «Falta el campo obligatorio «Día».»")
    void cp65SinDia() {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(null, "08:00-14:00");

        assertEquals("Falta el campo obligatorio «Día».", r.mensaje());
        assertEquals(0, servicio.llamadas);
    }

    @Test
    @DisplayName("CP-CU17-66: miércoles «08:00-14:00, 16:00-20:00» → «Horario del miércoles guardado.»")
    void cp66GuardarMiercoles() {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(3, "08:00-14:00, 16:00-20:00");

        assertEquals("Horario del miércoles guardado.", r.mensaje());
        assertEquals(List.of(tramo("08:00", "14:00"), tramo("16:00", "20:00")),
                FormatosConfiguracion.tramosDelDia(r.valor(), 3));
    }

    @ParameterizedTest(name = "CP-CU17-67: sábado con «{0}» → «El sábado queda cerrado.»")
    @ValueSource(strings = {"", "  ", "cerrado", "CERRADO"})
    @DisplayName("CP-CU17-67: vacío o «Cerrado» cierra el día")
    void cp67CerrarDia(String texto) {
        gestor.guardarHorarioDia(6, "09:00-13:00");

        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(6, texto);

        assertEquals("El sábado queda cerrado.", r.mensaje());
        assertTrue(FormatosConfiguracion.tramosDelDia(r.valor(), 6).isEmpty());
    }

    @Test
    @DisplayName("CP-CU17-68: lunes con raya «–» y «;» → se guardan los 2 tramos")
    void cp68RayaYPuntoYComa() {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(1, "08:00–14:00; 16:00-20:00");

        assertTrue(r.exito(), r.mensaje());
        assertEquals(2, FormatosConfiguracion.tramosDelDia(r.valor(), 1).size());
    }

    @ParameterizedTest(name = "CP-CU17-69: «{0}» → error de formato en el horario sin llamar al servidor")
    @ValueSource(strings = {"8:00-14:00", "08:00-14:00,", "08:00 14:00", "08:00-14:00-16:00"})
    @DisplayName("CP-CU17-69: tramos mal escritos → CAMPO_NO_VALIDO en el horario")
    void cp69TramosMalEscritos(String texto) {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(1, texto);

        assertAll(
                () -> assertFalse(r.exito()),
                () -> assertEquals("tramos", r.campoConError()),
                () -> assertTrue(r.mensaje().startsWith("El campo «Horario» no es válido"), r.mensaje()),
                () -> assertEquals(0, servicio.llamadas));
    }

    @Test
    @DisplayName("CP-CU17-70: tramos que se solapan → aviso de solape antes de enviar")
    void cp70Solapados() {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(1, "08:00-14:00, 13:00-20:00");

        assertEquals("Hay tramos que se solapan en ese día. Corrígelos y vuelve a guardar.", r.mensaje());
        assertEquals("tramos", r.campoConError());
        assertEquals(0, servicio.llamadas);
    }
}
