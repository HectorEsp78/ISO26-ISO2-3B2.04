package es.uclm.esi.iso2.servidor.notificaciones;

import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.AHORA;
import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.OTRO_PACIENTE;
import static es.uclm.esi.iso2.servidor.notificaciones.BaseDatosNotificaciones.PACIENTE;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.servidor.persistencia.ErrorPersistencia;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Pruebas de {@link NotificacionDAO} con H2 (DEC-093): el esquema de CU02 y las actualizaciones condicionadas. */
class NotificacionDAOTest {

    private FabricaConexiones conexiones;
    private NotificacionDAO dao;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosNotificaciones.nueva();
        dao = new NotificacionDAO(conexiones);
    }

    private Notificacion nueva(TipoNotificacion tipo, long origen) {
        return Notificacion.nueva(PACIENTE, tipo, origen, "Asunto", "Mensaje con ; y\nsalto", AHORA);
    }

    @Test
    @DisplayName("CP-CU02-42: Guardar una notificación nueva → PENDIENTE, 0 intentos, con id y sin fechas de envío ni lectura")
    void guardarNueva() {
        Notificacion guardada = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5));

        assertTrue(guardada.id() > 0);
        assertEquals(EstadoNotificacion.PENDIENTE, guardada.estado());
        assertEquals(0, guardada.intentos());
        assertNull(guardada.fechaEnvio());
        assertNull(guardada.fechaLectura());
        assertEquals(guardada, dao.buscarPorId(guardada.id()).orElseThrow());
        assertEquals("Mensaje con ; y\nsalto", guardada.mensaje());
    }

    @Test
    @DisplayName("CP-CU02-43: RN-03: el mismo tipo y origen dos veces → se devuelve la existente, sin duplicar")
    void sinDuplicados() {
        Notificacion primera = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5));
        Notificacion segunda = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5));

        assertEquals(primera.id(), segunda.id());
        assertEquals(1, dao.buscarDelPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-CU02-44: Mismo origen con otro tipo (o mismo tipo con otro origen) → son notificaciones distintas")
    void distintoTipoOOrigen() {
        dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5));
        dao.obtenerOCrear(nueva(TipoNotificacion.PREPARACION_PRUEBA, 5));
        dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 6));

        assertEquals(3, dao.buscarDelPaciente(PACIENTE).size());
    }

    @Test
    @DisplayName("CP-CU02-45: La restricción UNIQUE del esquema impide insertar dos veces el mismo aviso, aunque no pase por el DAO")
    void restriccionUnique() {
        dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5));

        assertThrows(java.sql.SQLException.class, () -> {
            try (java.sql.Connection c = conexiones.abrir();
                 java.sql.Statement st = c.createStatement()) {
                st.executeUpdate("INSERT INTO notificacion (dni_paciente, tipo, id_origen, asunto, mensaje, "
                        + "fecha_creacion) VALUES ('12345678Z', 'RECORDATORIO_CITA', 5, 'a', 'b', CURRENT_TIMESTAMP)");
            }
        });
    }

    @Test
    @DisplayName("CP-CU02-46: registrarEnvio: PENDIENTE → ENVIADA con fecha y un intento más; si ya no está PENDIENTE no cambia nada")
    void registrarEnvio() {
        long id = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5)).id();

        assertTrue(dao.registrarEnvio(id, AHORA));
        assertFalse(dao.registrarEnvio(id, AHORA.plusHours(1)));

        Notificacion n = dao.buscarPorId(id).orElseThrow();
        assertEquals(EstadoNotificacion.ENVIADA, n.estado());
        assertEquals(1, n.intentos());
        assertEquals(AHORA, n.fechaEnvio());
    }

    @Test
    @DisplayName("CP-CU02-47: registrarIntentoFallido: suma un intento mientras esté PENDIENTE")
    void registrarIntentoFallido() {
        long id = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5)).id();

        assertTrue(dao.registrarIntentoFallido(id));
        assertTrue(dao.registrarIntentoFallido(id));
        dao.registrarEnvio(id, AHORA);
        assertFalse(dao.registrarIntentoFallido(id));

        assertEquals(3, dao.buscarPorId(id).orElseThrow().intentos());
    }

    @Test
    @DisplayName("CP-CU02-48: marcarLeida: guarda la fecha de la primera lectura y no la cambia en las siguientes")
    void marcarLeida() {
        long id = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 5)).id();

        assertTrue(dao.marcarLeida(id, AHORA));
        assertFalse(dao.marcarLeida(id, AHORA.plusDays(1)));

        Notificacion n = dao.buscarPorId(id).orElseThrow();
        assertEquals(EstadoNotificacion.LEIDA, n.estado());
        assertEquals(AHORA, n.fechaLectura());
    }

    @Test
    @DisplayName("CP-CU02-49: buscarPendientes: solo PENDIENTE con menos intentos que el máximo, por orden de creación")
    void buscarPendientes() {
        long a = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 1)).id();
        long b = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 2)).id();
        long enviada = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 3)).id();
        long agotada = dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 4)).id();
        dao.registrarEnvio(enviada, AHORA);
        dao.registrarIntentoFallido(agotada);
        dao.registrarIntentoFallido(agotada);
        dao.registrarIntentoFallido(agotada);

        List<Notificacion> pendientes = dao.buscarPendientes(3);

        assertEquals(List.of(a, b), pendientes.stream().map(Notificacion::id).toList());
    }

    @Test
    @DisplayName("CP-CU02-50: buscarDelPaciente: solo las del paciente; buscarPorId de un id inexistente → vacío")
    void buscarDelPacienteYPorId() {
        dao.obtenerOCrear(nueva(TipoNotificacion.RECORDATORIO_CITA, 1));
        dao.obtenerOCrear(Notificacion.nueva(OTRO_PACIENTE, TipoNotificacion.RECORDATORIO_CITA, 2, "A", "B", AHORA));

        assertEquals(1, dao.buscarDelPaciente(PACIENTE).size());
        assertEquals(1, dao.buscarDelPaciente(OTRO_PACIENTE).size());
        assertTrue(dao.buscarPorId(9999).isEmpty());
    }

    @Test
    @DisplayName("CP-CU02-51: Un fallo de la base de datos se convierte en ErrorPersistencia")
    void falloDeBaseDeDatos() {
        NotificacionDAO roto = new NotificacionDAO(() -> {
            throw new java.sql.SQLException("sin base de datos");
        });

        assertThrows(ErrorPersistencia.class, () -> roto.buscarPorId(1));
        assertThrows(ErrorPersistencia.class, () -> roto.buscarDelPaciente(PACIENTE));
        assertThrows(ErrorPersistencia.class, () -> roto.marcarLeida(1, AHORA));
    }
}
