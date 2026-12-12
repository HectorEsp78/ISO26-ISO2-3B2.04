package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoEstadisticas;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ejecuta una operación de CU11 con el servidor fuera del hilo de JavaFX para que la ventana no
 * se congele mientras espera la respuesta.
 */
final class TareaEstadisticas {

    private TareaEstadisticas() {
    }

    static <T> void ejecutar(Supplier<ResultadoEstadisticas<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoEstadisticas<T>> alTerminar) {
        Task<ResultadoEstadisticas<T>> tarea = new Task<>() {
            @Override
            protected ResultadoEstadisticas<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoEstadisticas.error(
                    "Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
