package es.uclm.esi.iso2.servidor.informes;

/**
 * Aviso al paciente cuando un informe queda finalizado (RN-06). Lo ofrecerá CU02 (DEC-069); hasta
 * entonces se usa {@link NotificadorSimulado}.
 */
public interface INotificador {

    /** Avisa al paciente de que tiene un informe disponible. Puede lanzar cualquier excepción. */
    void avisarInformeDisponible(String dniPaciente, long idInforme);
}
