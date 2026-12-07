package es.uclm.esi.iso2.servidor.informes;

/** Versión simulada del aviso al paciente: solo lo registra en el log (DEC-069). */
public final class NotificadorSimulado implements INotificador {

    private static final System.Logger LOG = System.getLogger(NotificadorSimulado.class.getName());

    @Override
    public void avisarInformeDisponible(String dniPaciente, long idInforme) {
        LOG.log(System.Logger.Level.INFO, "Aviso simulado al paciente {0}: informe {1} disponible",
                dniPaciente, idInforme);
    }
}
