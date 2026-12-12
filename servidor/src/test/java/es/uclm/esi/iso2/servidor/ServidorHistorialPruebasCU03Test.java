package es.uclm.esi.iso2.servidor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import es.uclm.esi.iso2.comun.dominio.DetallePruebaHistorial;
import es.uclm.esi.iso2.comun.dominio.PruebaHistorial;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloHistorial;
import es.uclm.esi.iso2.servidor.historial.BaseDatosHistorialPruebasCU03;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas cruzadas de CU03 (DEC-052) con el servidor completo: sockets, H2 y la comprobación real
 * del paciente de CU12. Casos CP-CU03-22, 86 y 87.
 */
class ServidorHistorialPruebasCU03Test {

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    /** Petición de una línea y respuesta de una línea. */
    private interface Conversacion {
        String enviar(String peticion) throws Exception;
    }

    /** Arranca el servidor con la base de datos de las pruebas cruzadas y da una conversación por socket. */
    private static void conServidor(Consumer<Conversacion> prueba) throws Exception {
        FabricaConexiones conexiones = FabricaConexiones.jdbc("jdbc:h2:mem:servidorhistorialcu03cruzadas"
                + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO paciente (dni, tarjeta_sanitaria, nombre, apellidos, telefono, estado) VALUES "
                    + "('12345678Z', 'ABCD123456789012', 'Ana', 'García', '600000001', 'ACTIVO'), "
                    + "('X1234567L', 'EFGH123456789012', 'Luis', 'Pérez', '600000002', 'ACTIVO'), "
                    + "('87654321X', 'IJKL123456789012', 'Marta', 'Ruiz', '600000003', 'BAJA')");
        }
        BaseDatosHistorialPruebasCU03.cargarDatos(conexiones);

        try (Servidor servidor = Servidor.crear(0, conexiones, Files.createTempDirectory("imagenes-cu03"))) {
            servidor.arrancar();
            try (Socket socket = new Socket("localhost", servidor.puerto());
                 PrintWriter salida = new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
                 BufferedReader entrada = new BufferedReader(
                         new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                prueba.accept(peticion -> {
                    salida.println(peticion);
                    return entrada.readLine();
                });
            }
        }
    }

    @Test
    @DisplayName("CP-CU03-22: historial con rango y detalle propio por sockets, con los mismos datos que la base de datos")
    void historialYDetallePorSocket() throws Exception {
        conServidor(conversacion -> {
            try {
                List<String> campos = Protocolo.descomponer(conversacion.enviar(ProtocoloHistorial.peticionConsultar(
                        "12345678Z", LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))));
                assertEquals(Protocolo.OK, campos.get(0));
                List<PruebaHistorial> pruebas = ProtocoloHistorial.historialDesdeCampos(
                        campos.subList(1, campos.size()));
                assertEquals(List.of(2L, 1L), pruebas.stream().map(PruebaHistorial::idPrueba).toList());

                List<String> detalle = Protocolo.descomponer(conversacion.enviar(
                        ProtocoloHistorial.peticionObtener("12345678Z", 1)));
                assertEquals(Protocolo.OK, detalle.get(0));
                DetallePruebaHistorial d = ProtocoloHistorial.detalleDesdeCampos(detalle.subList(1, detalle.size()));
                assertEquals("Campos pulmonares limpios", d.hallazgos());
                assertEquals("Normal", d.conclusion());
                assertEquals(LocalDateTime.of(2026, 10, 2, 12, 0), d.fechaInforme());
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @Test
    @DisplayName("CP-CU03-86: detalle de una prueba de otro paciente → ERROR;PRUEBA_NO_ENCONTRADA por socket (RN-04)")
    void detalleAjenoPorSocket() throws Exception {
        conServidor(conversacion -> {
            try {
                assertEquals("ERROR;PRUEBA_NO_ENCONTRADA",
                        conversacion.enviar(ProtocoloHistorial.peticionObtener("12345678Z", 5)));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }

    @Test
    @DisplayName("CP-CU03-87: paciente de baja → ERROR;PACIENTE_DE_BAJA por socket")
    void pacienteDeBajaPorSocket() throws Exception {
        conServidor(conversacion -> {
            try {
                assertEquals("ERROR;PACIENTE_DE_BAJA",
                        conversacion.enviar(ProtocoloHistorial.peticionConsultar("87654321X", null, null)));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
    }
}
