package es.uclm.esi.iso2.servidor.copiasseguridad;

import es.uclm.esi.iso2.comun.dominio.MotivoFalloCopia;

import java.nio.file.Path;

/**
 * Vuelca la base de datos completa a un fichero (DEC-165). Así el servicio no depende de MySQL ni de
 * mysqldump y se prueba con un volcador falso (DEC-168).
 */
@FunctionalInterface
public interface IVolcadorBaseDatos {

    /**
     * Volcador que se usa cuando el servidor se crea sin indicar uno (las sobrecargas antiguas de
     * {@code Servidor.crear}): toda copia falla con {@code HERRAMIENTA_NO_DISPONIBLE}.
     */
    IVolcadorBaseDatos NO_CONFIGURADO = destino -> {
        throw CopiaSeguridadException.fallo(MotivoFalloCopia.HERRAMIENTA_NO_DISPONIBLE,
                "No hay ninguna herramienta de volcado configurada");
    };

    /**
     * Escribe en {@code destino} la estructura y los datos de todas las tablas (RN-01).
     *
     * @throws CopiaSeguridadException con {@code COPIA_FALLIDA} y su motivo si no lo consigue; puede
     *                                 haber dejado {@code destino} a medias, y lo borra quien lo llama
     */
    void volcar(Path destino);
}
