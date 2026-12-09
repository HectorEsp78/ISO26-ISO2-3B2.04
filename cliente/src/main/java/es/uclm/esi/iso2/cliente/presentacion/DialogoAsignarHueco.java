package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosListasEspera;
import es.uclm.esi.iso2.cliente.logica.GestorListasEsperaCliente;
import es.uclm.esi.iso2.cliente.logica.ResultadoListaEspera;
import es.uclm.esi.iso2.comun.dominio.AsignacionHuecoResponseDTO;
import es.uclm.esi.iso2.comun.dominio.EntradaListaEspera;
import es.uclm.esi.iso2.comun.dominio.HuecoDisponibleDTO;
import es.uclm.esi.iso2.comun.dominio.Recurso;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloListasEspera;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Controlador del diálogo modal para consultar huecos disponibles y asignar una cita atómicamente
 * a una entrada {@code EN_ESPERA} (CU15, flujo 6.4).
 */
public class DialogoAsignarHueco {

    private final Window propietaria;
    private final GestorListasEsperaCliente gestor;
    private final Map<String, Control> controles = new LinkedHashMap<>();
    private EntradaListaEspera entrada;
    private AsignacionHuecoResponseDTO resultado;

    @FXML private Label etiquetaEntrada;
    @FXML private ComboBox<Recurso> comboRecurso;
    @FXML private TextField campoDesde;
    @FXML private TextField campoHasta;
    @FXML private Button botonBuscarHuecos;
    @FXML private TableView<HuecoDisponibleDTO> tablaHuecos;
    @FXML private TextField campoDuracion;
    @FXML private Label mensaje;
    @FXML private Button botonConfirmar;
    @FXML private Button botonCancelar;

    public DialogoAsignarHueco(GestorListasEsperaCliente gestor) {
        this(null, gestor);
    }

    public DialogoAsignarHueco(Window propietaria, GestorListasEsperaCliente gestor) {
        this.propietaria = propietaria;
        this.gestor = gestor;
    }

    /** Abre el diálogo modal para consultar huecos y asignar cita a {@code entrada}. */
    public static Optional<AsignacionHuecoResponseDTO> abrir(Window propietaria,
            GestorListasEsperaCliente gestor, EntradaListaEspera entrada) {
        return new DialogoAsignarHueco(propietaria, gestor).mostrar(entrada);
    }

    /** Muestra el diálogo modal y devuelve la asignación realizada si el usuario confirma. */
    public Optional<AsignacionHuecoResponseDTO> mostrar(EntradaListaEspera entrada) {
        this.entrada = entrada;
        FXMLLoader cargador = new FXMLLoader(
                DialogoAsignarHueco.class.getResource("DialogoAsignarHueco.fxml"));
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
        ventana.setTitle("Asignar hueco disponible · Entrada " + entrada.id());
        ventana.setScene(escena);
        ventana.showAndWait();
        return Optional.ofNullable(resultado);
    }

    @FXML
    private void initialize() {
        controles.put(ProtocoloListasEspera.CAMPO_RECURSO, comboRecurso);
        controles.put(ProtocoloListasEspera.CAMPO_DESDE, campoDesde);
        controles.put(ProtocoloListasEspera.CAMPO_HASTA, campoHasta);
        controles.put(ProtocoloListasEspera.CAMPO_INICIO, tablaHuecos);
        controles.put(ProtocoloListasEspera.CAMPO_DURACION, campoDuracion);

        int duracionEstimada = gestor.duracionTipoPrueba(entrada.idTipoPrueba());
        etiquetaEntrada.setText("Entrada nº " + entrada.id() + " · Paciente: " + entrada.dniPaciente()
                + " · " + gestor.nombreTipoPrueba(entrada.idTipoPrueba())
                + " (duración estimada: " + FormatosListasEspera.duracion(duracionEstimada) + ")");

        comboRecurso.setConverter(new StringConverter<>() {
            @Override
            public String toString(Recurso r) {
                return r == null ? "" : r.nombre();
            }

            @Override
            public Recurso fromString(String s) {
                return null;
            }
        });
        comboRecurso.getItems().setAll(gestor.recursos());
        if (!comboRecurso.getItems().isEmpty()) {
            comboRecurso.getSelectionModel().selectFirst();
        }

        LocalDate manana = LocalDate.now().plusDays(1);
        campoDesde.setText(FormatosListasEspera.fecha(manana));
        campoHasta.setText(FormatosListasEspera.fecha(manana.plusDays(6)));
        campoDuracion.setText(String.valueOf(duracionEstimada));

        columna(tablaHuecos, "Fecha", 110, h -> FormatosListasEspera.fecha(h.inicio().toLocalDate()));
        columna(tablaHuecos, "Inicio", 85, h -> FormatosListasEspera.hora(h.inicio().toLocalTime()));
        columna(tablaHuecos, "Fin", 85, h -> FormatosListasEspera.hora(h.fin().toLocalTime()));
        columna(tablaHuecos, "Recurso", 190, h -> gestor.nombreRecurso(h.idRecurso()));
        columna(tablaHuecos, "Duración", 90, h -> FormatosListasEspera.duracion(h.duracionMinutos()));

        tablaHuecos.setPlaceholder(new Label("Pulsa «Buscar huecos» para consultar disponibilidad."));
        tablaHuecos.getSelectionModel().selectedItemProperty()
                .addListener((obs, antes, ahora) -> actualizarConfirmar());

        mensaje.setText("Selecciona un recurso y un rango de fechas para buscar huecos libres.");
        estiloMensaje("mensaje-info");
        actualizarConfirmar();

        controles.values().forEach(c -> c.focusedProperty().addListener((obs, antes, ahora) -> {
            if (Boolean.TRUE.equals(ahora)) {
                c.getStyleClass().remove("campo-error");
            }
        }));
    }

    @FXML
    private void buscarHuecos() {
        limpiarErrores();
        Recurso recurso = comboRecurso.getValue();
        Integer idRecurso = recurso == null ? null : recurso.id();
        TareaListasEspera.ejecutar(
                () -> gestor.consultarHuecos(entrada.id(), idRecurso, campoDesde.getText(), campoHasta.getText()),
                this::ocupado,
                r -> {
                    if (r.exito()) {
                        tablaHuecos.getItems().setAll(r.valor());
                        if (r.valor().isEmpty()) {
                            tablaHuecos.setPlaceholder(new Label(r.mensaje()));
                            mostrarInfo(r.mensaje());
                        } else {
                            mostrarOk(r.mensaje());
                        }
                    } else {
                        tablaHuecos.getItems().clear();
                        marcarErrores(r);
                    }
                    actualizarConfirmar();
                });
    }

    @FXML
    private void confirmar() {
        HuecoDisponibleDTO hueco = tablaHuecos.getSelectionModel().getSelectedItem();
        if (hueco == null) {
            return;
        }
        limpiarErrores();
        TareaListasEspera.ejecutar(
                () -> gestor.asignarHueco(entrada.id(), hueco.idRecurso(), hueco.inicio(),
                        campoDuracion.getText()),
                this::ocupado,
                r -> {
                    if (r.exito()) {
                        resultado = r.valor();
                        cerrar();
                    } else {
                        marcarErrores(r);
                        refrescarHuecosTrasConflicto();
                    }
                });
    }

    @FXML
    private void cancelar() {
        cerrar();
    }

    private void refrescarHuecosTrasConflicto() {
        Recurso recurso = comboRecurso.getValue();
        if (recurso == null) {
            return;
        }
        TareaListasEspera.ejecutar(
                () -> gestor.consultarHuecos(entrada.id(), recurso.id(), campoDesde.getText(),
                        campoHasta.getText()),
                ocup -> {
                },
                r -> {
                    if (r.exito()) {
                        tablaHuecos.getItems().setAll(r.valor());
                    }
                    actualizarConfirmar();
                });
    }

    private void actualizarConfirmar() {
        botonConfirmar.setDisable(tablaHuecos.getSelectionModel().getSelectedItem() == null);
    }

    private void ocupado(boolean ocupado) {
        comboRecurso.setDisable(ocupado);
        campoDesde.setDisable(ocupado);
        campoHasta.setDisable(ocupado);
        botonBuscarHuecos.setDisable(ocupado);
        campoDuracion.setDisable(ocupado);
        botonCancelar.setDisable(ocupado);
        if (ocupado) {
            botonConfirmar.setDisable(true);
            mostrarInfo("Conectando con el servidor…");
        } else {
            actualizarConfirmar();
        }
    }

    private void limpiarErrores() {
        controles.values().forEach(c -> c.getStyleClass().remove("campo-error"));
    }

    private void marcarErrores(ResultadoListaEspera<?> r) {
        limpiarErrores();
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
        estiloMensaje("mensaje-error");
    }

    private void mostrarOk(String texto) {
        mensaje.setText(texto);
        estiloMensaje("mensaje-ok");
    }

    private void mostrarInfo(String texto) {
        mensaje.setText(texto);
        estiloMensaje("mensaje-info");
    }

    private void estiloMensaje(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private void cerrar() {
        ((Stage) botonCancelar.getScene().getWindow()).close();
    }

    private static void columna(TableView<HuecoDisponibleDTO> tabla, String titulo, double ancho,
            Function<HuecoDisponibleDTO, String> valor) {
        TableColumn<HuecoDisponibleDTO, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(fila -> new ReadOnlyStringWrapper(valor.apply(fila.getValue())));
        tabla.getColumns().add(c);
    }
}
