package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoConfiguracion;

import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.concurrent.Task;

/**
 * Ejecuta una operación de CU17 con el servidor fuera del hilo de JavaFX para que la ventana no
 * se congele mientras espera la respuesta.
 */
final class TareaConfiguracion {

    private TareaConfiguracion() {
    }

    static <T> void ejecutar(Supplier<ResultadoConfiguracion<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoConfiguracion<T>> alTerminar) {
        Task<ResultadoConfiguracion<T>> tarea = new Task<>() {
            @Override
            protected ResultadoConfiguracion<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoConfiguracion.error("Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
