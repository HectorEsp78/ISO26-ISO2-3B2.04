package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

import java.time.LocalDate;
import java.util.Optional;

/** Reglas de validación de CU19 (RN-08, FA-01 y FA-02). */
public final class ValidadorAuditoria {

    public static final int LONGITUD_MAXIMA_USUARIO = 20;

    private ValidadorAuditoria() {
    }

    /**
     * Valida los filtros de una consulta.
     *
     * @return el primer error encontrado, siempre con el nombre del campo del protocolo
     */
    public static Optional<ErrorCampo> validarFiltros(FiltroAuditoria filtro) {
        if (filtro == null || filtro.desde() == null) {
            return error(ProtocoloAuditoria.CAMPO_DESDE, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (filtro.hasta() == null) {
            return error(ProtocoloAuditoria.CAMPO_HASTA, CodigoError.CAMPO_OBLIGATORIO);
        }
        if (filtro.hasta().isBefore(filtro.desde())) {
            return error(ProtocoloAuditoria.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO);
        }
        if (filtro.usuario().length() > LONGITUD_MAXIMA_USUARIO) {
            return error(ProtocoloAuditoria.CAMPO_USUARIO, CodigoError.CAMPO_NO_VALIDO);
        }
        return Optional.empty();
    }

    /** Filtros por defecto: últimos 30 días, todas las actividades. */
    public static FiltroAuditoria porDefecto(LocalDate hoy) {
        LocalDate hasta = hoy == null ? LocalDate.now() : hoy;
        return new FiltroAuditoria(hasta.minusDays(30), hasta, "", "", "", "", null, TipoAuditoria.ACTIVIDADES);
    }

    private static Optional<ErrorCampo> error(String campo, CodigoError codigo) {
        return Optional.of(new ErrorCampo(campo, codigo));
    }
}
