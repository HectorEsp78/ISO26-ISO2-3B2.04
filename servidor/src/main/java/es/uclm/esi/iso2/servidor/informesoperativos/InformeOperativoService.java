package es.uclm.esi.iso2.servidor.informesoperativos;

import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.dominio.TipoPrueba;
import es.uclm.esi.iso2.comun.dominio.ValidadorInformeOperativo;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloInformesOperativos;
import es.uclm.esi.iso2.servidor.citas.ICitaService;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * Informes operativos de CU16 (DEC-126): valida los criterios, pide los datos a
 * {@link IInformeOperativoDAO} y los pasa a {@link CalculadoraInformes}.
 *
 * <p>Los recursos y los tipos de prueba se obtienen de CU13, que incluye los tipos inactivos.</p>
 */
public class InformeOperativoService implements IInformeOperativoService {

    private final IInformeOperativoDAO dao;
    private final ICitaService citas;
    private final Clock reloj;

    /**
     * @param reloj da el día actual, hasta el que esperan las entradas sin asignar (RN-08)
     */
    public InformeOperativoService(IInformeOperativoDAO dao, ICitaService citas, Clock reloj) {
        this.dao = dao;
        this.citas = citas;
        this.reloj = reloj;
    }

    @Override
    public List<LineaOcupacion> ocupacion(LocalDate desde, LocalDate hasta, Integer idRecurso) {
        comprobarPeriodo(desde, hasta);
        List<Recurso> recursos = filtrar(citas.listarRecursos(), Recurso::id, idRecurso,
                ProtocoloInformesOperativos.CAMPO_RECURSO);
        return CalculadoraInformes.ocupacion(recursos, dao.franjas(desde, hasta, idRecurso),
                dao.citasNoCanceladas(desde, hasta, idRecurso));
    }

    @Override
    public List<LineaEsperas> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        comprobarPeriodo(desde, hasta);
        List<TipoPrueba> tipos = tiposPrueba(idTipoPrueba);
        return CalculadoraInformes.esperas(tipos, dao.entradasEspera(desde, hasta, idTipoPrueba),
                LocalDate.now(reloj));
    }

    @Override
    public List<LineaCancelaciones> cancelaciones(LocalDate desde, LocalDate hasta, Integer idTipoPrueba) {
        comprobarPeriodo(desde, hasta);
        List<TipoPrueba> tipos = tiposPrueba(idTipoPrueba);
        return CalculadoraInformes.cancelaciones(tipos, dao.motivosCitas(desde, hasta, idTipoPrueba));
    }

    private List<TipoPrueba> tiposPrueba(Integer idTipoPrueba) {
        return filtrar(citas.listarTiposPrueba(), TipoPrueba::id, idTipoPrueba,
                ProtocoloInformesOperativos.CAMPO_TIPO_PRUEBA);
    }

    private static void comprobarPeriodo(LocalDate desde, LocalDate hasta) {
        ValidadorInformeOperativo.validarPeriodo(desde, hasta).ifPresent(e -> {
            throw new InformeOperativoException(e.codigo(), e.campo());
        });
    }

    /**
     * Todos los elementos si el filtro es {@code null}, o solo el elegido.
     *
     * @throws InformeOperativoException {@code CAMPO_NO_VALIDO} si el elegido no existe (FA-03 y FA-04)
     */
    private static <T> List<T> filtrar(List<T> elementos, ToIntFunction<T> id, Integer filtro, String campo) {
        if (filtro == null) {
            return elementos;
        }
        List<T> elegido = elementos.stream().filter(e -> id.applyAsInt(e) == filtro).toList();
        if (elegido.isEmpty()) {
            throw new InformeOperativoException(CodigoError.CAMPO_NO_VALIDO, campo);
        }
        return elegido;
    }
}
