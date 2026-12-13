package es.uclm.esi.iso2.servidor.opiniones;

import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.ComprobacionPaciente;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base de datos H2 en memoria para las pruebas de CU04, con el mismo esquema que MySQL y unas
 * pruebas de ejemplo (las crearía CU10; aquí se insertan directamente). Cada llamada a
 * {@link #nueva()} crea una base de datos nueva.
 *
 * <ul>
 *   <li>Prueba 1 de {@link #PACIENTE}: Radiografía de tórax, realizada el 01/10/2026 09:00.</li>
 *   <li>Prueba 2 de {@link #PACIENTE}: Ecografía abdominal, realizada el 15/11/2026 10:30.</li>
 *   <li>Prueba 3 de {@link #PACIENTE}: CANCELADA (no se puede valorar).</li>
 *   <li>Prueba 4 de {@link #OTRO_PACIENTE}: Ecografía abdominal, realizada el 16/11/2026 12:00.</li>
 *   <li>{@link #SIN_PRUEBAS} es un paciente activo sin pruebas.</li>
 * </ul>
 */
public final class BaseDatosOpinion {

    public static final String PACIENTE = "12345678Z";
    public static final String OTRO_PACIENTE = "X1234567L";
    public static final String SIN_PRUEBAS = "00000000T";
    public static final String DE_BAJA = "87654321X";
    /** DNI con formato correcto que no está registrado. */
    public static final String NO_EXISTE = "11111111H";

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosOpinion() {
    }

    /** Versión simulada de {@code comprobar(dni)} de CU12 con los DNI de arriba. */
    public static final ComprobacionPaciente PACIENTES = dni -> switch (dni) {
        case PACIENTE, OTRO_PACIENTE, SIN_PRUEBAS -> EstadoPaciente.ACTIVO;
        case DE_BAJA -> EstadoPaciente.BAJA;
        default -> throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
    };

    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:opinion" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        cargarDatos(conexiones);
        return conexiones;
    }

    /** Inserta los tipos de prueba, solicitudes y pruebas de ejemplo en una base de datos con el esquema. */
    public static void cargarDatos(FabricaConexiones conexiones) {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES "
                    + "(1, 'Radiografía de tórax', 15), (2, 'Ecografía abdominal', 30)");
            st.executeUpdate("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                    + "justificacion, prioridad, fecha_solicitud, estado) VALUES "
                    + "(1, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Descartar neumonía', 'ORDINARIO', '2026-09-20 10:00:00', 'REALIZADA'), "
                    + "(2, '" + PACIENTE + "', 'medico2', 2, 'Dolor', 'Revisión', 'PREFERENTE', '2026-11-01 10:00:00', 'REALIZADA'), "
                    + "(3, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Control', 'ORDINARIO', '2026-11-02 10:00:00', 'CANCELADA'), "
                    + "(4, '" + OTRO_PACIENTE + "', 'medico1', 2, 'Dolor', 'Revisión', 'URGENTE', '2026-11-10 10:00:00', 'REALIZADA')");
            st.executeUpdate("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, fecha_hora_realizacion, "
                    + "observaciones, motivo_cancelacion, fecha_registro) VALUES "
                    + "(1, 1, '" + PACIENTE + "', 'medico1', 'REALIZADA', '2026-10-01 09:00:00', NULL, NULL, '2026-10-01 09:20:00'), "
                    + "(2, 2, '" + PACIENTE + "', 'medico2', 'REALIZADA', '2026-11-15 10:30:00', NULL, NULL, '2026-11-15 11:00:00'), "
                    + "(3, 3, '" + PACIENTE + "', 'medico1', 'CANCELADA', NULL, NULL, 'No acudió', '2026-11-16 09:00:00'), "
                    + "(4, 4, '" + OTRO_PACIENTE + "', 'medico1', 'REALIZADA', '2026-11-16 12:00:00', NULL, NULL, '2026-11-16 12:30:00')");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron cargar los datos de ejemplo", e);
        }
    }
}
