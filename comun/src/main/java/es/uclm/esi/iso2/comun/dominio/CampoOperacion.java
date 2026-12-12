package es.uclm.esi.iso2.comun.dominio;

/**
 * Un dato que se puede guardar en una operación en curso (DEC-110).
 *
 * @param nombre     nombre del campo tal como viaja en el protocolo y en los errores
 * @param etiqueta   cómo se muestra en la pantalla
 * @param ayuda      qué se espera en el campo (formato, ejemplo)
 * @param multilinea {@code true} si el campo admite varias líneas
 */
public record CampoOperacion(String nombre, String etiqueta, String ayuda, boolean multilinea) {

    public CampoOperacion(String nombre, String etiqueta, String ayuda) {
        this(nombre, etiqueta, ayuda, false);
    }
}
