package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Reglas de validación de CU16 «Generar informes operativos». Las usan el cliente, antes de enviar
 * la petición, y el servidor, que vuelve a comprobarlas (igual que en CU03).
 */
public final class ValidadorInformeOperativo {

    private ValidadorInformeOperativo() {
    }

    /**
     * Periodo del informe; las dos fechas son obligatorias y {@code hasta} puede ser futura.
     *
     * @return {@code CAMPO_OBLIGATORIO} con la primera fecha que falte (FA-01) o
     *         {@code CAMPO_NO_VALIDO} en {@code hasta} si es anterior a {@code desde} (FA-02)
     */
    public static Optional<ErrorCampo> validarPeriodo(LocalDate desde, LocalDate hasta) {
        if (desde == null) {
            return Optional.of(new ErrorCampo(ProtocoloInformesOperativos.CAMPO_DESDE, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (hasta == null) {
            return Optional.of(new ErrorCampo(ProtocoloInformesOperativos.CAMPO_HASTA, CodigoError.CAMPO_OBLIGATORIO));
        }
        if (hasta.isBefore(desde)) {
            return Optional.of(new ErrorCampo(ProtocoloInformesOperativos.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO));
        }
        return Optional.empty();
    }
}
