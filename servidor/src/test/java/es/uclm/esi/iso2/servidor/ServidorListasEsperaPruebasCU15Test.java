package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.EstadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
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
 * Pruebas cruzadas de CU15 de extremo a extremo con el servidor completo: sockets reales, H2 en
 * modo MySQL y la conexión con CU06 (solicitudes), CU12 (pacientes) y CU13 (citas). Casos
 * CP-CU15-47 (ciclo completo), CP-CU15-34 y 37..42 (asignación con la cita real) y la
 * persistencia al reiniciar el servidor.
 *
 * <p>El servidor usa el reloj del sistema, así que los días se calculan a partir de hoy: siempre
 * un día laborable a más de un año vista, que no tiene agenda de ejemplo y aplica el horario
 * provisional de 08:00 a 20:00 (DEC-044).</p>
 */
class ServidorListasEsperaPruebasCU15Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();
    private static final String DNI = "12345678Z";
    private static final String OTRO_DNI = "X1234567L";
    private static final String DNI_BAJA = "87654321X";

    @TempDir
    Path imagenes;

    @Test
    @DisplayName("CP-CU15-47: registrar, listar, cambiar prioridad, consultar huecos, asignar y retirar por sockets cambian los estados y se guardan en la base de datos")
    void cicloCompletoPorSockets() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        long solicitud1 = insertarSolicitud(conexiones, DNI, 2, "ORDINARIO", "PENDIENTE_DE_CITAR");
        long solicitud2 = insertarSolicitud(conexiones, OTRO_DNI, 2, "ORDINARIO", "PENDIENTE_DE_CITAR");
        LocalDate dia = siguienteLaborable(LocalDate.now().plusDays(400));
        LocalDateTime diez = dia.atTime(10, 0);

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                assertEquals("OK;0", pedir(salida, entrada, "LISTAR_ESPERA;;;;"));

                EntradaListaEspera primera = entrada(pedir(salida, entrada, "REGISTRAR_ESPERA;" + solicitud1 + ";;Primera"));
                EntradaListaEspera segunda = entrada(pedir(salida, entrada, "REGISTRAR_ESPERA;" + solicitud2 + ";;"));
                assertEquals(EstadoListaEspera.EN_ESPERA, primera.estado());
                assertEquals(Prioridad.ORDINARIO, primera.prioridad());
                assertEquals("Primera", primera.observaciones());
                assertEquals(List.of(primera.id(), segunda.id()), ids(listar(salida, entrada, "LISTAR_ESPERA;;;;")));

                EntradaListaEspera urgente = entrada(pedir(salida, entrada,
                        "CAMBIAR_PRIORIDAD_ESPERA;" + segunda.id() + ";URGENTE;Empeora"));
                assertEquals(Prioridad.URGENTE, urgente.prioridad());
                assertEquals(segunda.fechaEntrada(), urgente.fechaEntrada());
                assertEquals(List.of(segunda.id(), primera.id()), ids(listar(salida, entrada, "LISTAR_ESPERA;;;;")));
                assertEquals(List.of(segunda.id()), ids(listar(salida, entrada, "LISTAR_ESPERA;;URGENTE;;")));
                assertEquals(List.of(primera.id()), ids(listar(salida, entrada, "LISTAR_ESPERA;;;;" + DNI.toLowerCase())));

                List<HuecoDisponibleDTO> huecos = huecos(pedir(salida, entrada,
                        "CONSULTAR_HUECOS_ESPERA;" + primera.id() + ";2;" + dia + ";" + dia));
                assertEquals(24, huecos.size());
                assertEquals(diez.withHour(8), huecos.get(0).inicio());
                assertEquals(30, huecos.get(0).duracionMinutos());

                AsignacionHuecoResponseDTO asignacion = asignacion(pedir(salida, entrada,
                        "ASIGNAR_HUECO_ESPERA;" + primera.id() + ";2;" + ProtocoloListasEspera.texto(diez) + ";"));
                assertEquals(EstadoListaEspera.ASIGNADA, asignacion.entrada().estado());
                assertEquals(Long.valueOf(asignacion.cita().id()), asignacion.entrada().idCitaAsignada());
                assertEquals(DNI, asignacion.cita().dniPaciente());
                assertEquals(30, asignacion.cita().duracionMinutos());

                assertEquals(23, huecos(pedir(salida, entrada,
                        "CONSULTAR_HUECOS_ESPERA;" + segunda.id() + ";2;" + dia + ";" + dia)).size());

                assertTrue(pedir(salida, entrada, "ASIGNAR_HUECO_ESPERA;" + segunda.id() + ";2;"
                        + ProtocoloListasEspera.texto(diez) + ";").startsWith("ERROR;SOLAPE_RECURSO"));
                assertEquals("ERROR;FUERA_DE_HORARIO;inicio", pedir(salida, entrada, "ASIGNAR_HUECO_ESPERA;"
                        + segunda.id() + ";2;" + ProtocoloListasEspera.texto(dia.atTime(21, 0)) + ";"));
                assertEquals("ERROR;FECHA_PASADA;inicio", pedir(salida, entrada, "ASIGNAR_HUECO_ESPERA;"
                        + segunda.id() + ";2;" + ProtocoloListasEspera.texto(LocalDateTime.now().minusDays(1)) + ";"));
                assertEquals(List.of(segunda.id()),
                        ids(listar(salida, entrada, "LISTAR_ESPERA;;;EN_ESPERA;")));

                assertEquals(EstadoListaEspera.RETIRADA, entrada(pedir(salida, entrada,
                        "RETIRAR_ESPERA;" + segunda.id() + ";No acude")).estado());
                assertEquals("ERROR;ENTRADA_ESPERA_NO_MODIFICABLE",
                        pedir(salida, entrada, "RETIRAR_ESPERA;" + segunda.id() + ";Otra vez"));
                assertEquals("ERROR;ENTRADA_ESPERA_NO_MODIFICABLE",
                        pedir(salida, entrada, "RETIRAR_ESPERA;" + primera.id() + ";Ya asignada"));
            }
        }

        assertEquals("CITADA", texto(conexiones, "SELECT estado FROM solicitud WHERE id = " + solicitud1));
        assertEquals(1, contar(conexiones, "cita", "dni_paciente = '" + DNI + "' AND estado = 'PROGRAMADA'"));
        assertEquals("ASIGNADA", texto(conexiones, "SELECT estado FROM lista_espera WHERE id_solicitud = " + solicitud1));
        assertEquals("RETIRADA", texto(conexiones, "SELECT estado FROM lista_espera WHERE id_solicitud = " + solicitud2));
        assertEquals("No acude", texto(conexiones, "SELECT motivo_retirada FROM lista_espera WHERE id_solicitud = " + solicitud2));
        assertEquals("PENDIENTE_DE_CITAR", texto(conexiones, "SELECT estado FROM solicitud WHERE id = " + solicitud2));
        assertEquals(0, contar(conexiones, "cita", "dni_paciente = '" + OTRO_DNI + "'"));
    }

    @Test
    @DisplayName("CP-CU15-13..19 y 31..33: por sockets, las validaciones de CU15 y de CU06/CU12 llegan con su código y no dejan nada guardado")
    void erroresPorSockets() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        long pendiente = insertarSolicitud(conexiones, DNI, 2, "ORDINARIO", "PENDIENTE_DE_CITAR");
        long citada = insertarSolicitud(conexiones, DNI, 2, "ORDINARIO", "CITADA");
        long deBaja = insertarSolicitud(conexiones, DNI_BAJA, 2, "ORDINARIO", "PENDIENTE_DE_CITAR");
        LocalDate dia = siguienteLaborable(LocalDate.now().plusDays(400));

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {

                assertEquals("ERROR;CAMPO_OBLIGATORIO;idSolicitud", pedir(salida, entrada, "REGISTRAR_ESPERA;;;"));
                assertEquals("ERROR;CAMPO_NO_VALIDO;idSolicitud", pedir(salida, entrada, "REGISTRAR_ESPERA;0;;"));
                assertEquals("ERROR;SOLICITUD_NO_ENCONTRADA", pedir(salida, entrada, "REGISTRAR_ESPERA;9999;;"));
                assertEquals("ERROR;SOLICITUD_NO_MODIFICABLE", pedir(salida, entrada, "REGISTRAR_ESPERA;" + citada + ";;"));
                assertEquals("ERROR;PACIENTE_DE_BAJA;dniPaciente", pedir(salida, entrada, "REGISTRAR_ESPERA;" + deBaja + ";;"));
                assertEquals("ERROR;CAMPO_NO_VALIDO;observaciones", pedir(salida, entrada,
                        "REGISTRAR_ESPERA;" + pendiente + ";;" + "x".repeat(501)));
                assertEquals("OK;0", pedir(salida, entrada, "LISTAR_ESPERA;;;;"));

                EntradaListaEspera e = entrada(pedir(salida, entrada,
                        "REGISTRAR_ESPERA;" + pendiente + ";PREFERENTE;" + "x".repeat(500)));
                assertEquals("ERROR;ENTRADA_ESPERA_DUPLICADA;" + pendiente,
                        pedir(salida, entrada, "REGISTRAR_ESPERA;" + pendiente + ";;"));

                assertEquals("ERROR;PRIORIDAD_SIN_CAMBIO",
                        pedir(salida, entrada, "CAMBIAR_PRIORIDAD_ESPERA;" + e.id() + ";PREFERENTE;Motivo"));
                assertEquals("ERROR;CAMPO_OBLIGATORIO;motivo",
                        pedir(salida, entrada, "CAMBIAR_PRIORIDAD_ESPERA;" + e.id() + ";URGENTE;  "));
                assertEquals("ERROR;CAMPO_NO_VALIDO;motivo",
                        pedir(salida, entrada, "CAMBIAR_PRIORIDAD_ESPERA;" + e.id() + ";URGENTE;" + "m".repeat(256)));
                assertEquals("ERROR;ENTRADA_ESPERA_NO_ENCONTRADA",
                        pedir(salida, entrada, "CAMBIAR_PRIORIDAD_ESPERA;9999;URGENTE;Motivo"));

                assertEquals("ERROR;CAMPO_NO_VALIDO;idRecurso",
                        pedir(salida, entrada, "CONSULTAR_HUECOS_ESPERA;" + e.id() + ";77;" + dia + ";" + dia));
                assertEquals("ERROR;CAMPO_OBLIGATORIO;desde",
                        pedir(salida, entrada, "CONSULTAR_HUECOS_ESPERA;" + e.id() + ";2;;" + dia));
                assertEquals("ERROR;CAMPO_NO_VALIDO;hasta",
                        pedir(salida, entrada, "CONSULTAR_HUECOS_ESPERA;" + e.id() + ";2;" + dia + ";" + dia.minusDays(1)));
                assertEquals("OK;0", pedir(salida, entrada, "CONSULTAR_HUECOS_ESPERA;" + e.id() + ";2;"
                        + sabadoSiguiente(dia) + ";" + sabadoSiguiente(dia)));

                assertEquals("ERROR;CAMPO_NO_VALIDO;duracionMinutos", pedir(salida, entrada,
                        "ASIGNAR_HUECO_ESPERA;" + e.id() + ";2;" + ProtocoloListasEspera.texto(dia.atTime(10, 0)) + ";0"));
                assertEquals("ERROR;CAMPO_OBLIGATORIO;idRecurso", pedir(salida, entrada,
                        "ASIGNAR_HUECO_ESPERA;" + e.id() + ";;" + ProtocoloListasEspera.texto(dia.atTime(10, 0)) + ";"));
                assertEquals("ERROR;PETICION_NO_VALIDA", pedir(salida, entrada, "RETIRAR_ESPERA;" + e.id()));
                assertEquals("ERROR;CAMPO_OBLIGATORIO;motivo", pedir(salida, entrada, "RETIRAR_ESPERA;" + e.id() + ";"));
                assertEquals(EstadoListaEspera.EN_ESPERA,
                        listar(salida, entrada, "LISTAR_ESPERA;;;;").get(0).estado());
            }
        }

        assertEquals(1, contar(conexiones, "lista_espera", "1 = 1"));
        assertEquals(0, contar(conexiones, "cita", "dni_paciente = '" + DNI + "'"));
        assertFalse(texto(conexiones, "SELECT observaciones FROM lista_espera").isEmpty());
    }

    @Test
    @DisplayName("CP-CU15-41: si el paciente se da de baja entre registrar la entrada y asignar el hueco, la asignación se rechaza y no se crea la cita (FA-09)")
    void pacienteDeBajaAntesDeAsignar() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        long solicitud = insertarSolicitud(conexiones, OTRO_DNI, 2, "URGENTE", "PENDIENTE_DE_CITAR");
        LocalDate dia = siguienteLaborable(LocalDate.now().plusDays(400));

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                EntradaListaEspera e = entrada(pedir(salida, entrada, "REGISTRAR_ESPERA;" + solicitud + ";;"));
                actualizar(conexiones, "UPDATE paciente SET estado = 'BAJA' WHERE dni = '" + OTRO_DNI + "'");
                assertEquals("ERROR;PACIENTE_DE_BAJA;dniPaciente", pedir(salida, entrada,
                        "ASIGNAR_HUECO_ESPERA;" + e.id() + ";2;" + ProtocoloListasEspera.texto(dia.atTime(10, 0)) + ";"));
            }
        }
        assertEquals(0, contar(conexiones, "cita", "dni_paciente = '" + OTRO_DNI + "'"));
        assertEquals("EN_ESPERA", texto(conexiones, "SELECT estado FROM lista_espera"));
        assertEquals("PENDIENTE_DE_CITAR", texto(conexiones, "SELECT estado FROM solicitud WHERE id = " + solicitud));
    }

    @Test
    @DisplayName("CP-CU15-48: al reiniciar el servidor sobre la misma base de datos se conservan las entradas en espera, asignadas y retiradas")
    void reinicioConservaLasEntradas() throws Exception {
        FabricaConexiones conexiones = baseDeDatos();
        long s1 = insertarSolicitud(conexiones, DNI, 2, "URGENTE", "PENDIENTE_DE_CITAR");
        long s2 = insertarSolicitud(conexiones, OTRO_DNI, 2, "ORDINARIO", "PENDIENTE_DE_CITAR");

        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                entrada(pedir(salida, entrada, "REGISTRAR_ESPERA;" + s1 + ";;"));
                EntradaListaEspera segunda = entrada(pedir(salida, entrada, "REGISTRAR_ESPERA;" + s2 + ";;"));
                entrada(pedir(salida, entrada, "RETIRAR_ESPERA;" + segunda.id() + ";Motivo"));
            }
        }
        try (Servidor servidor = Servidor.crear(0, conexiones, imagenes)) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                List<EntradaListaEspera> todas = listar(salida, entrada, "LISTAR_ESPERA;;;;");
                assertEquals(List.of(EstadoListaEspera.EN_ESPERA, EstadoListaEspera.RETIRADA),
                        todas.stream().map(EntradaListaEspera::estado).toList());
                assertEquals("Motivo", todas.get(1).motivoRetirada());
            }
        }
    }

    // ---------------------------------------------------------------- Auxiliares

    private static String pedir(PrintWriter salida, BufferedReader entrada, String peticion) throws Exception {
        salida.println(peticion);
        return entrada.readLine();
    }

    private static List<String> camposOk(String respuesta) {
        List<String> campos = Protocolo.descomponer(respuesta);
        assertEquals(Protocolo.OK, campos.get(0), respuesta);
        return campos.subList(1, campos.size());
    }

    private static EntradaListaEspera entrada(String respuesta) {
        return ProtocoloListasEspera.entradaUnicaDesdeCampos(camposOk(respuesta));
    }

    private static List<EntradaListaEspera> listar(PrintWriter salida, BufferedReader entrada, String peticion)
            throws Exception {
        return ProtocoloListasEspera.entradasDesdeCampos(camposOk(pedir(salida, entrada, peticion)));
    }

    private static List<HuecoDisponibleDTO> huecos(String respuesta) {
        return ProtocoloListasEspera.huecosDesdeCampos(camposOk(respuesta));
    }

    private static AsignacionHuecoResponseDTO asignacion(String respuesta) {
        return ProtocoloListasEspera.asignacionDesdeCampos(camposOk(respuesta));
    }

    private static List<Long> ids(List<EntradaListaEspera> entradas) {
        return entradas.stream().map(EntradaListaEspera::id).toList();
    }

    private static LocalDate siguienteLaborable(LocalDate dia) {
        LocalDate resultado = dia;
        while (resultado.getDayOfWeek() == DayOfWeek.SATURDAY || resultado.getDayOfWeek() == DayOfWeek.SUNDAY) {
            resultado = resultado.plusDays(1);
        }
        return resultado;
    }

    private static LocalDate sabadoSiguiente(LocalDate dia) {
        LocalDate resultado = dia;
        while (resultado.getDayOfWeek() != DayOfWeek.SATURDAY) {
            resultado = resultado.plusDays(1);
        }
        return resultado;
    }

    private static FabricaConexiones baseDeDatos() {
        FabricaConexiones conexiones = FabricaConexiones.jdbc(
                "jdbc:h2:mem:servidorlistaespera" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        ScriptSql.ejecutar(conexiones, "/sql/02_datos.sql");
        return conexiones;
    }

    /** Inserta una solicitud de CU06 y devuelve su identificador. */
    private static long insertarSolicitud(FabricaConexiones conexiones, String dni, int tipo, String prioridad,
            String estado) throws Exception {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("INSERT INTO solicitud (dni_paciente, id_medico, "
                     + "id_tipo_prueba, indicacion_clinica, justificacion, prioridad, fecha_solicitud, estado) "
                     + "VALUES (?, 'med1', ?, 'Indicación', 'Justificación', ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setInt(2, tipo);
            ps.setString(3, prioridad);
            ps.setTimestamp(4, Timestamp.valueOf(LocalDateTime.now().minusDays(1)));
            ps.setString(5, estado);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return claves.getLong(1);
            }
        }
    }

    private static void actualizar(FabricaConexiones conexiones, String sql) throws Exception {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate(sql);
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
