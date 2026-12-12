package es.uclm.esi.iso2.servidor.estadisticas;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorEstadisticas;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.servidor.citas.ICitaService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Estadísticas del médico de CU11 (DEC-130): valida la consulta, pide las solicitudes a
 * {@link IEstadisticasDAO} y las pasa a {@link CalculadoraEstadisticas}.
 *
 * <p>Los tipos de prueba y los recursos se obtienen de CU13 ({@link ICitaService}), sin
 * modificarlo; incluye los tipos inactivos, que pueden tener solicitudes antiguas.</p>
 */
public class EstadisticasService implements IEstadisticasService {

    private final IEstadisticasDAO dao;
    private final ICitaService citas;
    private final Clock reloj;

    /**
     * @param reloj da el día actual, hasta el que esperan las solicitudes sin cita (RN-03)
     */
    public EstadisticasService(IEstadisticasDAO dao, ICitaService citas, Clock reloj) {
        this.dao = dao;
        this.citas = citas;
        this.reloj = reloj;
    }

    @Override
    public List<LineaSolicitudesMedico> solicitudes(String idMedico, LocalDate desde, LocalDate hasta,
                                                    Integer idTipoPrueba) {
        List<TipoPrueba> tipos = comprobar(idMedico, desde, hasta, idTipoPrueba);
        return CalculadoraEstadisticas.solicitudes(tipos, leer(idMedico, desde, hasta, idTipoPrueba));
    }

    @Override
    public List<LineaEsperasMedico> esperas(String idMedico, LocalDate desde, LocalDate hasta,
                                            Integer idTipoPrueba) {
        List<TipoPrueba> tipos = comprobar(idMedico, desde, hasta, idTipoPrueba);
        return CalculadoraEstadisticas.esperas(tipos, leer(idMedico, desde, hasta, idTipoPrueba),
                LocalDate.now(reloj));
    }

    @Override
    public List<LineaUsoRecurso> recursos(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        comprobar(idMedico, desde, hasta, idTipoPrueba);
        return CalculadoraEstadisticas.recursos(citas.listarRecursos(), leer(idMedico, desde, hasta, idTipoPrueba));
    }

    private List<DatoSolicitudMedico> leer(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        return dao.solicitudes(idMedico.strip(), desde, hasta, idTipoPrueba);
    }

    /**
     * Valida la consulta antes de leer nada.
     *
     * @return todos los tipos de prueba, o solo el elegido
     * @throws EstadisticasException con el primer campo que falla
     */
    private List<TipoPrueba> comprobar(String idMedico, LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        ValidadorEstadisticas.validar(idMedico, desde, hasta).ifPresent(e -> {
            throw new EstadisticasException(e.codigo(), e.campo());
        });
        List<TipoPrueba> tipos = citas.listarTiposPrueba();
        if (idTipoPrueba == null) {
            return tipos;
        }
        List<TipoPrueba> elegido = tipos.stream().filter(t -> t.id() == idTipoPrueba).toList();
        if (elegido.isEmpty()) {
            throw new EstadisticasException(CodigoError.CAMPO_NO_VALIDO, ProtocoloEstadisticas.CAMPO_TIPO_PRUEBA);
        }
        return elegido;
    }
}
