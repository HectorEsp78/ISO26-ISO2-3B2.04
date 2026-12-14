package es.uclm.esi.iso2.servidor.opiniones;

import es.uclm.esi.iso2.comun.dominio.CategoriaIncidencia;
import es.uclm.esi.iso2.comun.dominio.EncuestaSatisfaccion;
import es.uclm.esi.iso2.comun.dominio.IncidenciaPaciente;
import es.uclm.esi.iso2.comun.dominio.PruebaValorable;

import java.util.List;

/**
 * Operaciones de CU04 «Registrar incidencias y encuestas» (DEC-139). Reciben el DNI/NIE del
 * paciente que las hace, que lo identifica hasta que exista CU23 (DEC-099). Los errores se lanzan
 * como {@link OpinionException}.
 */
public interface IOpinionService {

    /**
     * Flujo 6.1: pruebas realizadas del paciente, de la más reciente a la más antigua, con si ya ha
     * enviado la encuesta de cada una.
     */
    List<PruebaValorable> listarPruebasValorables(String dni);

    /**
     * Flujo 6.2: registra una incidencia del paciente.
     *
     * @param categoria   obligatoria
     * @param idPrueba    prueba realizada del propio paciente a la que se refiere, o {@code null}
     * @param descripcion obligatoria, hasta 500 caracteres
     * @throws OpinionException {@code PRUEBA_NO_ENCONTRADA} si la prueba no existe, no está realizada o
     *                          es de otro paciente (no se dice cuál de las tres, DEC-102)
     */
    IncidenciaPaciente registrarIncidencia(String dni, CategoriaIncidencia categoria, Long idPrueba,
            String descripcion);

    /**
     * Flujo 6.3: registra la encuesta de satisfacción de una prueba realizada del paciente.
     *
     * @param trato         de 1 a 5
     * @param espera        de 1 a 5
     * @param instalaciones de 1 a 5
     * @param comentario    opcional, hasta 500 caracteres
     * @throws OpinionException {@code PRUEBA_NO_ENCONTRADA} si la prueba no existe, no está realizada o
     *                          es de otro paciente; {@code ENCUESTA_YA_EXISTE} si ya la valoró
     */
    EncuestaSatisfaccion registrarEncuesta(String dni, long idPrueba, Integer trato, Integer espera,
            Integer instalaciones, String comentario);
}
