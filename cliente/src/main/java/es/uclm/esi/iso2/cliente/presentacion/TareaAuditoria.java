package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoAuditoria;
import javafx.concurrent.Task;

import java.util.function.Consumer;
import java.util.function.Supplier;

final class TareaAuditoria {

    private TareaAuditoria() {
    }

    static <T> void ejecutar(Supplier<ResultadoAuditoria<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoAuditoria<T>> alTerminar) {
        Task<ResultadoAuditoria<T>> tarea = new Task<>() {
            @Override
            protected ResultadoAuditoria<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoAuditoria.error(
                    "Error inesperado: " + tarea.getException().getMessage(), null));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-servidor");
        hilo.setDaemon(true);
        hilo.start();
    }
}
