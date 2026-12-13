package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;

import java.util.List;

/**
 * Operaciones de CU04 que el cliente pide al servidor (DEC-140). Llevan el DNI/NIE del paciente
 * (identificación provisional hasta CU23, DEC-099) y lanzan {@link ExcepcionServicioOpinion} si el
 * servidor las rechaza o no se puede contactar con él.
 */
public interface ServicioOpinion {

    /** Flujo 6.1: pruebas realizadas del paciente, con si ya las ha valorado. */
    List<PruebaValorable> pruebasValorables(String dni);

    /**
     * Flujo 6.2: registra una incidencia.
     *
     * @param idPrueba prueba a la que se refiere, o {@code null}
     */
    IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia categoria, Long idPrueba,
            String descripcion);

    /** Flujo 6.3: registra la encuesta de una prueba. */
    EncuestaSatisfaccion registrarEncuesta(String dni, long idPrueba, int trato, int espera, int instalaciones,
            String comentario);
}
