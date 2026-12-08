package es.uclm.esi.iso2.servidor.citaspaciente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU01 sobre la persistencia ({@link CitaPacienteDAO}) y las tablas
 * {@code cita_estado_paciente} y {@code solicitud_cambio} del esquema, con H2 en modo MySQL
 * (DEC-093) y los mismos scripts que MySQL. Casos CP-CU01-13 a 18 y 78 a 81.
 *
 * <p>Datos de ejemplo: paciente {@code 12345678Z}; tipo 1 «Radiografía de tórax» (15 min) en el
 * recurso 1 «Sala de rayos X 1» y tipo 2 «Ecografía abdominal» (30 min) en el recurso 2
 * «Ecógrafo 1».</p>
 */
class CitaPacienteDAOPruebasCU01Test {

    private static final String DNI = "12345678Z";
    private static final String OTRO_DNI = "X1234567L";
    private static final String RADIOGRAFIA = "Radiografía de tórax";
    private static final String SALA_RX = "Sala de rayos X 1";
    private static final String ECOGRAFO = "Ecógrafo 1";
    private static final LocalDateTime MARTES_10 = LocalDateTime.of(2026, 12, 15, 10, 0);

    private FabricaConexiones conexiones;
    private CitaPacienteDAO dao;

    @BeforeEach
    void preparar() {
        conexiones = BaseDatosCitaPaciente.nueva();
        dao = new CitaPacienteDAO(conexiones);
    }

    // ---- Lectura y mapeo de estados ----

    @Test
    @DisplayName("CP-CU01-13: los estados de CU13 y la fila auxiliar se mapean a PENDIENTE, CONFIRMADA, CAMBIO_SOLICITADO, CANCELADA y FINALIZADA")
    void mapeoDeEstados() throws Exception {
        long pendiente = cita(DNI, MARTES_10, "PROGRAMADA");
        long confirmada = cita(DNI, MARTES_10.plusHours(1), "PROGRAMADA");
        long cambio = cita(DNI, MARTES_10.plusHours(2), "PROGRAMADA");
        long cancelada = cita(DNI, MARTES_10.plusHours(3), "CANCELADA");
        long realizada = cita(DNI, MARTES_10.plusHours(4), "REALIZADA");
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, confirmada, "CONFIRMADA");
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, cambio, "CAMBIO_SOLICITADO");

        List<CitaEntity> citas = dao.findByDniPacienteOrderByFechaHora(DNI);

        assertEquals(5, citas.size());
        assertEquals(EstadoCitaPaciente.PENDIENTE, estado(citas, pendiente));
        assertEquals(EstadoCitaPaciente.CONFIRMADA, estado(citas, confirmada));
        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, estado(citas, cambio));
        assertEquals(EstadoCitaPaciente.CANCELADA, estado(citas, cancelada));
        assertEquals(EstadoCitaPaciente.FINALIZADA, estado(citas, realizada));
        CitaEntity primera = citas.get(0);
        assertEquals(DNI, primera.getDniPaciente());
        assertEquals(MARTES_10, primera.getFechaHora());
        assertEquals(RADIOGRAFIA, primera.getEspecialidad());
        assertEquals(SALA_RX, primera.getFacultativo());
    }

    @Test
    @DisplayName("CP-CU01-13: una cita CANCELADA o REALIZADA ignora la fila auxiliar que le quede")
    void canceladaOFinalizadaGanaALaFilaAuxiliar() throws Exception {
        long cancelada = cita(DNI, MARTES_10, "CANCELADA");
        long realizada = cita(DNI, MARTES_10.plusHours(1), "REALIZADA");
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, cancelada, "CONFIRMADA");
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, realizada, "CAMBIO_SOLICITADO");

        assertEquals(EstadoCitaPaciente.CANCELADA, dao.findById(cancelada).orElseThrow().getEstado());
        assertEquals(EstadoCitaPaciente.FINALIZADA, dao.findById(realizada).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("CP-CU01-14: listar devuelve solo las citas del DNI, por fecha y, a igual fecha, por id")
    void ordenYFiltroPorPaciente() throws Exception {
        long tarde = cita(DNI, MARTES_10.plusDays(2), "PROGRAMADA");
        long ajena = cita(OTRO_DNI, MARTES_10.minusDays(1), "PROGRAMADA");
        long primeraALaMismaHora = cita(DNI, MARTES_10, "PROGRAMADA");
        long segundaALaMismaHora = cita(DNI, MARTES_10, "PROGRAMADA");

        List<CitaEntity> citas = dao.findByDniPacienteOrderByFechaHora(DNI);

        assertEquals(List.of(primeraALaMismaHora, segundaALaMismaHora, tarde),
                citas.stream().map(CitaEntity::getIdCita).toList());
        assertFalse(citas.stream().anyMatch(c -> c.getIdCita() == ajena));
        assertEquals(List.of(), dao.findByDniPacienteOrderByFechaHora("11111111H"));
    }

    @Test
    @DisplayName("CP-CU01-14: findById devuelve la cita o vacío si no existe")
    void findById() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");

        assertEquals(id, dao.findById(id).orElseThrow().getIdCita());
        assertEquals(Optional.empty(), dao.findById(9999));
    }

    // ---- Escritura ----

    @Test
    @DisplayName("CP-CU01-15: confirmar y pedir cambio guardan la fila auxiliar, la actualizan y persisten con otra conexión y otro DAO (CA-08)")
    void actualizarEstadoPersiste() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");

        assertTrue(dao.actualizarEstado(id, EstadoCitaPaciente.CONFIRMADA));
        assertEquals(1, BaseDatosCitaPaciente.contar(conexiones, "cita_estado_paciente", "id_cita = " + id));
        assertEquals("CONFIRMADA", BaseDatosCitaPaciente.texto(conexiones, "cita_estado_paciente",
                "estado_paciente", "id_cita = " + id));
        assertEquals(EstadoCitaPaciente.CONFIRMADA, new CitaPacienteDAO(conexiones).findById(id).orElseThrow().getEstado());

        assertTrue(dao.actualizarEstado(id, EstadoCitaPaciente.CAMBIO_SOLICITADO));
        assertEquals(1, BaseDatosCitaPaciente.contar(conexiones, "cita_estado_paciente", "id_cita = " + id));
        assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO,
                new CitaPacienteDAO(conexiones).findById(id).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("CP-CU01-16: guardarSolicitudCambio devuelve la solicitud con id, y un motivo vacío se guarda como NULL")
    void guardarSolicitudDeCambio() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");
        LocalDateTime nueva = MARTES_10.plusDays(1);
        LocalDateTime hecha = LocalDateTime.of(2026, 12, 14, 9, 0);

        SolicitudCambioEntity conMotivo = dao.guardarSolicitudCambio(
                new SolicitudCambioEntity(0, id, nueva, "Tengo otra visita", hecha));
        SolicitudCambioEntity sinMotivo = dao.guardarSolicitudCambio(new SolicitudCambioEntity(0, id, nueva, "", hecha));

        assertTrue(conMotivo.getIdSolicitud() > 0);
        assertTrue(sinMotivo.getIdSolicitud() > conMotivo.getIdSolicitud());
        assertEquals(id, conMotivo.getIdCita());
        assertEquals(2, BaseDatosCitaPaciente.contar(conexiones, "solicitud_cambio", "id_cita = " + id));
        assertEquals("Tengo otra visita", BaseDatosCitaPaciente.texto(conexiones, "solicitud_cambio",
                "motivo_cambio", "id = " + conMotivo.getIdSolicitud()));
        assertNull(BaseDatosCitaPaciente.texto(conexiones, "solicitud_cambio", "motivo_cambio",
                "id = " + sinMotivo.getIdSolicitud()));
        String guardada = BaseDatosCitaPaciente.texto(conexiones, "solicitud_cambio", "nueva_fecha_hora",
                "id = " + conMotivo.getIdSolicitud());
        assertEquals(nueva, Timestamp.valueOf(guardada).toLocalDateTime());
    }

    @Test
    @DisplayName("CP-CU01-18: cancelar deja la cita CANCELADA con el motivo del paciente y borra la fila auxiliar")
    void cancelarCita() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, id, "CONFIRMADA");

        assertTrue(dao.actualizarEstado(id, EstadoCitaPaciente.CANCELADA));

        assertEquals("CANCELADA", BaseDatosCitaPaciente.texto(conexiones, "cita", "estado", "id = " + id));
        assertEquals("Cancelada por el paciente",
                BaseDatosCitaPaciente.texto(conexiones, "cita", "motivo_cancelacion", "id = " + id));
        assertEquals(0, BaseDatosCitaPaciente.contar(conexiones, "cita_estado_paciente", "id_cita = " + id));
        assertEquals(EstadoCitaPaciente.CANCELADA, dao.findById(id).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("CP-CU01-18: liberarHueco borra la fila auxiliar y no falla si no existe")
    void liberarHueco() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, id, "CAMBIO_SOLICITADO");

        dao.liberarHueco(id);
        dao.liberarHueco(id);
        dao.liberarHueco(9999);

        assertEquals(0, BaseDatosCitaPaciente.contar(conexiones, "cita_estado_paciente", "id_cita = " + id));
    }

    @Test
    @DisplayName("CP-CU01-78: actualizarEstado sobre una cita CANCELADA, REALIZADA o inexistente devuelve false y no modifica nada")
    void actualizarEstadoDeCitasNoProgramadas() throws Exception {
        long cancelada = cita(DNI, MARTES_10, "CANCELADA");
        long realizada = cita(DNI, MARTES_10.plusHours(1), "REALIZADA");

        assertFalse(dao.actualizarEstado(cancelada, EstadoCitaPaciente.CONFIRMADA));
        assertFalse(dao.actualizarEstado(cancelada, EstadoCitaPaciente.CANCELADA));
        assertFalse(dao.actualizarEstado(realizada, EstadoCitaPaciente.CAMBIO_SOLICITADO));
        assertFalse(dao.actualizarEstado(realizada, EstadoCitaPaciente.CANCELADA));
        assertFalse(dao.actualizarEstado(9999, EstadoCitaPaciente.CONFIRMADA));
        assertEquals(0, BaseDatosCitaPaciente.contar(conexiones, "cita_estado_paciente", "1 = 1"));
        assertEquals("REALIZADA", BaseDatosCitaPaciente.texto(conexiones, "cita", "estado", "id = " + realizada));
    }

    @Test
    @DisplayName("CP-CU01-78: actualizarEstado no acepta como destino PENDIENTE, FINALIZADA ni null")
    void actualizarEstadoConDestinoNoPermitido() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");

        assertFalse(dao.actualizarEstado(id, EstadoCitaPaciente.PENDIENTE));
        assertFalse(dao.actualizarEstado(id, EstadoCitaPaciente.FINALIZADA));
        assertFalse(dao.actualizarEstado(id, null));
        assertEquals(EstadoCitaPaciente.PENDIENTE, dao.findById(id).orElseThrow().getEstado());
    }

    // ---- Disponibilidad ----

    @Test
    @DisplayName("CP-CU01-17: hay disponibilidad en una franja libre, contigua por delante o por detrás, con otro facultativo o sobre una cita CANCELADA")
    void disponibilidadLibre() throws Exception {
        cita(DNI, MARTES_10, "PROGRAMADA");
        cita(OTRO_DNI, MARTES_10.plusHours(4), "CANCELADA");

        assertTrue(dao.existeDisponibilidad(RADIOGRAFIA, SALA_RX, MARTES_10.plusHours(1)));
        assertTrue(dao.existeDisponibilidad(RADIOGRAFIA, SALA_RX, MARTES_10.plusMinutes(15)), "contigua por detrás");
        assertTrue(dao.existeDisponibilidad(RADIOGRAFIA, SALA_RX, MARTES_10.minusMinutes(15)), "contigua por delante");
        assertTrue(dao.existeDisponibilidad(RADIOGRAFIA, ECOGRAFO, MARTES_10), "otro facultativo");
        assertTrue(dao.existeDisponibilidad(RADIOGRAFIA, SALA_RX, MARTES_10.plusHours(4)), "sobre una cita cancelada");
    }

    @Test
    @DisplayName("CP-CU01-79: no hay disponibilidad si la franja se solapa total o parcialmente con otra cita PROGRAMADA del facultativo")
    void disponibilidadConSolape() throws Exception {
        cita(DNI, MARTES_10, "PROGRAMADA");

        assertFalse(dao.existeDisponibilidad(RADIOGRAFIA, SALA_RX, MARTES_10), "mismo inicio");
        assertFalse(dao.existeDisponibilidad(RADIOGRAFIA, SALA_RX, MARTES_10.plusMinutes(10)), "solape por detrás");
        assertFalse(dao.existeDisponibilidad(RADIOGRAFIA, SALA_RX, MARTES_10.minusMinutes(10)), "solape por delante");
        assertFalse(dao.existeDisponibilidad("Ecografía abdominal", SALA_RX, MARTES_10.minusMinutes(20)),
                "una prueba más larga que acaba dentro de la otra cita");
    }

    @Test
    @DisplayName("CP-CU01-17: con una especialidad desconocida o vacía se usan 30 minutos de duración")
    void disponibilidadConDuracionPorDefecto() throws Exception {
        cita(DNI, MARTES_10, "PROGRAMADA");

        assertFalse(dao.existeDisponibilidad("Desconocida", SALA_RX, MARTES_10.minusMinutes(20)));
        assertTrue(dao.existeDisponibilidad("Desconocida", SALA_RX, MARTES_10.minusMinutes(30)));
        assertTrue(dao.existeDisponibilidad("", SALA_RX, MARTES_10.minusMinutes(30)));
        assertTrue(dao.existeDisponibilidad(null, SALA_RX, MARTES_10.minusMinutes(30)));
    }

    @Test
    @DisplayName("CP-CU01-17: duracionMinutos devuelve la duración de la prueba del catálogo y 30 si no se conoce")
    void duracionDeLaPrueba() {
        assertEquals(15, dao.duracionMinutos(RADIOGRAFIA));
        assertEquals(30, dao.duracionMinutos("Ecografía abdominal"));
        assertEquals(30, dao.duracionMinutos("Desconocida"));
        assertEquals(30, dao.duracionMinutos(null));
    }

    // ---- Esquema ----

    @Test
    @DisplayName("CP-CU01-80: cita_estado_paciente solo admite CONFIRMADA y CAMBIO_SOLICITADO (ck_cep_estado)")
    void esquemaRechazaEstadosNoPermitidos() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");

        assertThrows(SQLException.class, () -> BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, id, "PENDIENTE"));
        assertThrows(SQLException.class, () -> BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, id, "CANCELADA"));
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, id, "CONFIRMADA");
        assertThrows(SQLException.class, () -> BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, id, "CONFIRMADA"),
                "una sola fila auxiliar por cita (clave primaria)");
    }

    @Test
    @DisplayName("CP-CU01-81: al borrar una cita se borran en cascada su fila auxiliar y sus solicitudes de cambio")
    void esquemaBorraEnCascada() throws Exception {
        long id = cita(DNI, MARTES_10, "PROGRAMADA");
        BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, id, "CAMBIO_SOLICITADO");
        dao.guardarSolicitudCambio(new SolicitudCambioEntity(0, id, MARTES_10.plusDays(1), "x",
                LocalDateTime.of(2026, 12, 14, 9, 0)));

        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("DELETE FROM cita WHERE id = ?")) {
            ps.setLong(1, id);
            assertEquals(1, ps.executeUpdate());
        }

        assertEquals(0, BaseDatosCitaPaciente.contar(conexiones, "cita_estado_paciente", "id_cita = " + id));
        assertEquals(0, BaseDatosCitaPaciente.contar(conexiones, "solicitud_cambio", "id_cita = " + id));
    }

    @Test
    @DisplayName("CP-CU01-81: no se puede guardar la fila auxiliar ni la solicitud de una cita que no existe (clave ajena)")
    void esquemaExigeQueExistaLaCita() {
        assertThrows(SQLException.class, () -> BaseDatosCitaPaciente.insertarEstadoPaciente(conexiones, 9999, "CONFIRMADA"));
        assertThrows(RuntimeException.class, () -> dao.guardarSolicitudCambio(new SolicitudCambioEntity(0, 9999,
                MARTES_10, "x", LocalDateTime.of(2026, 12, 14, 9, 0))));
    }

    // ---- Auxiliares ----

    private long cita(String dni, LocalDateTime inicio, String estado) throws SQLException {
        return BaseDatosCitaPaciente.insertarCita(conexiones, dni, 1, 1, inicio, 15, estado);
    }

    private static EstadoCitaPaciente estado(List<CitaEntity> citas, long id) {
        return citas.stream().filter(c -> c.getIdCita() == id).findFirst().orElseThrow().getEstado();
    }
}
