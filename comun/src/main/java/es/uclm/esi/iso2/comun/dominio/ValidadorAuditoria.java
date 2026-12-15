package es.uclm.esi.iso2.comun.dominio;

import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

/** Reglas de validación de CU19 (RN-08, FA-01, FA-02 y FA-03). */
public final class ValidadorAuditoria {

    public static final int LONGITUD_MAXIMA_USUARIO = 20;

    /** Las consultas de CU19 no están en el catálogo, pero sus intentos denegados sí se registran (FA-05). */
    private static final Set<String> OPERACIONES_CU19 = Set.of(ProtocoloAuditoria.CONSULTAR_ACTIVIDADES,
            ProtocoloAuditoria.CONSULTAR_ACCESOS_CLINICOS, ProtocoloAuditoria.OBTENER_EVENTO);
    private static final String MODULO = "CU(0[1-9]|1\\d|2[0-4])";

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
        if (!existeOperacion(filtro.operacion()) || !existeModulo(filtro.modulo())) {
            return error(ProtocoloAuditoria.CAMPO_OPERACION, CodigoError.CAMPO_NO_VALIDO);
        }
        return Optional.empty();
    }

    private static boolean existeOperacion(String operacion) {
        return operacion.isEmpty() || CatalogoAuditoria.esAuditada(operacion) || OPERACIONES_CU19.contains(operacion);
    }

    private static boolean existeModulo(String modulo) {
        return modulo.isEmpty() || modulo.matches(MODULO);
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
