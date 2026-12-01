package es.uclm.esi.iso2.cliente.servicio;

import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.dominio.ImagenDiagnostica;
import es.uclm.esi.iso2.comun.dominio.Informe;

import java.util.List;

/**
 * Operaciones de CU09 que el cliente pide al servidor (DEC-070 y DEC-073).
 *
 * <p>El servicio actúa en nombre de un médico, cuyo identificador provisional (DEC-072) se
 * indica al crearlo. Todas las operaciones lanzan {@link ExcepcionInformes} si el servidor las
 * rechaza o no se puede contactar con él.</p>
 */
public interface ServicioInformes {

    /** Crea un informe {@code BORRADOR} para una prueba realizada (flujo 6.1). */
    Informe crear(long idPrueba, String hallazgos, String conclusion);

    /** Cambia los hallazgos y la conclusión de un informe {@code BORRADOR} (flujo 6.3). */
    Informe editar(long idInforme, String hallazgos, String conclusion);

    /** Pasa un informe {@code BORRADOR} a {@code FINALIZADO} y avisa al paciente (flujo 6.2). */
    Informe finalizar(long idInforme);

    /** Informes del médico que cumplen los filtros, del más reciente al más antiguo (flujo 6.4). */
    List<Informe> buscar(FiltroInformes filtro);

    /** Un informe del médico. */
    Informe obtener(long idInforme);

    /** Adjunta una imagen a una prueba (flujo 6.5). */
    ImagenDiagnostica subirImagen(long idPrueba, String nombre, FormatoImagen formato, byte[] contenido);

    /** Datos de las imágenes de una prueba, sin su contenido. */
    List<ImagenDiagnostica> listarImagenes(long idPrueba);

    /** Una imagen con su contenido (flujo 6.6). */
    ImagenConContenido obtenerImagen(long idImagen);
}
