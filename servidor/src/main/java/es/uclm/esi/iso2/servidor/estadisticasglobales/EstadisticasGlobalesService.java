package es.uclm.esi.iso2.servidor.estadisticasglobales;

import es.uclm.esi.iso2.comun.dominio.LineaEsperasMedico;
import es.uclm.esi.iso2.comun.dominio.LineaSolicitudesMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoMedico;
import es.uclm.esi.iso2.comun.dominio.LineaUsoRecurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorInformeOperativo;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloEstadisticas;
import es.uclm.esi.iso2.servidor.citas.ICitaService;
import es.uclm.esi.iso2.servidor.estadisticas.CalculadoraEstadisticas;
import es.uclm.esi.iso2.servidor.estadisticas.EstadisticasException;
import es.uclm.esi.iso2.servidor.estadisticas.IEstadisticasDAO;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Servicio de CU21 (DEC-133 y DEC-134). Aplica las reglas de cálculo de CU11
 * ({@link CalculadoraEstadisticas}) a las solicitudes de todos los médicos, sin cambiarlas (RN-08), y
 * añade el uso por médico. Solo lee datos y no devuelve datos de los pacientes (RN-07).
 *
 * <p>Los tipos de prueba y los recursos son los de CU13 y el periodo se valida con la regla de CU16.</p>
 */
public class EstadisticasGlobalesService implements IEstadisticasGlobalesService {

    private final IEstadisticasDAO datos;
    private final IUsoMedicosDAO medicos;
    private final ICitaService citas;
    private final Clock reloj;

    public EstadisticasGlobalesService(IEstadisticasDAO datos, IUsoMedicosDAO medicos, ICitaService citas,
                                       Clock reloj) {
        this.datos = datos;
        this.medicos = medicos;
        this.citas = citas;
        this.reloj = reloj;
    }

    @Override
    public List<LineaSolicitudesMedico> solicitudes(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        List<TipoPrueba> tipos = comprobar(desde, hasta, idTipoPrueba);
        return CalculadoraEstadisticas.solicitudes(tipos, datos.solicitudes(null, desde, hasta, idTipoPrueba));
    }

    @Override
    public List<LineaEsperasMedico> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        List<TipoPrueba> tipos = comprobar(desde, hasta, idTipoPrueba);
        return CalculadoraEstadisticas.esperas(tipos, datos.solicitudes(null, desde, hasta, idTipoPrueba),
                LocalDate.now(reloj));
    }

    @Override
    public List<LineaUsoRecurso> recursos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        comprobar(desde, hasta, idTipoPrueba);
        return CalculadoraEstadisticas.recursos(citas.listarRecursos(),
                datos.solicitudes(null, desde, hasta, idTipoPrueba));
    }

    @Override
    public List<LineaUsoMedico> medicos(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        comprobar(desde, hasta, idTipoPrueba);
        return medicos.usoMedicos(desde, hasta, idTipoPrueba);
    }

    /** Valida el periodo y el tipo de prueba (FA-01 a FA-03) y devuelve los tipos que entran en la estadística. */
    private List<TipoPrueba> comprobar(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        ValidadorInformeOperativo.validarPeriodo(desde, hasta).ifPresent(e -> {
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
