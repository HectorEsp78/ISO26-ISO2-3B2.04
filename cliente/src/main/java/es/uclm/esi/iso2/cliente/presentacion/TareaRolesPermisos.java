package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.ResultadoRolesPermisos;

import java.util.function.Consumer;
import java.util.function.Supplier;

import javafx.concurrent.Task;

/**
 * Ejecuta una operación de CU18 fuera del hilo de JavaFX para mantener la ventana fluida.
 */
final class TareaRolesPermisos {

    private TareaRolesPermisos() {
    }

    static <T> void ejecutar(Supplier<ResultadoRolesPermisos<T>> operacion, Consumer<Boolean> ocupado,
            Consumer<ResultadoRolesPermisos<T>> alTerminar) {
        Task<ResultadoRolesPermisos<T>> tarea = new Task<>() {
            @Override
            protected ResultadoRolesPermisos<T> call() {
                return operacion.get();
            }
        };
        tarea.setOnSucceeded(e -> {
            ocupado.accept(false);
            alTerminar.accept(tarea.getValue());
        });
        tarea.setOnFailed(e -> {
            ocupado.accept(false);
            alTerminar.accept(ResultadoRolesPermisos.error("Error inesperado: " + tarea.getException().getMessage()));
        });
        ocupado.accept(true);
        Thread hilo = new Thread(tarea, "peticion-roles-permisos");
        hilo.setDaemon(true);
        hilo.start();
    }
}
