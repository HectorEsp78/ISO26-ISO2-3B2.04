package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoListaEspera;
import javafx.concurrent.Task;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Ejecuta las operaciones de {@code GestorListasEsperaCliente} fuera del hilo de JavaFX para no
 * bloquear la interfaz gráfica.
 */
final class TareaListasEspera {

    private TareaListasEspera() {
    }

    /**
     * @param operacion  llamada al gestor (en segundo plano)
     * @param ocupado    se invoca con {@code true} al empezar y con {@code false} al terminar
     * @param alTerminar recibe el resultado en el hilo de JavaFX
     */
    static <T> void ejecutar(Supplier<ResultadoListaEspera<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoListaEspera<T>> alTerminar) {
        Task<ResultadoListaEspera<T>> tarea = new Task<>() {
            @Override
            protected ResultadoListaEspera<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoListaEspera.error(
                    "Error inesperado: " + tarea.getException().getMessage(), List.of()));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-listas-espera");
        hilo.setDaemon(true);
        hilo.start();
    }
}
