package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoInformes;
import javafx.concurrent.Task;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Igual que {@link TareaSegundoPlano} (CU12) y {@link TareaCitas} (CU13), pero para los
 * resultados de informes: ejecuta la petición al servidor fuera del hilo de JavaFX para que la
 * ventana no se congele.
 */
final class TareaInformes {

    private TareaInformes() {
    }

    /**
     * @param operacion  llamada al gestor (se ejecuta en segundo plano)
     * @param ocupado    se llama con {@code true} al empezar y con {@code false} al terminar
     * @param alTerminar recibe el resultado en el hilo de JavaFX
     */
    static <T> void ejecutar(Supplier<ResultadoInformes<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoInformes<T>> alTerminar) {
        Task<ResultadoInformes<T>> tarea = new Task<>() {
            @Override
            protected ResultadoInformes<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoInformes.error("Error inesperado: " + tarea.getException().getMessage(),
                    List.of()));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-informes");
        hilo.setDaemon(true);
        hilo.start();
    }
}
