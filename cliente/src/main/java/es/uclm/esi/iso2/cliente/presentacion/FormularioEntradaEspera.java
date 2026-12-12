package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosListasEspera;
import es.uclm.esi.iso2.cliente.logica.GestorListasEsperaCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.Prioridad;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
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

/**
 * Controlador del formulario modal para añadir una solicitud pendiente a la lista de espera
 * (CU15, flujo 6.2).
 */
public class FormularioEntradaEspera {

    private final Window propietaria;
    private final GestorListasEsperaCliente gestor;
    private final Map<String, Control> controles = new LinkedHashMap<>();
    private EntradaListaEspera resultado;

    @FXML private TextField campoIdSolicitud;
    @FXML private ComboBox<Prioridad> comboPrioridad;
    @FXML private TextArea areaObservaciones;
    @FXML private Label mensaje;
    @FXML private Button botonGuardar;
    @FXML private Button botonCancelar;

    public FormularioEntradaEspera(GestorListasEsperaCliente gestor) {
        this(null, gestor);
    }

    public FormularioEntradaEspera(Window propietaria, GestorListasEsperaCliente gestor) {
        this.propietaria = propietaria;
        this.gestor = gestor;
    }

    /** Abre el formulario modal y devuelve la entrada creada si se ha confirmado. */
    public static Optional<EntradaListaEspera> abrir(Window propietaria, GestorListasEsperaCliente gestor) {
        return new FormularioEntradaEspera(propietaria, gestor).mostrar();
    }

    /** Muestra el formulario como ventana modal y espera a que el usuario guarde o cancele. */
    public Optional<EntradaListaEspera> mostrar() {
        FXMLLoader cargador = new FXMLLoader(
                FormularioEntradaEspera.class.getResource("FormularioEntradaEspera.fxml"));
        cargador.setControllerFactory(t -> this);
        Scene escena;
        try {
            escena = new Scene(cargador.load());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (propietaria != null && propietaria.getScene() != null) {
            escena.getStylesheets().addAll(propietaria.getScene().getStylesheets());
        } else {
            escena.getStylesheets().add(getClass().getResource("estilos.css").toExternalForm());
        }
        Stage ventana = new Stage();
        if (propietaria != null) {
            ventana.initOwner(propietaria);
            ventana.initModality(Modality.WINDOW_MODAL);
        } else {
            ventana.initModality(Modality.APPLICATION_MODAL);
        }
        ventana.setTitle("Añadir a lista de espera");
        ventana.setScene(escena);
        ventana.showAndWait();
        return Optional.ofNullable(resultado);
    }

    @FXML
    private void initialize() {
        controles.put(ProtocoloListasEspera.CAMPO_SOLICITUD, campoIdSolicitud);
        controles.put(ProtocoloListasEspera.CAMPO_PRIORIDAD, comboPrioridad);
        controles.put(ProtocoloListasEspera.CAMPO_OBSERVACIONES, areaObservaciones);

        configurarComboPrioridad();
        mensaje.setManaged(false);
        mensaje.setVisible(false);

        controles.values().forEach(c -> c.focusedProperty().addListener((obs, antes, ahora) -> {
            if (Boolean.TRUE.equals(ahora)) {
                c.getStyleClass().remove("campo-error");
            }
        }));
    }

    @FXML
    private void guardar() {
        TareaListasEspera.ejecutar(
                () -> gestor.registrar(campoIdSolicitud.getText(), comboPrioridad.getValue(),
                        areaObservaciones.getText()),
                this::ocupado,
                r -> {
                    if (r.exito()) {
                        resultado = r.valor();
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

    private void configurarComboPrioridad() {
        StringConverter<Prioridad> conversor = new StringConverter<>() {
            @Override
            public String toString(Prioridad p) {
                return p == null ? "Heredar de la solicitud" : FormatosListasEspera.prioridad(p);
            }

            @Override
            public Prioridad fromString(String s) {
                return null;
            }
        };
        comboPrioridad.setConverter(conversor);
        comboPrioridad.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Prioridad item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty ? "" : conversor.toString(item));
            }
        });
        comboPrioridad.getItems().add(null);
        comboPrioridad.getItems().addAll(Prioridad.values());
        comboPrioridad.getSelectionModel().selectFirst();
    }

    private void marcarErrores(ResultadoListaEspera<?> r) {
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
        }
        mensaje.setText(r.mensaje());
        mensaje.setVisible(true);
        mensaje.setManaged(true);
        mensaje.getScene().getWindow().sizeToScene();
    }

    private void ocupado(boolean ocupado) {
        botonGuardar.setDisable(ocupado);
        botonCancelar.setDisable(ocupado);
        botonGuardar.setText(ocupado ? "Registrando…" : "Registrar entrada");
    }

    private void cerrar() {
        ((Stage) botonCancelar.getScene().getWindow()).close();
    }
}
