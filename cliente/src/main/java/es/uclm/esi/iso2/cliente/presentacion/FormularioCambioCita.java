package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.Formatos;
import es.uclm.esi.iso2.cliente.logica.FormatosCitasPaciente;
import es.uclm.esi.iso2.cliente.logica.GestorCitasPacienteCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoCitas;
import es.uclm.esi.iso2.comun.dominio.CitaPacienteDTO;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Controlador del formulario modal para solicitar un cambio de fecha u hora (frontera
 * {@code FormularioCambioCita}, CU01 FA-02).
 */
public class FormularioCambioCita {

    private final GestorCitasPacienteCliente gestor;
    private CitaPacienteDTO citaActual;
    private CitaPacienteDTO citaActualizada;

    @FXML private Label lblResumenCita;
    @FXML private DatePicker dpNuevaFecha;
    @FXML private TextField txtNuevaHora;
    @FXML private TextArea txtMotivo;
    @FXML private Label mensaje;
    @FXML private Button botonEnviar;
    @FXML private Button botonCancelar;

    private final Map<String, Control> controles = new LinkedHashMap<>();

    public FormularioCambioCita(GestorCitasPacienteCliente gestor, CitaPacienteDTO cita) {
        this.gestor = gestor;
        this.citaActual = cita;
    }

    /** Abre el formulario como diálogo modal y devuelve la cita actualizada si se envió la solicitud. */
    public static Optional<CitaPacienteDTO> abrir(Window propietaria, GestorCitasPacienteCliente gestor,
            CitaPacienteDTO cita) {
        FormularioCambioCita controlador = new FormularioCambioCita(gestor, cita);
        FXMLLoader cargador = new FXMLLoader(
                FormularioCambioCita.class.getResource("FormularioCambioCita.fxml"));
        cargador.setControllerFactory(t -> controlador);
        Scene escena;
        try {
            escena = new Scene(cargador.load());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (propietaria != null && propietaria.getScene() != null) {
            escena.getStylesheets().addAll(propietaria.getScene().getStylesheets());
        }
        Stage ventana = new Stage();
        if (propietaria != null) {
            ventana.initOwner(propietaria);
        }
        ventana.initModality(Modality.WINDOW_MODAL);
        ventana.setTitle("Solicitar cambio de cita - " + cita.codigo());
        ventana.setScene(escena);
        ventana.showAndWait();
        return Optional.ofNullable(controlador.citaActualizada);
    }

    /** Método de instancia alineado con el diagrama de clases de diseño. */
    public Optional<CitaPacienteDTO> mostrar(CitaPacienteDTO cita) {
        Window propietaria = lblResumenCita != null && lblResumenCita.getScene() != null
                ? lblResumenCita.getScene().getWindow()
                : null;
        return abrir(propietaria, gestor, cita);
    }

    @FXML
    private void initialize() {
        controles.put(GestorCitasPacienteCliente.CAMPO_NUEVA_FECHA, dpNuevaFecha);
        controles.put(GestorCitasPacienteCliente.CAMPO_NUEVA_HORA, txtNuevaHora);
        controles.put(GestorCitasPacienteCliente.CAMPO_MOTIVO, txtMotivo);

        dpNuevaFecha.setEditable(true);
        dpNuevaFecha.setConverter(new StringConverter<>() {
            @Override
            public String toString(LocalDate fecha) {
                return fecha == null ? "" : Formatos.FECHA_PANTALLA.format(fecha);
            }

            @Override
            public LocalDate fromString(String texto) {
                if (texto == null || texto.isBlank()) {
                    return null;
                }
                try {
                    return LocalDate.parse(texto.strip(), Formatos.FECHA_PANTALLA);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        });

        mensaje.setManaged(false);

        if (citaActual != null) {
            lblResumenCita.setText("Cita seleccionada: " + citaActual.codigo()
                    + " · " + citaActual.especialidad()
                    + " · " + citaActual.facultativo()
                    + " (" + FormatosCitasPaciente.fechaHora(citaActual.fechaHora()) + ")");
        }

        controles.values().forEach(c -> c.focusedProperty().addListener((obs, antes, ahora) -> {
            if (Boolean.TRUE.equals(ahora)) {
                c.getStyleClass().remove("campo-error");
            }
        }));
    }

    @FXML
    public void onEnviarSolicitud() {
        String fechaTexto = leerTextoFecha();
        String horaTexto = txtNuevaHora.getText();
        String motivoTexto = txtMotivo.getText();

        TareaCitas.ejecutar(
                () -> gestor.solicitarCambio(citaActual, fechaTexto, horaTexto, motivoTexto),
                this::ocupado,
                r -> {
                    if (r.exito()) {
                        citaActualizada = r.valor();
                        cerrar();
                    } else {
                        marcarErrores(r);
                    }
                });
    }

    @FXML
    private void onCancelar() {
        cerrar();
    }

    private String leerTextoFecha() {
        String textoEditor = dpNuevaFecha.getEditor().getText();
        if (textoEditor != null && !textoEditor.isBlank()) {
            return textoEditor;
        }
        LocalDate valor = dpNuevaFecha.getValue();
        return valor == null ? "" : Formatos.FECHA_PANTALLA.format(valor);
    }

    private void marcarErrores(ResultadoCitas<CitaPacienteDTO> resultado) {
        controles.values().forEach(c -> c.getStyleClass().remove("campo-error"));
        Control primero = null;
        for (String campo : resultado.camposConError()) {
            Control control = controles.get(campo);
            if (control != null) {
                control.getStyleClass().add("campo-error");
                if (primero == null) {
                    primero = control;
                }
            }
        }
        if (primero != null) {
            primero.requestFocus();
            primero.getStyleClass().add("campo-error");
        }
        String texto = resultado.mensaje();
        if (resultado.sinConexion()) {
            texto += " Los datos introducidos se conservan.";
        }
        mensaje.setText(texto);
        mensaje.setManaged(true);
        if (mensaje.getScene() != null && mensaje.getScene().getWindow() != null) {
            mensaje.getScene().getWindow().sizeToScene();
        }
    }

    private void ocupado(boolean ocupado) {
        botonEnviar.setDisable(ocupado);
        botonCancelar.setDisable(ocupado);
        botonEnviar.setText(ocupado ? "Enviando…" : "Enviar solicitud");
    }

    private void cerrar() {
        ((Stage) botonCancelar.getScene().getWindow()).close();
    }
}
