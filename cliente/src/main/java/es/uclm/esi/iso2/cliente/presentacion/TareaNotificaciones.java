package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoNotificaciones;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ejecuta una operación de CU02 con el servidor fuera del hilo de JavaFX para que la ventana no
 * se congele mientras espera la respuesta.
 */
final class TareaNotificaciones {

    private TareaNotificaciones() {
    }

    static <T> void ejecutar(Supplier<ResultadoNotificaciones<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoNotificaciones<T>> alTerminar) {
        Task<ResultadoNotificaciones<T>> tarea = new Task<>() {
            @Override
            protected ResultadoNotificaciones<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoNotificaciones.error("Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
