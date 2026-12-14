package es.uclm.esi.iso2.cliente.servicio;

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

/** El servicio en memoria aplica las mismas reglas que el servidor. */
class ServicioConfiguracionEnMemoriaTest {

    private ServicioConfiguracionEnMemoria servicio;

    @BeforeEach
    void preparar() {
        servicio = ServicioConfiguracionEnMemoria.conDatosDeEjemplo();
    }

    private static CodigoError codigo(Runnable operacion) {
        return assertThrows(ExcepcionServicioConfiguracion.class, operacion::run).codigo();
    }

    private static TramoHorario t(int h1, int h2) {
        return new TramoHorario(LocalTime.of(h1, 0), LocalTime.of(h2, 0));
    }

    @Test
    @DisplayName("Lista todos los tipos, también el inactivo, ordenados por nombre")
    void listar() {
        List<TipoPrueba> tipos = servicio.tiposPrueba();
        assertEquals(6, tipos.size());
        assertEquals("Ecografía abdominal", tipos.get(0).nombre());
        assertTrue(tipos.stream().anyMatch(x -> !x.activo()));
        for (int i = 1; i < tipos.size(); i++) {
            assertTrue(tipos.get(i - 1).nombre().compareTo(tipos.get(i).nombre()) < 0);
        }
    }

    @Test
    @DisplayName("Crear: queda activo, con id nuevo, y no se admite un nombre repetido (sin distinguir mayúsculas)")
    void crear() {
        TipoPrueba nuevo = servicio.crearTipo("  Densitometría ", 20, " Sin joyas ", false, true);
        assertEquals("Densitometría", nuevo.nombre());
        assertEquals("Sin joyas", nuevo.preparacion());
        assertTrue(nuevo.activo());
        assertEquals(7, nuevo.id());
        assertEquals(7, servicio.tiposPrueba().size());
        assertEquals(CodigoError.TIPO_PRUEBA_DUPLICADO, codigo(() -> servicio.crearTipo("densitometría", 20, "", false, false)));
        assertEquals(7, servicio.tiposPrueba().size());
    }

    @Test
    @DisplayName("Crear y modificar: los datos mal escritos dan error de campo")
    void datosMalos() {
        ExcepcionServicioConfiguracion e = assertThrows(ExcepcionServicioConfiguracion.class,
                () -> servicio.crearTipo("Rx", 7, "", false, false));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, e.codigo());
        assertEquals("duracionMinutos", e.detalle());
        assertEquals("nombre", assertThrows(ExcepcionServicioConfiguracion.class,
                () -> servicio.modificarTipo(1, " ", 15, "", false, false)).detalle());
    }

    @Test
    @DisplayName("Modificar: cambia los datos y conserva el estado; el mismo nombre no es un duplicado")
    void modificar() {
        TipoPrueba cambiado = servicio.modificarTipo(6, "Gammagrafía ósea", 60, "", false, false);
        assertEquals("Gammagrafía ósea", cambiado.nombre());
        assertFalse(cambiado.activo());
        assertEquals(30, servicio.modificarTipo(2, "Ecografía abdominal", 30, "Ayuno", false, false).duracionMinutos());
        assertEquals(CodigoError.TIPO_PRUEBA_DUPLICADO,
                codigo(() -> servicio.modificarTipo(2, "TAC CRANEAL", 30, "", false, false)));
        assertEquals(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO,
                codigo(() -> servicio.modificarTipo(99, "Rx", 15, "", false, false)));
    }

    @Test
    @DisplayName("Estado: se activa y se desactiva, y un tipo que no existe da TIPO_PRUEBA_NO_ENCONTRADO")
    void estado() {
        assertFalse(servicio.cambiarEstadoTipo(1, false).activo());
        assertTrue(servicio.cambiarEstadoTipo(1, true).activo());
        assertTrue(servicio.cambiarEstadoTipo(1, true).activo());
        assertEquals(CodigoError.TIPO_PRUEBA_NO_ENCONTRADO, codigo(() -> servicio.cambiarEstadoTipo(99, true)));
    }

    @Test
    @DisplayName("Horario: de lunes a viernes de 08:00 a 20:00 y ordenado")
    void horario() {
        List<TramoSemanal> horario = servicio.horario();
        assertEquals(5, horario.size());
        assertEquals(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(20, 0)), horario.get(0));
        assertEquals(5, horario.get(4).dia());
    }

    @Test
    @DisplayName("Guardar un día sustituye sus tramos, lo cierra si no hay ninguno y deja los demás")
    void guardarDia() {
        List<TramoSemanal> tras = servicio.guardarHorarioDia(1, List.of(t(16, 20), t(8, 14)));
        assertEquals(6, tras.size());
        assertEquals(new TramoSemanal(1, LocalTime.of(8, 0), LocalTime.of(14, 0)), tras.get(0));
        assertEquals(new TramoSemanal(1, LocalTime.of(16, 0), LocalTime.of(20, 0)), tras.get(1));
        assertEquals(4, servicio.guardarHorarioDia(1, List.of()).size());
        assertEquals(5, servicio.guardarHorarioDia(7, List.of(t(10, 12))).size());
    }

    @Test
    @DisplayName("Guardar un día con tramos solapados o mal escritos da error y no cambia nada")
    void guardarConErrores() {
        List<TramoSemanal> antes = servicio.horario();
        assertEquals(CodigoError.HORARIO_SOLAPADO, codigo(() -> servicio.guardarHorarioDia(1, List.of(t(8, 14), t(13, 20)))));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, codigo(() -> servicio.guardarHorarioDia(1, List.of(t(14, 8)))));
        assertEquals(CodigoError.CAMPO_NO_VALIDO, codigo(() -> servicio.guardarHorarioDia(8, List.of())));
        assertEquals(antes, servicio.horario());
    }
}
