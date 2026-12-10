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
 * Base de datos H2 (modo MySQL, DEC-093) para las pruebas cruzadas de CU03. Tiene el mismo esquema
 * que producción y datos pensados para los valores límite de hora: cada llamada a {@link #nueva()}
 * crea una base nueva.
 *
 * <p>Pruebas de {@link #PACIENTE}:</p>
 * <ul>
 *   <li>1: Radiografía, REALIZADA el 01/10/2026 a las 00:00:00, informe FINALIZADO.</li>
 *   <li>2: Ecografía, REALIZADA el 31/10/2026 a las 23:59:59, informe en BORRADOR.</li>
 *   <li>3: Radiografía, REALIZADA el 01/11/2026 a las 00:00:00, sin informe ni observaciones.</li>
 *   <li>4: CANCELADA (no sale en el historial).</li>
 * </ul>
 * <p>Prueba 5: REALIZADA de {@link #OTRO_PACIENTE}. {@link #SIN_PRUEBAS} no tiene ninguna.</p>
 */
public final class BaseDatosHistorialPruebasCU03 {

    public static final String PACIENTE = "12345678Z";
    public static final String OTRO_PACIENTE = "X1234567L";
    public static final String SIN_PRUEBAS = "00000000T";
    public static final String DE_BAJA = "87654321X";
    /** DNI con formato y letra correctos que no está registrado. */
    public static final String NO_EXISTE = "11111111H";

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosHistorialPruebasCU03() {
    }

    /** Sustituye a la comprobación de CU12 con los pacientes de arriba. */
    public static final ComprobacionPaciente PACIENTES = dni -> switch (dni) {
        case PACIENTE, OTRO_PACIENTE, SIN_PRUEBAS -> EstadoPaciente.ACTIVO;
        case DE_BAJA -> EstadoPaciente.BAJA;
        default -> throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
    };

    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:historialcu03cruzadas" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        cargarDatos(conexiones);
        return conexiones;
    }

    /** Inserta los datos de las pruebas; la usa también la prueba de integración con el servidor completo. */
    public static void cargarDatos(FabricaConexiones conexiones) {
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO tipo_prueba (id, nombre, duracion_minutos) VALUES "
                    + "(1, 'Radiografía de tórax', 15), (2, 'Ecografía abdominal', 30)");
            st.executeUpdate("INSERT INTO solicitud (id, dni_paciente, id_medico, id_tipo_prueba, indicacion_clinica, "
                    + "justificacion, prioridad, fecha_solicitud, estado) VALUES "
                    + "(1, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Descartar neumonía', 'ORDINARIO', '2026-09-20 10:00:00', 'REALIZADA'), "
                    + "(2, '" + PACIENTE + "', 'medico2', 2, 'Dolor', 'Revisión', 'PREFERENTE', '2026-10-20 10:00:00', 'REALIZADA'), "
                    + "(3, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Control', 'ORDINARIO', '2026-10-25 10:00:00', 'REALIZADA'), "
                    + "(4, '" + PACIENTE + "', 'medico1', 1, 'Tos', 'Control', 'ORDINARIO', '2026-11-02 10:00:00', 'CANCELADA'), "
                    + "(5, '" + OTRO_PACIENTE + "', 'medico1', 2, 'Dolor', 'Revisión', 'URGENTE', '2026-10-10 10:00:00', 'REALIZADA')");
            st.executeUpdate("INSERT INTO prueba (id, id_solicitud, dni_paciente, id_medico, estado, fecha_hora_realizacion, "
                    + "observaciones, motivo_cancelacion, fecha_registro) VALUES "
                    + "(1, 1, '" + PACIENTE + "', 'medico1', 'REALIZADA', '2026-10-01 00:00:00', 'Sin incidencias', NULL, '2026-10-01 00:20:00'), "
                    + "(2, 2, '" + PACIENTE + "', 'medico2', 'REALIZADA', '2026-10-31 23:59:59', NULL, NULL, '2026-11-01 00:10:00'), "
                    + "(3, 3, '" + PACIENTE + "', 'medico1', 'REALIZADA', '2026-11-01 00:00:00', NULL, NULL, '2026-11-01 00:30:00'), "
                    + "(4, 4, '" + PACIENTE + "', 'medico1', 'CANCELADA', NULL, NULL, 'No acudió', '2026-11-16 09:00:00'), "
                    + "(5, 5, '" + OTRO_PACIENTE + "', 'medico1', 'REALIZADA', '2026-10-15 12:00:00', NULL, NULL, '2026-10-15 12:30:00')");
            st.executeUpdate("INSERT INTO informe (id, id_prueba, dni_paciente, id_medico, hallazgos, conclusion, estado, "
                    + "fecha_creacion, fecha_finalizacion) VALUES "
                    + "(1, 1, '" + PACIENTE + "', 'medico1', 'Campos pulmonares limpios', 'Normal', 'FINALIZADO', "
                    + "'2026-10-02 10:00:00', '2026-10-02 12:00:00'), "
                    + "(2, 2, '" + PACIENTE + "', 'medico2', 'Texto del borrador', 'Sin terminar', 'BORRADOR', "
                    + "'2026-11-01 09:00:00', NULL)");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron cargar los datos de ejemplo", e);
        }
    }
}
