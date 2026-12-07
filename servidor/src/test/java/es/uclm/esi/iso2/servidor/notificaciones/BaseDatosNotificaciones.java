package es.uclm.esi.iso2.servidor.notificaciones;

import es.uclm.esi.iso2.comun.dominio.EstadoPaciente;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.citas.ComprobacionPaciente;
import es.uclm.esi.iso2.servidor.pacientes.PacienteException;
import es.uclm.esi.iso2.servidor.persistencia.FabricaConexiones;
import es.uclm.esi.iso2.servidor.persistencia.ScriptSql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Apoyo para las pruebas de CU02: base de datos H2 en memoria con el mismo esquema que MySQL
 * (DEC-093), un reloj fijo, la comprobación de pacientes simulada y un canal que puede fallar.
 *
 * <p>Tipos de prueba de ejemplo: 1 «Radiografía de tórax» con {@code No requiere preparación} (como el
 * catálogo real de CU06), 2 «Resonancia magnética» con preparación, 3 «Ecografía abdominal» con
 * preparación vacía y 4 «Tomografía» con preparación {@code NULL}.</p>
 */
public final class BaseDatosNotificaciones {

    public static final String PACIENTE = "12345678Z";
    public static final String OTRO_PACIENTE = "X1234567L";
    public static final String DE_BAJA = "87654321X";
    /** DNI con formato correcto que no está registrado. */
    public static final String NO_EXISTE = "11111111H";

    public static final String PREPARACION_RESONANCIA = "Acudir en ayunas y sin objetos metálicos";

    /** Momento fijo en que «ocurren» las revisiones de las pruebas. */
    public static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 10, 10, 0);
    public static final Clock RELOJ = Clock.fixed(AHORA.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);

    private static final AtomicInteger CONTADOR = new AtomicInteger();

    private BaseDatosNotificaciones() {
    }

    /** Versión simulada de {@code comprobar(dni)} de CU12 con los DNI de arriba. */
    public static final ComprobacionPaciente PACIENTES = dni -> switch (dni) {
        case PACIENTE, OTRO_PACIENTE -> EstadoPaciente.ACTIVO;
        case DE_BAJA -> EstadoPaciente.BAJA;
        default -> throw new PacienteException(CodigoError.PACIENTE_NO_ENCONTRADO);
    };

    /** Base de datos nueva con el esquema, los tipos de prueba y un recurso. */
    public static FabricaConexiones nueva() {
        String url = "jdbc:h2:mem:notificaciones" + CONTADOR.incrementAndGet() + ";MODE=MySQL;DB_CLOSE_DELAY=-1";
        FabricaConexiones conexiones = FabricaConexiones.jdbc(url, "sa", "");
        ScriptSql.ejecutar(conexiones, "/sql/01_esquema.sql");
        try (Connection c = conexiones.abrir(); Statement st = c.createStatement()) {
            st.executeUpdate("INSERT INTO tipo_prueba (id, nombre, duracion_minutos, preparacion) VALUES "
                    + "(1, 'Radiografía de tórax', 15, 'No requiere preparación'), "
                    + "(2, 'Resonancia magnética', 45, '" + PREPARACION_RESONANCIA + "'), "
                    + "(3, 'Ecografía abdominal', 30, ''), "
                    + "(4, 'Tomografía', 30, NULL)");
            st.executeUpdate("INSERT INTO recurso (id, nombre) VALUES (1, 'Sala 1')");
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron cargar los datos de ejemplo", e);
        }
        return conexiones;
    }

    /** Inserta una cita {@code PROGRAMADA} y devuelve su id. */
    public static long insertarCita(FabricaConexiones conexiones, String dni, int idTipoPrueba,
            LocalDateTime inicio) {
        return insertarCita(conexiones, dni, idTipoPrueba, inicio, "PROGRAMADA");
    }

    /** Inserta una cita (30 minutos de duración, recurso 1) con el estado indicado y devuelve su id. */
    public static long insertarCita(FabricaConexiones conexiones, String dni, int idTipoPrueba,
            LocalDateTime inicio, String estado) {
        String sql = "INSERT INTO cita (dni_paciente, id_tipo_prueba, id_recurso, inicio, fin, duracion_minutos, "
                + "estado) VALUES (?, ?, 1, ?, ?, 30, ?)";
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dni);
            ps.setInt(2, idTipoPrueba);
            ps.setObject(3, inicio);
            ps.setObject(4, inicio.plusMinutes(30));
            ps.setString(5, estado);
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                claves.next();
                return claves.getLong(1);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo insertar la cita", e);
        }
    }

    /** Cambia el estado de una cita (por ejemplo, la cancela después de generar su aviso). */
    public static void cambiarEstadoCita(FabricaConexiones conexiones, long idCita, String estado) {
        try (Connection c = conexiones.abrir();
             PreparedStatement ps = c.prepareStatement("UPDATE cita SET estado = ? WHERE id = ?")) {
            ps.setString(1, estado);
            ps.setLong(2, idCita);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudo cambiar la cita", e);
        }
    }

    /** Canal de pruebas: guarda lo que envía y puede fallar un número de veces o siempre. */
    public static final class CanalDePrueba implements ICanalNotificacion {

        public final List<Notificacion> enviadas = new ArrayList<>();
        /** Cuántas veces se ha llamado a {@code enviar}, también las que han fallado. */
        public int llamadas;
        /** Fallos que quedan por provocar; {@code -1} para fallar siempre. */
        public int fallosPendientes;
        /** Si es {@code true}, el fallo es una excepción inesperada y no una de negocio. */
        public boolean fallosInesperados;

        @Override
        public void enviar(Notificacion notificacion) {
            llamadas++;
            if (fallosPendientes != 0) {
                if (fallosPendientes > 0) {
                    fallosPendientes--;
                }
                throw fallosInesperados ? new NullPointerException("fallo inesperado")
                        : new IllegalStateException("canal no disponible");
            }
            enviadas.add(notificacion);
        }

        public void fallarSiempre() {
            fallosPendientes = -1;
        }
    }
}
