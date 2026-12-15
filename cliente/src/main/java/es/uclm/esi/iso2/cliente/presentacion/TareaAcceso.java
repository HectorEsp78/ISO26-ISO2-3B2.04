package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoAcceso;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ejecuta una operación de CU23 con el servidor fuera del hilo de JavaFX para que la ventana no
 * se congele mientras espera la respuesta.
 */
final class TareaAcceso {

    private TareaAcceso() {
    }

    static <T> void ejecutar(Supplier<ResultadoAcceso<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoAcceso<T>> alTerminar) {
        Task<ResultadoAcceso<T>> tarea = new Task<>() {
            @Override
            protected ResultadoAcceso<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoAcceso.error("Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
