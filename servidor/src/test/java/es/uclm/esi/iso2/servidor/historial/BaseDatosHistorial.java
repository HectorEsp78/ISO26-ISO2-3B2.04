package es.uclm.esi.iso2.servidor.historial;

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
 * Base de datos H2 en memoria para las pruebas de CU03, con el mismo esquema que MySQL y un
 * historial de ejemplo. Cada llamada a {@link #nueva()} crea una base de datos nueva.
 *
 * <p>Datos de ejemplo (las pruebas las crearía CU10 y los informes CU09; aquí se insertan
 * directamente):</p>
 * <ul>
 *   <li>Prueba 1 de {@link #PACIENTE}: Radiografía, realizada el 01/10/2026 09:00, informe FINALIZADO.</li>
 *   <li>Prueba 2 de {@link #PACIENTE}: Ecografía, realizada el 15/11/2026 10:30, informe en BORRADOR.</li>
 *   <li>Prueba 3 de {@link #PACIENTE}: CANCELADA (no sale en el historial).</li>
 *   <li>Prueba 4 de {@link #PACIENTE}: Radiografía, realizada el 20/11/2026 08:00, sin informe.</li>
 *   <li>Prueba 5 de {@link #OTRO_PACIENTE}: Ecografía, realizada el 16/11/2026 12:00.</li>
 *   <li>Prueba 6 de {@link #SIN_PRUEBAS}: ninguna; este paciente no tiene pruebas.</li>
 * </ul>
 */
public final class BaseDatosHistorial {

    public static final String PACIENTE = "12345678Z";
    public static final String OTRO_PACIENTE = "X1234567L";
    public static final String SIN_PRUEBAS = "00000000T";
    public static final String DE_BAJA = "87654321X";
    /** DNI con formato correcto que no está registrado. */
    public static final String NO_EXISTE = "11111111H";

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosHistorial() {
    }

    /** Versión simulada de {@code comprobar(dni)} de CU12 con los DNI de arriba. */
    public static final ComprobacionPaciente PACIENTES = dni -> switch (dni) {
        case PACIENTE, OTRO_PACIENTE, SIN_PRUEBAS -> EstadoPaciente.ACTIVO;
        case DE_BAJA -> EstadoPaciente.BAJA;
        default -> throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
    };

    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:historial" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        cargarDatos(conexiones);
        return conexiones;
    }

    static void cargarDatos(FabricaConexiones conexiones) {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES "
                    + "(1, 'Radiografía de tórax', 15), (2, 'Ecografía abdominal', 30)");
            st.executeUpdate("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                    + "justificacion, prioridad, fecha_solicitud, estado) VALUES "
                    + "(1, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Descartar neumonía', 'ORDINARIO', '2026-09-20 10:00:00', 'REALIZADA'), "
                    + "(2, '" + PACIENTE + "', 'medico2', 2, 'Dolor', 'Revisión', 'PREFERENTE', '2026-11-01 10:00:00', 'REALIZADA'), "
                    + "(3, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Control', 'ORDINARIO', '2026-11-02 10:00:00', 'CANCELADA'), "
                    + "(4, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Control', 'ORDINARIO', '2026-11-10 10:00:00', 'REALIZADA'), "
                    + "(5, '" + OTRO_PACIENTE + "', 'medico1', 2, 'Dolor', 'Revisión', 'URGENTE', '2026-11-10 10:00:00', 'REALIZADA')");
            st.executeUpdate("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, fecha_hora_realizacion, "
                    + "observaciones, motivo_cancelacion, fecha_registro) VALUES "
                    + "(1, 1, '" + PACIENTE + "', 'medico1', 'REALIZADA', '2026-10-01 09:00:00', 'Sin incidencias', NULL, '2026-10-01 09:20:00'), "
                    + "(2, 2, '" + PACIENTE + "', 'medico2', 'REALIZADA', '2026-11-15 10:30:00', NULL, NULL, '2026-11-15 11:00:00'), "
                    + "(3, 3, '" + PACIENTE + "', 'medico1', 'CANCELADA', NULL, NULL, 'No acudió', '2026-11-16 09:00:00'), "
                    + "(4, 4, '" + PACIENTE + "', 'medico1', 'REALIZADA', '2026-11-20 08:00:00', 'Repetir en 6 meses', NULL, '2026-11-20 08:30:00'), "
                    + "(5, 5, '" + OTRO_PACIENTE + "', 'medico1', 'REALIZADA', '2026-11-16 12:00:00', NULL, NULL, '2026-11-16 12:30:00')");
            st.executeUpdate("INSERT INTO informe (id, id_prueba, dni_paciente, id_medico, hallazgos, conclusion, estado, "
                    + "fecha_creacion, fecha_finalizacion) VALUES "
                    + "(1, 1, '" + PACIENTE + "', 'medico1', 'Campos pulmonares limpios', 'Normal', 'FINALIZADO', "
                    + "'2026-10-02 10:00:00', '2026-10-02 12:00:00'), "
                    + "(2, 2, '" + PACIENTE + "', 'medico2', 'Borrador', 'Sin terminar', 'BORRADOR', '2026-11-15 12:00:00', NULL)");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron cargar los datos de ejemplo", e);
        }
    }
}
