package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoConsultaSeguimientos;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ejecuta una operación de CU05 con el servidor fuera del hilo de JavaFX para que la ventana no
 * se congele mientras espera la respuesta.
 */
final class TareaConsultaSeguimientos {

    private TareaConsultaSeguimientos() {
    }

    static <T> void ejecutar(Supplier<ResultadoConsultaSeguimientos<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoConsultaSeguimientos<T>> alTerminar) {
        Task<ResultadoConsultaSeguimientos<T>> tarea = new Task<>() {
            @Override
            protected ResultadoConsultaSeguimientos<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoConsultaSeguimientos.error(
                    "Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
