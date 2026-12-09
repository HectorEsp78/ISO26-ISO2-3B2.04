package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.EntradaFranja;
import es.uclm.esi.iso2.cliente.logica.FormatosAgendas;
import es.uclm.esi.iso2.cliente.logica.GestorAgendasCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoAgendas;
import es.uclm.esi.iso2.comun.dominio.Agenda;
import es.uclm.esi.iso2.comun.dominio.EstadoFranja;
import es.uclm.esi.iso2.comun.dominio.FranjaAgenda;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAgendas;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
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
 * Controlador del formulario de franja (frontera FormularioFranja). Sirve para añadir una franja
 * nueva y para modificar una existente; si la operación falla, sigue abierto con lo escrito.
 */
public class FormularioFranja {

    private final GestorAgendasCliente gestor;
    private final long idAgenda;
    private final FranjaAgenda original;
    private ResultadoAgendas<Agenda> resultado;

    @FXML private Label titulo;
    @FXML private Label nota;
    @FXML private TextField inicio;
    @FXML private TextField fin;
    @FXML private ComboBox<EstadoFranja> estado;
    @FXML private TextField motivo;
    @FXML private Label mensaje;
    @FXML private Button botonGuardar;
    @FXML private Button botonCancelar;

    /** Control de cada campo, por el nombre que usa {@link GestorAgendasCliente}. */
    private final Map<String, Control> controles = new LinkedHashMap<>();

    /**
     * @param original franja que se modifica, o {@code null} para una franja nueva
     */
    public FormularioFranja(GestorAgendasCliente gestor, long idAgenda, FranjaAgenda original) {
        this.gestor = gestor;
        this.idAgenda = idAgenda;
        this.original = original;
    }

    /**
     * Abre el formulario como ventana modal y espera a que se cierre.
     *
     * @return el resultado si se ha guardado, o vacío si se ha cerrado sin guardar
     */
    public static Optional<ResultadoAgendas<Agenda>> abrir(Window propietaria, GestorAgendasCliente gestor,
            long idAgenda, FranjaAgenda original) {
        FormularioFranja controlador = new FormularioFranja(gestor, idAgenda, original);
        FXMLLoader cargador = new FXMLLoader(FormularioFranja.class.getResource("FormularioFranja.fxml"));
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
        ventana.setTitle(original == null ? "Nueva franja" : "Modificar franja");
        ventana.setScene(escena);
        ventana.showAndWait();
        return Optional.ofNullable(controlador.resultado);
    }

    @FXML
    private void initialize() {
        controles.put(ProtocoloAgendas.CAMPO_INICIO, inicio);
        controles.put(ProtocoloAgendas.CAMPO_FIN, fin);
        controles.put(ProtocoloAgendas.CAMPO_ESTADO, estado);
        controles.put(ProtocoloAgendas.CAMPO_MOTIVO, motivo);

        estado.getItems().setAll(EstadoFranja.values());
        estado.setConverter(conversor(FormatosAgendas::estado));
        estado.valueProperty().addListener((obs, antes, ahora) -> actualizarMotivo());
        mensaje.setManaged(false);

        if (original == null) {
            titulo.setText("Nueva franja");
            nota.setText("Los campos marcados con * son obligatorios. La franja debe caber dentro del horario"
                    + " de la agenda y no solaparse con otra.");
            estado.setValue(EstadoFranja.DISPONIBLE);
        } else {
            titulo.setText("Modificar la franja " + FormatosAgendas.franja(original));
            nota.setText("El motivo es obligatorio al bloquear la franja.");
            inicio.setText(FormatosAgendas.hora(original.inicio()));
            fin.setText(FormatosAgendas.hora(original.fin()));
            estado.setValue(original.estado());
            motivo.setText(original.motivoBloqueo());
        }
        actualizarMotivo();

        controles.values().forEach(c -> c.focusedProperty().addListener((obs, antes, ahora) -> {
            if (Boolean.TRUE.equals(ahora)) {
                c.getStyleClass().remove("campo-error");
            }
        }));
    }

    /** El motivo solo se escribe cuando la franja está bloqueada. */
    private void actualizarMotivo() {
        boolean bloqueada = estado.getValue() == EstadoFranja.BLOQUEADA;
        motivo.setDisable(!bloqueada);
        if (!bloqueada) {
            motivo.clear();
        }
    }

    @FXML
    private void guardar() {
        EntradaFranja entrada = new EntradaFranja(inicio.getText(), fin.getText(), estado.getValue(),
                motivo.getText());
        TareaAgendas.ejecutar(
                () -> original == null
                        ? gestor.anadirFranja(idAgenda, entrada)
                        : gestor.modificarFranja(idAgenda, original.id(), entrada),
                this::ocupado,
                r -> {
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
