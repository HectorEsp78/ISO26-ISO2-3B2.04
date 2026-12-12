package es.uclm.esi.iso2.cliente.servicio;

import java.util.function.UnaryOperator;

/**
 * Crea el servicio de agendas con la misma configuración que el de pacientes ({@link FabricaServicio}):
 * {@code radiodiagnostico.modo}, {@code radiodiagnostico.host} y {@code radiodiagnostico.puerto}.
 *
 * <p>Como {@link FabricaServicioCitas}, pide primero el servicio de pacientes y usa el mismo
 * servidor (o el modo sin servidor) para las agendas.</p>
 */
public final class FabricaServicioAgendas {

    private FabricaServicioAgendas() {
    }

    /**
     * @throws IllegalArgumentException si el modo o el puerto no son válidos
     */
    public static ServicioAgendas crear(UnaryOperator<String> propiedades) {
        ServicioPacientes pacientes = FabricaServicio.crear(propiedades);
        if (pacientes instanceof ServicioPacientesSocket socket) {
            return new ServicioAgendasSocket(socket.host(), socket.puerto());
        }
        return ServicioAgendasEnMemoria.conDatosDeEjemplo();
    }
}
