package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.EstadoPrueba;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.servidor.pruebas.DatosPrueba;
import es.uclm.esi.iso2.servidor.pruebas.IConsultaPruebas;
import es.uclm.esi.iso2.servidor.pruebas.PruebaException;

import java.util.Map;

/**
 * Consulta de pruebas simulada para las pruebas de CU09, sin base de datos de CU10:
 * las pruebas 1 y 2 están realizadas y son de MEDICO1, la 3 está cancelada y es de MEDICO1,
 * y la 4 está realizada y es de OTRO_MEDICO.
 */
public final class PruebasSimuladas implements IConsultaPruebas {

    private final Map<Long, DatosPrueba> pruebas = Map.of(
            1L, new DatosPrueba(1, "12345678Z", "MEDICO1", EstadoPrueba.REALIZADA),
            2L, new DatosPrueba(2, "X1234567L", "MEDICO1", EstadoPrueba.REALIZADA),
            3L, new DatosPrueba(3, "87654321X", "MEDICO1", EstadoPrueba.CANCELADA),
            4L, new DatosPrueba(4, "12345678Z", "OTRO_MEDICO", EstadoPrueba.REALIZADA));

    @Override
    public DatosPrueba obtenerPrueba(long idPrueba) {
        DatosPrueba prueba = pruebas.get(idPrueba);
        if (prueba == null) {
            throw new PruebaException(CodigoError.PRUEBA_NO_ENCONTRADA);
        }
        return prueba;
    }
}
