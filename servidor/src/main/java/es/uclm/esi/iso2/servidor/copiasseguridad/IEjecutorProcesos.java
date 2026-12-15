package es.uclm.esi.iso2.servidor.copiasseguridad;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

/**
 * Ejecuta un proceso externo y espera a que termine (DEC-168). Es una interfaz para poder probar
 * {@link VolcadorMysqldump} sin lanzar mysqldump.
 */
@FunctionalInterface
public interface IEjecutorProcesos {

    /**
     * Ejecuta la orden y espera como mucho {@code limite}. Si no termina a tiempo, la detiene.
     *
     * @param orden  la herramienta y sus argumentos, sin pasar por ningún intérprete de órdenes
     * @param limite tiempo máximo de espera
     * @throws IOException si no se puede lanzar el proceso (por ejemplo, la herramienta no existe)
     */
    ResultadoProceso ejecutar(List<String> orden, Duration limite) throws IOException;
}
