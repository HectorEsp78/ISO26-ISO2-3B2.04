package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.EntradaAgenda;
import es.uclm.esi.iso2.cliente.logica.GestorAgendasCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoAgendas;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Controlador del formulario de agenda (frontera FormularioAgenda). Sirve para crear una agenda
 * nueva; si la operación falla, el formulario sigue abierto con lo escrito.
 */
public class FormularioAgenda {

    private final GestorAgendasCliente gestor;
    private ResultadoAgendas<Agenda> resultado;

    @FXML private Label titulo;
    @FXML private Label nota;
    @FXML private ComboBox<Recurso> recurso;
    @FXML private TextField fecha;
    @FXML private TextField apertura;
    @FXML private TextField cierre;
    @FXML private TextArea observaciones;
    @FXML private Label mensaje;
    @FXML private Button botonGuardar;
    @FXML private Button botonCancelar;

    /** Control de cada campo, por el nombre que usa {@link GestorAgendasCliente}. */
    private final Map<String, Control> controles = new LinkedHashMap<>();

    public FormularioAgenda(GestorAgendasCliente gestor) {
        this.gestor = gestor;
    }

    /**
     * Abre el formulario como ventana modal y espera a que se cierre.
     *
     * @return el resultado si se ha guardado, o vacío si se ha cerrado sin guardar
     */
    public static Optional<ResultadoAgendas<Agenda>> abrir(Window propietaria, GestorAgendasCliente gestor) {
        FormularioAgenda controlador = new FormularioAgenda(gestor);
        FXMLLoader cargador = new FXMLLoader(FormularioAgenda.class.getResource("FormularioAgenda.fxml"));
        cargador.setControllerFactory(t -> controlador);
        Scene escena;
        try {
            escena = new Scene(cargador.load());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        escena.getStylesheets().addAll(propietaria.getScene().getStylesheets());
        Stage ventana = new Stage();
        ventana.initOwner(propietaria);
        ventana.initModality(Modality.WINDOW_MODAL);
        ventana.setTitle("Nueva agenda");
        ventana.setScene(escena);
        ventana.showAndWait();
        return Optional.ofNullable(controlador.resultado);
    }

    @FXML
    private void initialize() {
        controles.put(ProtocoloAgendas.CAMPO_RECURSO, recurso);
        controles.put(ProtocoloAgendas.CAMPO_FECHA, fecha);
        controles.put(ProtocoloAgendas.CAMPO_APERTURA, apertura);
        controles.put(ProtocoloAgendas.CAMPO_CIERRE, cierre);
        controles.put(ProtocoloAgendas.CAMPO_OBSERVACIONES, observaciones);

        recurso.setConverter(conversor(Recurso::nombre));
        if (gestor.recursos().isEmpty()) {
            TareaAgendas.ejecutar(gestor::cargarRecursos, this::ocupado, r -> {
                if (r.exito()) {
                    recurso.getItems().setAll(gestor.recursos());
                } else {
                    mostrarError(r);
                }
            });
        } else {
            recurso.getItems().setAll(gestor.recursos());
        }
        apertura.setText("08:00");
        cierre.setText("20:00");
        mensaje.setManaged(false);

        controles.values().forEach(c -> c.focusedProperty().addListener((obs, antes, ahora) -> {
            if (Boolean.TRUE.equals(ahora)) {
                c.getStyleClass().remove("campo-error");
            }
        }));
    }

    @FXML
    private void guardar() {
        EntradaAgenda entrada = new EntradaAgenda(recurso.getValue(), fecha.getText(), apertura.getText(),
                cierre.getText(), observaciones.getText());
        TareaAgendas.ejecutar(() -> gestor.crear(entrada), this::ocupado, r -> {
            if (r.exito()) {
                resultado = r;
                cerrar();
            } else {
                marcarErrores(r);
            }
        });
    }

    @FXML
    private void cancelar() {
        cerrar();
    }

    private void marcarErrores(ResultadoAgendas<Agenda> r) {
        controles.values().forEach(c -> c.getStyleClass().remove("campo-error"));
        Control primero = null;
        for (String campo : r.camposConError()) {
            Control control = controles.get(campo);
            if (control != null) {
                control.getStyleClass().add("campo-error");
                if (primero == null && !control.isDisabled()) {
                    primero = control;
                }
            }
        }
        if (primero != null) {
            primero.requestFocus();
            primero.getStyleClass().add("campo-error");
        }
        mostrarError(r);
    }

    private void mostrarError(ResultadoAgendas<?> r) {
        mensaje.setText(r.mensaje());
        mensaje.setManaged(true);
        mensaje.getScene().getWindow().sizeToScene();
    }

    private void ocupado(boolean ocupado) {
        botonGuardar.setDisable(ocupado);
        botonCancelar.setDisable(ocupado);
        botonGuardar.setText(ocupado ? "Guardando…" : "Guardar");
    }

    private void cerrar() {
        ((Stage) botonCancelar.getScene().getWindow()).close();
    }

    /** Muestra en el desplegable el texto indicado en lugar del {@code toString} del objeto. */
    private static <T> StringConverter<T> conversor(Function<T, String> texto) {
        return new StringConverter<>() {
            @Override
            public String toString(T objeto) {
                return objeto == null ? "" : texto.apply(objeto);
            }

            @Override
            public T fromString(String cadena) {
                return null;
            }
        };
    }
}
