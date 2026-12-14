package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloConfiguracion;

import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Reglas del horario general del centro de CU17 (DEC-148). Las usan el cliente, antes de enviar, y
 * el servidor.
 *
 * <p>Un día tiene hasta {@value #MAX_TRAMOS} tramos, escritos en múltiplos de 5 minutos, con la
 * apertura anterior al cierre y sin solaparse entre sí. Dos tramos que solo se tocan (uno cierra a
 * la hora a la que abre el siguiente) no se solapan. Un día sin tramos es un día cerrado.</p>
 */
public final class ValidadorHorario {

    public static final int MAX_TRAMOS = 4;
    public static final int PRIMER_DIA = 1;
    public static final int ULTIMO_DIA = 7;
    /** Las horas del horario son múltiplos de este número de minutos. */
    public static final int PASO_MINUTOS = 5;

    private ValidadorHorario() {
    }

    /** El día va de 1 (lunes) a 7 (domingo). */
    public static Optional<ErrorCampo> validarDia(Integer dia) {
        if (dia == null) {
            return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_DIA, CodigoError.CAMPO_OBLIGATORIO));
        }
        return dia < PRIMER_DIA || dia > ULTIMO_DIA
                ? Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_DIA, CodigoError.CAMPO_NO_VALIDO))
                : Optional.empty();
    }

    /**
     * Valida los tramos de un día. Primero comprueba el formato de cada tramo (obligatorios, minutos
     * en múltiplos de 5, apertura anterior al cierre) y el número de tramos; después, que no se
     * solapen ({@link CodigoError#HORARIO_SOLAPADO}).
     *
     * @param tramos los tramos del día; una lista vacía cierra el día
     */
    public static Optional<ErrorCampo> validarTramos(List<TramoHorario> tramos) {
        if (tramos == null) {
            return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_TRAMOS, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (tramos.size() > MAX_TRAMOS) {
            return noValido();
        }
        for (TramoHorario tramo : tramos) {
            if (tramo == null || tramo.apertura() == null || tramo.cierre() == null) {
                return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_TRAMOS, CodigoError.CAMPO_OBLIGATORIO));
            }
            if (!esHoraValida(tramo.apertura()) || !esHoraValida(tramo.cierre())
                    || !tramo.apertura().isBefore(tramo.cierre())) {
                return noValido();
            }
        }
        List<TramoHorario> ordenados = tramos.stream().sorted(Comparator.comparing(TramoHorario::apertura)).toList();
        for (int i = 1; i < ordenados.size(); i++) {
            if (ordenados.get(i).apertura().isBefore(ordenados.get(i - 1).cierre())) {
                return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_TRAMOS, CodigoError.HORARIO_SOLAPADO));
            }
        }
        return Optional.empty();
    }

    /** Valida el día y después sus tramos. */
    public static Optional<ErrorCampo> validarHorarioDia(Integer dia, List<TramoHorario> tramos) {
        Optional<ErrorCampo> error = validarDia(dia);
        return error.isPresent() ? error : validarTramos(tramos);
    }

    private static boolean esHoraValida(LocalTime hora) {
        return hora.getSecond() == 0 && hora.getNano() == 0 && hora.getMinute() % PASO_MINUTOS == 0;
    }

    private static Optional<ErrorCampo> noValido() {
        return Optional.of(new ErrorCampo(ProtocoloConfiguracion.CAMPO_TRAMOS, CodigoError.CAMPO_NO_VALIDO));
    }
}
