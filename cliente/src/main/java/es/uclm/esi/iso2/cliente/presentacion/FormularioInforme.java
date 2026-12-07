package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosInformes;
import es.uclm.esi.iso2.cliente.logica.GestorInformesCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesErrorInformes;
import es.uclm.esi.iso2.cliente.logica.ResultadoInformes;
import es.uclm.esi.iso2.comun.dominio.Informe;
import es.uclm.esi.iso2.comun.dominio.ValidadorInforme;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Controlador del formulario de informe (frontera FormularioInforme, diseño de CU09). Sirve para
 * crear un informe, editar un borrador y finalizarlo; un informe finalizado solo se puede leer
 * (RN-05). Si una operación falla, el formulario sigue abierto con lo escrito.
 */
public class FormularioInforme {

    private final GestorInformesCliente gestor;
    /** Informe que se está viendo; {@code null} mientras no se haya creado. */
    private Informe informe;
    /** Último resultado correcto, que se devuelve a la pantalla de búsqueda al cerrar. */
    private ResultadoInformes<Informe> resultado;

    @FXML private Label titulo;
    @FXML private Label nota;
    @FXML private TextField idPrueba;
    @FXML private Label paciente;
    @FXML private Label estado;
    @FXML private TextArea hallazgos;
    @FXML private TextArea conclusion;
    @FXML private Label mensaje;
    @FXML private Button botonGuardar;
    @FXML private Button botonFinalizar;
    @FXML private Button botonImagenes;
    @FXML private Button botonCerrar;

    /** Control de cada campo, por el nombre que usa {@link GestorInformesCliente}. */
    private final Map<String, Control> controles = new LinkedHashMap<>();

    /**
     * @param informe informe que se abre, o {@code null} para uno nuevo
     */
    public FormularioInforme(GestorInformesCliente gestor, Informe informe) {
        this.gestor = gestor;
        this.informe = informe;
    }

    /**
     * Abre el formulario como ventana modal y espera a que se cierre.
     *
     * @return el último resultado correcto (creación, guardado o finalización), o vacío si no se
     *         ha guardado nada
     */
    public static Optional<ResultadoInformes<Informe>> abrir(Window propietaria, GestorInformesCliente gestor,
            Informe informe) {
        FormularioInforme controlador = new FormularioInforme(gestor, informe);
        FXMLLoader cargador = new FXMLLoader(FormularioInforme.class.getResource("FormularioInforme.fxml"));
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
        ventana.setTitle(informe == null ? "Nuevo informe" : "Informe n.º " + informe.id());
        ventana.setScene(escena);
        ventana.showAndWait();
        return Optional.ofNullable(controlador.resultado);
    }

    @FXML
    private void initialize() {
        controles.put(MensajesErrorInformes.CAMPO_PRUEBA, idPrueba);
        controles.put(ValidadorInforme.CAMPO_HALLAZGOS, hallazgos);
        controles.put(ValidadorInforme.CAMPO_CONCLUSION, conclusion);
        mensaje.setManaged(false);
        if (informe != null) {
            idPrueba.setText(String.valueOf(informe.idPrueba()));
            hallazgos.setText(informe.hallazgos());
            conclusion.setText(informe.conclusion());
        }
        aplicarEstado();
        controles.values().forEach(c -> c.focusedProperty().addListener((obs, antes, ahora) -> {
            if (Boolean.TRUE.equals(ahora)) {
                c.getStyleClass().remove("campo-error");
            }
        }));
    }

    @FXML
    private void guardar() {
        Informe actual = informe;
        String prueba = idPrueba.getText();
        String h = hallazgos.getText();
        String c = conclusion.getText();
        TareaInformes.ejecutar(
                () -> actual == null ? gestor.crear(prueba, h, c) : gestor.editar(actual, h, c),
                this::ocupado,
                this::tratar);
    }

    @FXML
    private void finalizar() {
        Informe actual = informe;
        if (actual == null || !confirmarFinalizar(actual)) {
            return;
        }
        String h = hallazgos.getText();
        String c = conclusion.getText();
        TareaInformes.ejecutar(() -> gestor.guardarYFinalizar(actual, h, c), this::ocupado, this::tratar);
    }

    @FXML
    private void verImagenes() {
        VisorImagenes.abrir(botonCerrar.getScene().getWindow(), gestor, idPrueba.getText());
    }

    @FXML
    private void cerrar() {
        ((Stage) botonCerrar.getScene().getWindow()).close();
    }

    /** Muestra el resultado de crear, guardar o finalizar; el formulario no se cierra. */
    private void tratar(ResultadoInformes<Informe> r) {
        if (r.exito()) {
            informe = r.valor();
            resultado = r;
            aplicarEstado();
            marcarErrores(r);
            mostrar(r.mensaje(), false);
        } else {
            marcarErrores(r);
            String texto = r.mensaje();
            if (r.sinConexion()) {
                texto += " Los datos introducidos se conservan.";
            }
            mostrar(texto, true);
        }
    }

    /** Pregunta antes de finalizar (flujo 6.2): después no se puede modificar. */
    private boolean confirmarFinalizar(Informe actual) {
        ButtonType confirmar = new ButtonType("Finalizar el informe", ButtonBar.ButtonData.OK_DONE);
        ButtonType volver = new ButtonType("Volver", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert dialogo = new Alert(Alert.AlertType.CONFIRMATION, gestor.preguntaConfirmacionFinalizar(actual),
                confirmar, volver);
        dialogo.initOwner(botonCerrar.getScene().getWindow());
        dialogo.setTitle("Confirmar finalización");
        dialogo.setHeaderText("Finalizar el informe n.º " + actual.id());
        return dialogo.showAndWait().filter(b -> b == confirmar).isPresent();
    }

    /** Pone en el formulario lo que corresponde al informe actual (nuevo, borrador o finalizado). */
    private void aplicarEstado() {
        boolean editable = informe == null || gestor.puedeEditar(informe);
        idPrueba.setDisable(informe != null);
        hallazgos.setEditable(editable);
        conclusion.setEditable(editable);
        botonGuardar.setDisable(!editable);
        botonFinalizar.setDisable(informe == null || !editable);
        if (informe == null) {
            titulo.setText("Nuevo informe");
            paciente.setText("Se toma de la prueba");
            estado.setText("Sin crear");
            nota.setText("Escribe el número de la prueba (debe estar realizada y ser de uno de tus pacientes), los"
                    + " hallazgos y la conclusión. Se guarda como borrador.");
        } else {
            titulo.setText("Informe n.º " + informe.id());
            paciente.setText(informe.dni());
            estado.setText(FormatosInformes.estado(informe.estado())
                    + " · creado el " + FormatosInformes.fechaHora(informe.fechaCreacion()));
            nota.setText(editable
                    ? "Es un borrador: puedes guardarlo cuantas veces quieras y finalizarlo cuando esté listo."
                    : "El informe está finalizado y ya no se puede modificar.");
        }
    }

    private void marcarErrores(ResultadoInformes<Informe> r) {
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
            // requestFocus quita la marca del campo; se vuelve a poner
            primero.getStyleClass().add("campo-error");
        }
    }

    private void mostrar(String texto, boolean error) {
        mensaje.setText(texto == null ? "" : texto);
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error");
        mensaje.getStyleClass().add(error ? "mensaje-error" : "mensaje-ok");
        mensaje.setManaged(true);
        mensaje.getScene().getWindow().sizeToScene();
    }

    private void ocupado(boolean ocupado) {
        botonCerrar.setDisable(ocupado);
        botonImagenes.setDisable(ocupado);
        if (ocupado) {
            botonGuardar.setDisable(true);
            botonFinalizar.setDisable(true);
            botonGuardar.setText("Guardando…");
        } else {
            botonGuardar.setText("Guardar");
            boolean editable = informe == null || gestor.puedeEditar(informe);
            botonGuardar.setDisable(!editable);
            botonFinalizar.setDisable(informe == null || !editable);
        }
    }
}
