package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;

import java.time.LocalDate;
import java.util.List;

/**
 * Operaciones de CU09 que ofrece el servidor (DEC-069). El resto del sistema solo depende de esta
 * interfaz. Todas lanzan {@link InformeException} con un código de la DEC-070 si no se pueden hacer.
 */
public interface IInformeService {

    /** Crea un informe {@code BORRADOR} de una prueba realizada (RN-01 a RN-04). */
    Informe crearInforme(String idMedico, Long idPrueba, String hallazgos, String conclusion);

    /** Cambia hallazgos y conclusión de un informe {@code BORRADOR} (RN-05). */
    Informe editarInforme(String idMedico, Long idInforme, String hallazgos, String conclusion);

    /** Pasa un informe {@code BORRADOR} a {@code FINALIZADO} y avisa al paciente (RN-06). */
    Informe finalizarInforme(String idMedico, Long idInforme);

    /** Informes del médico que cumplen los filtros; cualquiera puede ser {@code null} o vacío. */
    List<Informe> buscarInformes(String idMedico, String dni, Long idPrueba, LocalDate desde, LocalDate hasta,
            EstadoInforme estado);

    Informe obtenerInforme(String idMedico, Long idInforme);

    /** Valida y guarda una imagen asociada a la prueba (RN-07, RN-08). */
    ImagenDiagnostica adjuntarImagen(String idMedico, Long idPrueba, String nombre, FormatoImagen formato,
            byte[] contenido);

    /** Datos de las imágenes de la prueba, sin su contenido. */
    List<ImagenDiagnostica> listarImagenes(String idMedico, Long idPrueba);

    /** Datos y contenido de una imagen. */
    ImagenConContenido obtenerImagen(String idMedico, Long idImagen);
}
