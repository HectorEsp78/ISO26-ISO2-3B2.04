package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Guarda cada imagen como un fichero {@code <idImagen>.<extensión>} dentro de una carpeta del
 * servidor (DEC-071). El nombre se construye solo con el identificador y el formato: nunca con el
 * nombre que envía el cliente, así que no se puede salir de la carpeta.
 */
public final class AlmacenImagenesEnDisco implements IAlmacenImagenes {

    private final Path directorio;

    public AlmacenImagenesEnDisco(Path directorio) {
        this.directorio = directorio;
    }

    @Override
    public void guardar(long idImagen, FormatoImagen formato, byte[] contenido) {
        try {
            Files.createDirectories(directorio);
            Files.write(fichero(idImagen, formato), contenido);
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede guardar la imagen " + idImagen, e);
        }
    }

    @Override
    public byte[] leer(long idImagen, FormatoImagen formato) {
        try {
            return Files.readAllBytes(fichero(idImagen, formato));
        } catch (NoSuchFileException e) {
            throw new InformeException(CodigoError.IMAGEN_NO_DISPONIBLE);
        } catch (IOException e) {
            throw new UncheckedIOException("No se puede leer la imagen " + idImagen, e);
        }
    }

    private Path fichero(long idImagen, FormatoImagen formato) {
        return directorio.resolve(idImagen + "." + formato.name().toLowerCase(Locale.ROOT));
    }
}
