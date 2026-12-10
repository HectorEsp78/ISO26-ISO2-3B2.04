package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoOperaciones;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ejecuta una operación de CU22 con el servidor fuera del hilo de JavaFX para que la ventana no
 * se congele mientras espera la respuesta.
 */
final class TareaOperaciones {

    private TareaOperaciones() {
    }

    static <T> void ejecutar(Supplier<ResultadoOperaciones<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoOperaciones<T>> alTerminar) {
        Task<ResultadoOperaciones<T>> tarea = new Task<>() {
            @Override
            protected ResultadoOperaciones<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoOperaciones.error("Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
