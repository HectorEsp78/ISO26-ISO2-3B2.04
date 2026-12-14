package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoCopiasSeguridad;

import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.concurrent.Task;

/**
 * Ejecuta una operación de CU24 con el servidor fuera del hilo de JavaFX para que la ventana no se
 * congele mientras espera la respuesta (crear una copia puede tardar minutos).
 */
final class TareaCopiasSeguridad {

    private TareaCopiasSeguridad() {
    }

    /**
     * @param operacion  llamada al gestor (se ejecuta en segundo plano)
     * @param ocupado    se llama con {@code true} al empezar y con {@code false} al terminar
     * @param alTerminar recibe el resultado en el hilo de JavaFX
     */
    static <T> void ejecutar(Supplier<ResultadoCopiasSeguridad<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoCopiasSeguridad<T>> alTerminar) {
        Task<ResultadoCopiasSeguridad<T>> tarea = new Task<>() {
            @Override
            protected ResultadoCopiasSeguridad<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoCopiasSeguridad.error("Error inesperado: " + tarea.getException().getMessage()));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
