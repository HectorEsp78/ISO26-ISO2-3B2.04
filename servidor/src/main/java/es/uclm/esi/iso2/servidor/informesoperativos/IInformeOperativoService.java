package es.uclm.esi.iso2.servidor.informesoperativos;

import es.uclm.esi.iso2.comun.dominio.LineaCancelaciones;
import es.uclm.esi.iso2.comun.dominio.LineaEsperas;
import es.uclm.esi.iso2.comun.dominio.LineaOcupacion;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU16 «Generar informes operativos» (DEC-126). Son de solo lectura.
 *
 * <p>En las tres, {@code desde} y {@code hasta} son obligatorias e incluyen el día completo, y el
 * filtro {@code null} no restringe. Los errores se lanzan como {@link InformeOperativoException}:
 * {@code CAMPO_OBLIGATORIO} si falta una fecha (FA-01) y {@code CAMPO_NO_VALIDO} si el periodo está
 * invertido (FA-02) o el filtro no existe (FA-03 y FA-04).</p>
 */
public interface IInformeOperativoService {

    /** Ocupación de las agendas: una línea por recurso, también si no tiene agenda. */
    List<LineaOcupacion> ocupacion(LocalDate desde, LocalDate hasta, Integer idRecurso);

    /** Tiempos de espera por tipo de prueba y prioridad; solo las líneas con datos. */
    List<LineaEsperas> esperas(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);

    /** Cancelaciones por tipo de prueba; solo los tipos con citas en el periodo. */
    List<LineaCancelaciones> cancelaciones(LocalDate desde, LocalDate hasta, Integer idTipoPrueba);
}
