package es.uclm.esi.iso2.servidor.red;

import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.Protocolo;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;
import es.uclm.esi.iso2.servidor.auditoria.AuditoriaException;
import es.uclm.esi.iso2.servidor.auditoria.IAuditoriaService;

import java.util.List;

public final class OperacionesAuditoria {

    private OperacionesAuditoria() {
    }

    public static void registrar(ManejadorPeticiones manejador, IAuditoriaService servicio) {
        manejador.registrar(ProtocoloAuditoria.CONSULTAR_ACTIVIDADES,
                a -> consultar(manejador, servicio, a, TipoAuditoria.ACTIVIDADES));
        manejador.registrar(ProtocoloAuditoria.CONSULTAR_ACCESOS_CLINICOS,
                a -> consultar(manejador, servicio, a, TipoAuditoria.ACCESOS_CLINICOS));
        manejador.registrar(ProtocoloAuditoria.OBTENER_EVENTO, a -> obtener(manejador, servicio, a));
    }

    private static String consultar(ManejadorPeticiones manejador, IAuditoriaService servicio,
            List<String> argumentos, TipoAuditoria tipo) {
        try {
            ProtocoloAuditoria.Consulta consulta = ProtocoloAuditoria.consultaDesdeArgumentos(argumentos);
            FiltroAuditoria filtro = consulta.filtro().conTipo(tipo);
            return ProtocoloAuditoria.respuestaPagina(servicio.consultar(manejador.sesionActual(), filtro,
                    consulta.pagina(), consulta.tamano()));
        } catch (ProtocoloAuditoria.CampoNoValidoException e) {
            return Protocolo.respuestaErrorConDetalle(CodigoError.CAMPO_NO_VALIDO, e.campo());
        } catch (AuditoriaException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }

    private static String obtener(ManejadorPeticiones manejador, IAuditoriaService servicio,
            List<String> argumentos) {
        if (argumentos.size() != 1) {
            throw new IllegalArgumentException("Se esperaba el identificador del evento");
        }
        try {
            String valor = argumentos.get(0).strip();
            if (valor.isEmpty()) {
                throw new AuditoriaException(CodigoError.CAMPO_OBLIGATORIO, ProtocoloAuditoria.CAMPO_ID_EVENTO);
            }
            long id = Long.parseLong(valor);
            return ProtocoloAuditoria.respuestaEvento(servicio.obtener(manejador.sesionActual(), id));
        } catch (NumberFormatException e) {
            return Protocolo.respuestaErrorConDetalle(CodigoError.CAMPO_NO_VALIDO,
                    ProtocoloAuditoria.CAMPO_ID_EVENTO);
        } catch (AuditoriaException e) {
            return Protocolo.respuestaErrorConDetalle(e.codigo(), e.detalle());
        }
    }
}
