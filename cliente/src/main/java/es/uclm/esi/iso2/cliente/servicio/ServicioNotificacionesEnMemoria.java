package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.EstadoNotificacion;
import es.uclm.esi.iso2.comun.dominio.Notificacion;
import es.uclm.esi.iso2.comun.dominio.Paciente;
import es.uclm.esi.iso2.comun.dominio.TipoNotificacion;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloNotificaciones;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Notificaciones simuladas en memoria, para probar el cliente sin servidor (modo {@code memoria},
 * DEC-059). Aplica las mismas reglas que el servidor: el DNI es obligatorio, cada paciente solo ve
 * las suyas (RN-07) y abrir una la marca como {@code LEIDA}.
 */
public class ServicioNotificacionesEnMemoria implements ServicioNotificaciones {

    /** Paciente de ejemplo con tres notificaciones. */
    public static final String PACIENTE_EJEMPLO = "12345678Z";
    /** Paciente de ejemplo sin notificaciones. */
    public static final String PACIENTE_SIN_NOTIFICACIONES = "X1234567L";

    private final Map<String, List<Notificacion>> notificaciones = new HashMap<>();
    private final Clock reloj;

    public ServicioNotificacionesEnMemoria(Map<String, List<Notificacion>> notificaciones, Clock reloj) {
        notificaciones.forEach((dni, lista) -> this.notificaciones.put(dni, new ArrayList<>(lista)));
        this.reloj = reloj;
    }

    /** Datos de ejemplo para el modo sin servidor. */
    public static ServicioNotificacionesEnMemoria conDatosDeEjemplo() {
        LocalDateTime base = LocalDateTime.of(2026, 12, 7, 9, 0);
        Notificacion informe = new Notificacion(1, PACIENTE_EJEMPLO, TipoNotificacion.INFORME_DISPONIBLE, 10,
                "Informe disponible", "Ya está disponible el informe de una de tus pruebas. Puedes consultarlo en "
                        + "«Mi historial de pruebas».", EstadoNotificacion.ENVIADA, 1, base.minusDays(1),
                base.minusDays(1), null);
        Notificacion recordatorio = new Notificacion(2, PACIENTE_EJEMPLO, TipoNotificacion.RECORDATORIO_CITA, 20,
                "Recordatorio de tu cita", "Mañana tienes una Resonancia magnética el 08/12/2026 a las 10:30.",
                EstadoNotificacion.ENVIADA, 1, base, base, null);
        Notificacion preparacion = new Notificacion(3, PACIENTE_EJEMPLO, TipoNotificacion.PREPARACION_PRUEBA, 20,
                "Preparación de tu prueba", "Acude en ayunas desde 6 horas antes y sin objetos metálicos.",
                EstadoNotificacion.LEIDA, 1, base.minusHours(2), base.minusHours(2), base.minusHours(1));
        return new ServicioNotificacionesEnMemoria(Map.of(PACIENTE_EJEMPLO, List.of(informe, recordatorio, preparacion),
                PACIENTE_SIN_NOTIFICACIONES, List.of()), Clock.systemDefaultZone());
    }

    @Override
    public List<Notificacion> listar(String dni) {
        List<Notificacion> lista = new ArrayList<>(delPaciente(dni));
        lista.sort(Comparator.comparing(Notificacion::fechaCreacion).reversed()
                .thenComparing(Comparator.comparingLong(Notificacion::id).reversed()));
        return lista;
    }

    @Override
    public Notificacion abrir(String dni, long idNotificacion) {
        List<Notificacion> propias = delPaciente(dni);
        for (int i = 0; i < propias.size(); i++) {
            Notificacion n = propias.get(i);
            if (n.id() == idNotificacion) {
                if (n.estado() != EstadoNotificacion.LEIDA) {
                    n = n.leida(LocalDateTime.now(reloj));
                    propias.set(i, n);
                }
                return n;
            }
        }
        throw new ExcepcionNotificaciones(CodigoError.NOTIFICACION_NO_ENCONTRADA);
    }

    /** Lista modificable del paciente (vacía si no tiene); el DNI es obligatorio. */
    private List<Notificacion> delPaciente(String dni) {
        if (dni == null || dni.isBlank()) {
            throw new ExcepcionNotificaciones(CodigoError.CAMPO_OBLIGATORIO, ProtocoloNotificaciones.CAMPO_DNI, null);
        }
        return notificaciones.computeIfAbsent(Paciente.normalizarDni(dni), k -> new ArrayList<>());
    }
}
