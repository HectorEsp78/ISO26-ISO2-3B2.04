package es.uclm.esi.iso2.cliente.logica;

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
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de la clase de control del cliente de CU17. */
class GestorConfiguracionClienteTest {

    private GestorConfiguracionCliente gestor;

    @BeforeEach
    void preparar() {
        gestor = new GestorConfiguracionCliente(ServicioConfiguracionEnMemoria.conDatosDeEjemplo());
    }

    /** Servicio que lanza el error indicado en todas las operaciones y anota las llamadas. */
    private static GestorConfiguracionCliente gestorQueFalla(CodigoError codigo, String detalle, List<String> llamadas) {
        return new GestorConfiguracionCliente(new ServicioConfiguracion() {
            private ExcepcionServicioConfiguracion fallo() {
                return new ExcepcionServicioConfiguracion(codigo, detalle, null);
            }

            @Override
            public List<TipoPrueba> tiposPrueba() {
                llamadas.add("tipos");
                throw fallo();
            }

            @Override
            public TipoPrueba crearTipo(String n, int d, String p, boolean c, boolean k) {
                llamadas.add("crear");
                throw fallo();
            }

            @Override
            public TipoPrueba modificarTipo(int id, String n, int d, String p, boolean c, boolean k) {
                llamadas.add("modificar");
                throw fallo();
            }

            @Override
            public TipoPrueba cambiarEstadoTipo(int id, boolean activo) {
                llamadas.add("estado");
                throw fallo();
            }

            @Override
            public List<TramoSemanal> horario() {
                llamadas.add("horario");
                throw fallo();
            }

            @Override
            public List<TramoSemanal> guardarHorarioDia(int dia, List<TramoHorario> tramos) {
                llamadas.add("guardar");
                throw fallo();
            }
        });
    }

    private TipoPrueba tipo(String nombre) {
        return gestor.tiposPrueba().valor().stream().filter(t -> t.nombre().equals(nombre)).findFirst().orElseThrow();
    }

    private static void assertErrorDeCampo(ResultadoConfiguracion<?> r, String campo, String mensaje) {
        assertFalse(r.exito());
        assertFalse(r.sinConexion());
        assertEquals(campo, r.campoConError());
        assertEquals(mensaje, r.mensaje());
    }

    // ---- Tipos de prueba ----

    @Test
    @DisplayName("Listar: devuelve los tipos, también el inactivo, sin mensaje")
    void listar() {
        ResultadoConfiguracion<List<TipoPrueba>> r = gestor.tiposPrueba();
        assertTrue(r.exito());
        assertEquals(6, r.valor().size());
        assertEquals("", r.mensaje());
        assertTrue(r.campo().isEmpty());
    }

    @Test
    @DisplayName("Listar: sin tipos avisa de que no hay ninguno")
    void listarVacio() {
        GestorConfiguracionCliente vacio = new GestorConfiguracionCliente(
                new ServicioConfiguracionEnMemoria(List.of(), List.of()));
        assertEquals(MensajesConfiguracion.SIN_TIPOS, vacio.tiposPrueba().mensaje());
    }

    @Test
    @DisplayName("Crear: con datos correctos crea el tipo, activo y sin espacios sobrantes")
    void crear() {
        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("  Densitometría ", " 20 ", " Sin joyas ", false, true);
        assertTrue(r.exito());
        assertEquals(MensajesConfiguracion.TIPO_CREADO, r.mensaje());
        assertEquals("Densitometría", r.valor().nombre());
        assertEquals(20, r.valor().duracionMinutos());
        assertEquals("Sin joyas", r.valor().preparacion());
        assertTrue(r.valor().requiereConsentimiento());
        assertTrue(r.valor().activo());
        assertEquals(r.valor(), tipo("Densitometría"));
    }

    @Test
    @DisplayName("Crear: la preparación es opcional")
    void crearSinPreparacion() {
        assertEquals("", gestor.crearTipo("Densitometría", "20", null, false, false).valor().preparacion());
    }

    @Test
    @DisplayName("Crear: los datos mal escritos se avisan en el cliente, con el campo, sin llamar al servidor")
    void crearConDatosMalos() {
        List<String> llamadas = new ArrayList<>();
        GestorConfiguracionCliente sinServidor = gestorQueFalla(CodigoError.SIN_CONEXION, null, llamadas);
        assertErrorDeCampo(sinServidor.crearTipo("", "20", "", false, false), "nombre", "Falta el campo obligatorio «Nombre».");
        assertErrorDeCampo(sinServidor.crearTipo("a".repeat(101), "20", "", false, false), "nombre",
                "El campo «Nombre» no es válido: debe ser un texto de 1 a 100 caracteres.");
        assertErrorDeCampo(sinServidor.crearTipo("Rx", "", "", false, false), "duracionMinutos",
                "Falta el campo obligatorio «Duración».");
        for (String mala : new String[] {"abc", "1.5", "7", "0", "-5", "481", "99999999999"}) {
            assertErrorDeCampo(sinServidor.crearTipo("Rx", mala, "", false, false), "duracionMinutos",
                    "El campo «Duración» no es válido: debe ser un número de minutos entre 5 y 480, de 5 en 5.");
        }
        assertErrorDeCampo(sinServidor.crearTipo("Rx", "20", "x".repeat(501), false, false), "preparacion",
                "El campo «Preparación» no es válido: debe ser un texto de hasta 500 caracteres.");
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Crear: un nombre repetido lo avisa el servidor y se señala el campo nombre")
    void crearDuplicado() {
        ResultadoConfiguracion<TipoPrueba> r = gestor.crearTipo("tac craneal", "30", "", false, false);
        assertErrorDeCampo(r, "nombre", "Ya hay un tipo de prueba con ese nombre.");
    }

    @Test
    @DisplayName("Modificar: cambia los datos del tipo elegido")
    void modificar() {
        TipoPrueba eco = tipo("Ecografía abdominal");
        ResultadoConfiguracion<TipoPrueba> r = gestor.modificarTipo(eco, "Ecografía de abdomen", "40", "Ayuno", true, false);
        assertTrue(r.exito());
        assertEquals(MensajesConfiguracion.TIPO_MODIFICADO, r.mensaje());
        assertEquals(new TipoPrueba(eco.id(), "Ecografía de abdomen", 40, "Ayuno", true, false, true), r.valor());
        assertEquals(r.valor(), tipo("Ecografía de abdomen"));
    }

    @Test
    @DisplayName("Modificar: sin tipo elegido o con datos malos no llama al servidor")
    void modificarSinTipoOMalo() {
        List<String> llamadas = new ArrayList<>();
        GestorConfiguracionCliente sinServidor = gestorQueFalla(CodigoError.SIN_CONEXION, null, llamadas);
        assertErrorDeCampo(sinServidor.modificarTipo(null, "Rx", "15", "", false, false), "idTipoPrueba",
                "Falta el campo obligatorio «Tipo de prueba».");
        assertErrorDeCampo(sinServidor.modificarTipo(new TipoPrueba(1, "Rx", 15), "Rx", "14", "", false, false),
                "duracionMinutos",
                "El campo «Duración» no es válido: debe ser un número de minutos entre 5 y 480, de 5 en 5.");
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Modificar: el nombre de otro tipo es un duplicado y un tipo que ya no existe se avisa")
    void modificarErroresDelServidor() {
        TipoPrueba eco = tipo("Ecografía abdominal");
        assertErrorDeCampo(gestor.modificarTipo(eco, "TAC craneal", "30", "", false, false), "nombre",
                "Ya hay un tipo de prueba con ese nombre.");
        ResultadoConfiguracion<TipoPrueba> inexistente = gestor.modificarTipo(new TipoPrueba(99, "Rx", 15), "Rx", "15", "",
                false, false);
        assertFalse(inexistente.exito());
        assertEquals("Ese tipo de prueba ya no existe. Actualiza la lista.", inexistente.mensaje());
        assertTrue(inexistente.campo().isEmpty());
    }

    @Test
    @DisplayName("Estado: desactiva y activa un tipo con su mensaje; sin tipo elegido no llama al servidor")
    void estado() {
        TipoPrueba rx = tipo("Radiografía de tórax");
        ResultadoConfiguracion<TipoPrueba> desactivado = gestor.cambiarEstado(rx, false);
        assertFalse(desactivado.valor().activo());
        assertEquals(MensajesConfiguracion.TIPO_DESACTIVADO, desactivado.mensaje());
        ResultadoConfiguracion<TipoPrueba> activado = gestor.cambiarEstado(rx, true);
        assertTrue(activado.valor().activo());
        assertEquals(MensajesConfiguracion.TIPO_ACTIVADO, activado.mensaje());

        List<String> llamadas = new ArrayList<>();
        assertErrorDeCampo(gestorQueFalla(CodigoError.SIN_CONEXION, null, llamadas).cambiarEstado(null, true),
                "idTipoPrueba", "Falta el campo obligatorio «Tipo de prueba».");
        assertEquals(List.of(), llamadas);
        assertFalse(gestor.cambiarEstado(new TipoPrueba(99, "Rx", 15), true).exito());
    }

    // ---- Horario ----

    @Test
    @DisplayName("Horario: devuelve los tramos del centro")
    void horario() {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.horario();
        assertTrue(r.exito());
        assertEquals(5, r.valor().size());
        assertEquals("", r.mensaje());
    }

    @Test
    @DisplayName("Guardar un día: lee los tramos escritos y devuelve el horario completo")
    void guardarDia() {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(1, "16:00-20:00, 08:00-14:00");
        assertTrue(r.exito());
        assertEquals("Horario del lunes guardado.", r.mensaje());
        assertEquals(6, r.valor().size());
        assertEquals(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(14, 0)), r.valor().get(0));
    }

    @Test
    @DisplayName("Guardar un día: vacío o «cerrado» lo cierra y lo dice")
    void guardarDiaCerrado() {
        ResultadoConfiguracion<List<TramoSemanal>> r = gestor.guardarHorarioDia(2, "");
        assertEquals("El martes queda cerrado.", r.mensaje());
        assertEquals(4, r.valor().size());
        assertEquals("El miércoles queda cerrado.", gestor.guardarHorarioDia(3, "Cerrado").mensaje());
    }

    @Test
    @DisplayName("Guardar un día: sin día, tramos mal escritos o inválidos se avisan en el cliente, sin llamar al servidor")
    void guardarDiaConErrores() {
        List<String> llamadas = new ArrayList<>();
        GestorConfiguracionCliente sinServidor = gestorQueFalla(CodigoError.SIN_CONEXION, null, llamadas);
        assertErrorDeCampo(sinServidor.guardarHorarioDia(null, "08:00-20:00"), "dia", "Falta el campo obligatorio «Día».");
        assertErrorDeCampo(sinServidor.guardarHorarioDia(9, "08:00-20:00"), "dia",
                "El campo «Día» no es válido: debe ser un día de la semana de la tabla.");
        String noValido = "El campo «Horario» no es válido: debe ser " + MensajesConfiguracion.formatoEsperado("tramos") + ".";
        assertErrorDeCampo(sinServidor.guardarHorarioDia(1, "8-14"), "tramos", noValido);
        assertErrorDeCampo(sinServidor.guardarHorarioDia(1, "14:00-08:00"), "tramos", noValido);
        assertErrorDeCampo(sinServidor.guardarHorarioDia(1, "08:03-14:00"), "tramos", noValido);
        assertErrorDeCampo(sinServidor.guardarHorarioDia(1, "06:00-07:00, 08:00-09:00, 10:00-11:00, 12:00-13:00, 14:00-15:00"),
                "tramos", noValido);
        assertErrorDeCampo(sinServidor.guardarHorarioDia(1, "08:00-14:00, 13:00-20:00"), "tramos",
                MensajesConfiguracion.mensaje(CodigoError.HORARIO_SOLAPADO, "tramos"));
        assertEquals(List.of(), llamadas);
    }

    @Test
    @DisplayName("Guardar un día: dos tramos que se tocan se envían")
    void guardarDiaQueSeTocan() {
        assertTrue(gestor.guardarHorarioDia(4, "08:00-14:00, 14:00-20:00").exito());
    }

    // ---- Errores del servidor ----

    @Test
    @DisplayName("Sin conexión: se avisa y se marca, sin campo")
    void sinConexion() {
        List<String> llamadas = new ArrayList<>();
        GestorConfiguracionCliente sinRed = gestorQueFalla(CodigoError.SIN_CONEXION, null, llamadas);
        ResultadoConfiguracion<?> r = sinRed.tiposPrueba();
        assertFalse(r.exito());
        assertTrue(r.sinConexion());
        assertTrue(r.campo().isEmpty());
        assertEquals(MensajesConfiguracion.mensaje(CodigoError.SIN_CONEXION, null), r.mensaje());
        assertTrue(sinRed.horario().sinConexion());
        assertTrue(sinRed.crearTipo("Rx", "15", "", false, false).sinConexion());
        assertEquals(List.of("tipos", "horario", "crear"), llamadas);
    }

    @Test
    @DisplayName("Errores del servidor: un error de campo señala el campo y los de regla, el campo que corresponde")
    void erroresDelServidor() {
        List<String> llamadas = new ArrayList<>();
        assertErrorDeCampo(gestorQueFalla(CodigoError.CAMPO_NO_VALIDO, "nombre", llamadas).crearTipo("Rx", "15", "", false, false),
                "nombre", "El campo «Nombre» no es válido: debe ser un texto de 1 a 100 caracteres.");
        assertErrorDeCampo(gestorQueFalla(CodigoError.TIPO_PRUEBA_DUPLICADO, null, llamadas).crearTipo("Rx", "15", "", false, false),
                "nombre", "Ya hay un tipo de prueba con ese nombre.");
        assertErrorDeCampo(gestorQueFalla(CodigoError.HORARIO_SOLAPADO, "tramos", llamadas).guardarHorarioDia(1, "08:00-14:00"),
                "tramos", MensajesConfiguracion.mensaje(CodigoError.HORARIO_SOLAPADO, "tramos"));
        ResultadoConfiguracion<?> otro = gestorQueFalla(CodigoError.ERROR_INTERNO, null, llamadas).horario();
        assertFalse(otro.exito());
        assertTrue(otro.campo().isEmpty());
        assertEquals(MensajesConfiguracion.mensaje(CodigoError.ERROR_INTERNO, null), otro.mensaje());
    }
}
