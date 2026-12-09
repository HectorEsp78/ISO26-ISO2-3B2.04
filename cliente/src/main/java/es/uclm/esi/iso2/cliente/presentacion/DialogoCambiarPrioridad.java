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
import javafx.scene.control.TextArea;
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
 * Controlador del diálogo modal para cambiar la prioridad de una entrada {@code EN_ESPERA}
 * (CU15, flujo 6.3).
 */
public class DialogoCambiarPrioridad {

    private final Window propietaria;
    private final GestorListasEsperaCliente gestor;
    private final Map<String, Control> controles = new LinkedHashMap<>();
    private EntradaListaEspera entrada;
    private EntradaListaEspera resultado;

    @FXML private Label etiquetaEntrada;
    @FXML private Label etiquetaPrioridadActual;
    @FXML private ComboBox<Prioridad> comboNuevaPrioridad;
    @FXML private TextArea areaMotivo;
    @FXML private Label mensaje;
    @FXML private Button botonGuardar;
    @FXML private Button botonCancelar;

    public DialogoCambiarPrioridad(GestorListasEsperaCliente gestor) {
        this(null, gestor);
    }

    public DialogoCambiarPrioridad(Window propietaria, GestorListasEsperaCliente gestor) {
        this.propietaria = propietaria;
        this.gestor = gestor;
    }

    /** Abre el diálogo modal para la entrada indicada. */
    public static Optional<EntradaListaEspera> abrir(Window propietaria, GestorListasEsperaCliente gestor,
            EntradaListaEspera entrada) {
        return new DialogoCambiarPrioridad(propietaria, gestor).mostrar(entrada);
    }

    /** Muestra el diálogo modal para cambiar la prioridad de {@code entrada}. */
    public Optional<EntradaListaEspera> mostrar(EntradaListaEspera entrada) {
        this.entrada = entrada;
        FXMLLoader cargador = new FXMLLoader(
                DialogoCambiarPrioridad.class.getResource("DialogoCambiarPrioridad.fxml"));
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
        ventana.setTitle("Cambiar prioridad · Entrada " + entrada.id());
        ventana.setScene(escena);
        ventana.showAndWait();
        return Optional.ofNullable(resultado);
    }

    @FXML
    private void initialize() {
        controles.put(ProtocoloListasEspera.CAMPO_PRIORIDAD, comboNuevaPrioridad);
        controles.put(ProtocoloListasEspera.CAMPO_MOTIVO, areaMotivo);

        etiquetaEntrada.setText("Entrada nº " + entrada.id() + " · Paciente: " + entrada.dniPaciente()
                + " · " + FormatosListasEspera.codigoSolicitud(entrada.idSolicitud())
                + " · " + gestor.nombreTipoPrueba(entrada.idTipoPrueba()));
        etiquetaPrioridadActual.setText(FormatosListasEspera.prioridad(entrada.prioridad()));

        comboNuevaPrioridad.setConverter(new StringConverter<>() {
            @Override
            public String toString(Prioridad p) {
                return p == null ? "" : FormatosListasEspera.prioridad(p);
            }

            @Override
            public Prioridad fromString(String s) {
                return null;
            }
        });
        comboNuevaPrioridad.getItems().setAll(Prioridad.values());
        comboNuevaPrioridad.setValue(entrada.prioridad());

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
                () -> gestor.cambiarPrioridad(entrada.id(), comboNuevaPrioridad.getValue(),
                        areaMotivo.getText()),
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
        botonGuardar.setText(ocupado ? "Guardando…" : "Guardar prioridad");
    }

    private void cerrar() {
        ((Stage) botonCancelar.getScene().getWindow()).close();
    }
}
