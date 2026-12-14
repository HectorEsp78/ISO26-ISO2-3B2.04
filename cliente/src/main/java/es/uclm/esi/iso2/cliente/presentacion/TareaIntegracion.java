package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoIntegracion;

import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.concurrent.Task;

/**
 * Ejecuta una operación de CU20 con el servidor fuera del hilo de JavaFX para que la ventana no
 * se congele mientras espera la respuesta.
 */
final class TareaIntegracion {

    private TareaIntegracion() {
    }

    static <T> void ejecutar(Supplier<ResultadoIntegracion<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoIntegracion<T>> alTerminar) {
        Task<ResultadoIntegracion<T>> tarea = new Task<>() {
            @Override
            protected ResultadoIntegracion<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoIntegracion.error("Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
