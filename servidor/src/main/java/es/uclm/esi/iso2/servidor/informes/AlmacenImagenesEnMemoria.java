package es.uclm.esi.iso2.servidor.informes;

import es.uclm.esi.iso2.comun.dominio.FormatoImagen;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Almacén sin disco, para las pruebas (DEC-071). */
public final class AlmacenImagenesEnMemoria implements IAlmacenImagenes {

    private final Map<String, byte[]> ficheros = new ConcurrentHashMap<>();

    @Override
    public void guardar(long idImagen, FormatoImagen formato, byte[] contenido) {
        ficheros.put(clave(idImagen, formato), contenido.clone());
    }

    @Override
    public byte[] leer(long idImagen, FormatoImagen formato) {
        byte[] contenido = ficheros.get(clave(idImagen, formato));
        if (contenido == null) {
            throw new InformeException(CodigoError.IMAGEN_NO_DISPONIBLE);
        }
        return contenido.clone();
    }

    /** Borra un fichero, para simular que falta (FA-09). */
    public void borrar(long idImagen, FormatoImagen formato) {
        ficheros.remove(clave(idImagen, formato));
    }

    private static String clave(long idImagen, FormatoImagen formato) {
        return idImagen + "." + formato;
    }
}
