package es.uclm.esi.iso2.servidor.operaciones;

import es.uclm.esi.iso2.comun.dominio.TipoOperacion;

import java.util.Map;

/**
 * Lo que hace de verdad una operación guardada cuando se confirma (DEC-112). Hay un ejecutor por
 * cada {@link TipoOperacion}. Cada ejecutor llama a la interfaz del otro caso de uso (CU12 o CU13)
 * y no cambia su código (DEC-052 y DEC-063): las reglas y las validaciones las aplica esa operación.
 */
public interface EjecutorOperacion {

    TipoOperacion tipo();

    /**
     * Ejecuta la operación con los datos guardados.
     *
     * @return qué se hizo, para mostrarlo al usuario (por ejemplo «Cita 15 programada»)
     * @throws OperacionEnCursoException con el mismo código y detalle que habría dado la operación real;
     *                                   si falla no se queda nada a medias
     */
    String ejecutar(Map<String, String> datos);
}
