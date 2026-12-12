package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import es.uclm.esi.iso2.comun.dominio.EstadoCitaPaciente;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloCitasPaciente;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas cruzadas de CU01 de extremo a extremo con el servidor completo: sockets reales, H2 en
 * modo MySQL y la conexión con CU12 (pacientes) y CU13 (citas). Casos CP-CU01-20 y 15 (persistencia
 * al reiniciar el servidor, versión automatizada de {@code PM-CU01-01}).
 *
 * <p>El servidor usa el reloj del sistema, así que las citas y las fechas propuestas se calculan a
 * partir de hoy: siempre en un día laborable, a las 10:00, a más de cinco días vista.</p>
 */
class ServidorCitasPacientePruebasCU01Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final String DNI = "12345678Z";
    private static final String OTRO_DNI = "X1234567L";
    private static final String DNI_BAJA = "87654321X";

    @TempDir
    Path imagenes;

    @Test
    @DisplayName("CP-CU01-20: listar, confirmar, pedir cambio y cancelar por sockets cambian los estados y se guardan en la base de datos (CA-09)")
    void gestionDeCitasPorSockets() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        LocalDate dia = siguienteLaborable(LocalDate.now().plusDays(5));
        long idConfirmar = insertarCita(conexiones, DNI, dia.atTime(10, 0));
        long idCambiar = insertarCita(conexiones, DNI, dia.plusDays(1).atTime(10, 0));
        long idCancelar = insertarCita(conexiones, DNI, dia.plusDays(2).atTime(10, 0));
        LocalDateTime nueva = siguienteLaborable(dia.plusDays(10)).atTime(14, 0);

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                List<CitaPacienteDTO> inicial = listar(salida, entrada, DNI);
                assertEquals(3, inicial.size());
                assertTrue(inicial.stream().allMatch(c -> c.estado() == EstadoCitaPaciente.PENDIENTE));
                assertEquals(List.of(idConfirmar, idCambiar, idCancelar),
                        inicial.stream().map(CitaPacienteDTO::idCita).toList());

                assertEquals(EstadoCitaPaciente.CONFIRMADA,
                        cita(pedir(salida, entrada, "CONFIRMAR_CITA;" + idConfirmar + ";" + DNI)).estado());
                assertEquals(EstadoCitaPaciente.CAMBIO_SOLICITADO, cita(pedir(salida, entrada,
                        "SOLICITAR_CAMBIO_CITA;" + idCambiar + ";" + DNI + ";"
                                + ProtocoloCitasPaciente.texto(nueva) + ";Cambio de turno")).estado());
                assertEquals(EstadoCitaPaciente.CANCELADA,
                        cita(pedir(salida, entrada, "CANCELAR_CITA_PACIENTE;" + idCancelar + ";" + DNI)).estado());

                List<CitaPacienteDTO> despues = listar(salida, entrada, DNI);
                assertEquals(List.of(EstadoCitaPaciente.CONFIRMADA, EstadoCitaPaciente.CAMBIO_SOLICITADO,
                        EstadoCitaPaciente.CANCELADA), despues.stream().map(CitaPacienteDTO::estado).toList());
            }
        }

        assertEquals(1, contar(conexiones, "solicitud_cambio", "id_cita = " + idCambiar));
        assertEquals("CANCELADA", texto(conexiones, "SELECT estado FROM cita WHERE id = " + idCancelar));
        assertEquals("Cancelada por el paciente",
                texto(conexiones, "SELECT motivo_cancelacion FROM cita WHERE id = " + idCancelar));
    }

    @Test
    @DisplayName("CP-CU01-20: por sockets, un paciente no puede operar sobre la cita de otro y los errores llegan con su código")
    void erroresPorSockets() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        long idCita = insertarCita(conexiones, DNI, siguienteLaborable(LocalDate.now().plusDays(5)).atTime(10, 0));

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                assertEquals("ERROR;CITA_NO_AUTORIZADA",
                        pedir(salida, entrada, "CONFIRMAR_CITA;" + idCita + ";" + OTRO_DNI));
                assertEquals("ERROR;CITA_NO_AUTORIZADA",
                        pedir(salida, entrada, "CANCELAR_CITA_PACIENTE;" + idCita + ";" + OTRO_DNI));
                assertEquals("ERROR;CITA_NO_ENCONTRADA", pedir(salida, entrada, "CONFIRMAR_CITA;9999;" + DNI));
                assertEquals("ERROR;PACIENTE_DE_BAJA;dniPaciente",
                        pedir(salida, entrada, "LISTAR_MIS_CITAS;" + DNI_BAJA));
                assertEquals("ERROR;PACIENTE_NO_ENCONTRADO;dniPaciente",
                        pedir(salida, entrada, "LISTAR_MIS_CITAS;99999999R"));
                assertEquals("ERROR;CAMPO_NO_VALIDO;dniPaciente", pedir(salida, entrada, "LISTAR_MIS_CITAS;1234"));
                assertEquals("OK;0", pedir(salida, entrada, "LISTAR_MIS_CITAS;" + OTRO_DNI));
                assertEquals(EstadoCitaPaciente.PENDIENTE, listar(salida, entrada, DNI).get(0).estado());
            }
        }
    }

    @Test
    @DisplayName("CP-CU01-15: al reiniciar el servidor sobre la misma base de datos se conservan las citas confirmadas, con cambio solicitado y canceladas (CA-08)")
    void reinicioConservaLosEstados() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        LocalDate dia = siguienteLaborable(LocalDate.now().plusDays(5));
        long idConfirmar = insertarCita(conexiones, DNI, dia.atTime(10, 0));
        long idCambiar = insertarCita(conexiones, DNI, dia.plusDays(1).atTime(10, 0));
        long idCancelar = insertarCita(conexiones, DNI, dia.plusDays(2).atTime(10, 0));
        String nueva = ProtocoloCitasPaciente.texto(siguienteLaborable(dia.plusDays(10)).atTime(14, 0));

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                pedir(salida, entrada, "CONFIRMAR_CITA;" + idConfirmar + ";" + DNI);
                pedir(salida, entrada, "SOLICITAR_CAMBIO_CITA;" + idCambiar + ";" + DNI + ";" + nueva + ";x");
                pedir(salida, entrada, "CANCELAR_CITA_PACIENTE;" + idCancelar + ";" + DNI);
            }
        }

        try (Servidor reiniciado = Servidor.crear(0, conexiones, imagenes)) {
            reiniciado.arrancar();
            try (Socket socket = new Socket("localhost", reiniciado.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                assertEquals(List.of(EstadoCitaPaciente.CONFIRMADA, EstadoCitaPaciente.CAMBIO_SOLICITADO,
                        EstadoCitaPaciente.CANCELADA),
                        listar(salida, entrada, DNI).stream().map(CitaPacienteDTO::estado).toList());
            }
        }
        assertEquals(1, contar(conexiones, "solicitud_cambio", "id_cita = " + idCambiar));
    }

    // ---- Auxiliares ----

    private static String pedir(PrintWriter salida, BufferedReader entrada, String peticion) throws Exception {
        salida.println(peticion);
        return entrada.readLine();
    }

    private static List<CitaPacienteDTO> listar(PrintWriter salida, BufferedReader entrada, String dni)
            throws Exception {
        List<String> campos = Protocolo.descomponer(pedir(salida, entrada, ProtocoloCitasPaciente.peticionListar(dni)));
        assertEquals(Protocolo.OK, campos.get(0));
        return ProtocoloCitasPaciente.citasDesdeCampos(campos.subList(1, campos.size()));
    }

    private static CitaPacienteDTO cita(String respuesta) {
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0), respuesta);
        return ProtocoloCitasPaciente.citaDesdeCampos(campos, 1);
    }

    private static LocalDate siguienteLaborable(LocalDate dia) {
        LocalDate resultado = dia;
        while (resultado.getDayOfWeek() == DayOfWeek.SATURDAY || resultado.getDayOfWeek() == DayOfWeek.SUNDAY) {
            resultado = resultado.plusDays(1);
        }
        return resultado;
    }

    private static FabricaConexiones baseDeDatos() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorcitaspaciente" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        return conexiones;
    }

    /** Inserta una cita PROGRAMADA de 15 minutos: radiografía de tórax en la sala de rayos X 1. */
    private static long insertarCita(FabricaConexiones conexiones, String dni, LocalDateTime inicio) throws Exception {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("INSERT INTO cita (dni_paciente, id_tipo_prueba, id_recurso, "
                     + "inicio, fin, duracion_minutos, estado) VALUES (?, 1, 1, ?, ?, 15, 'PROGRAMADA')",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setTimestamp(2, Timestamp.valueOf(inicio));
            ps.setTimestamp(3, Timestamp.valueOf(inicio.plusMinutes(15)));
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return claves.getLong(1);
            }
        }
    }

    private static int contar(FabricaConexiones conexiones, String tabla, String condicion) throws Exception {
        return Integer.parseInt(texto(conexiones, "SELECT COUNT(*) FROM " + tabla + " WHERE " + condicion));
    }

    private static String texto(FabricaConexiones conexiones, String consulta) throws Exception {
        try (Connection c = conexiones.abrir();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(consulta)) {
            rs.next();
            return rs.getString(1);
        }
    }
}
