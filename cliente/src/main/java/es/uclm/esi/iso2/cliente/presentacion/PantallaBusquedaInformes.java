package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosInformes;
import es.uclm.esi.iso2.cliente.logica.GestorInformesCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesErrorInformes;
import es.uclm.esi.iso2.cliente.logica.ResultadoInformes;
import es.uclm.esi.iso2.comun.dominio.EstadoInforme;
import es.uclm.esi.iso2.comun.dominio.Informe;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Controlador de la pantalla de búsqueda de informes (frontera PantallaBusquedaInformes, diseño
 * de CU09). Solo muestra lo que devuelve {@link GestorInformesCliente}; no contiene lógica
 * (DEC-060 y DEC-073).
 */
public class PantallaBusquedaInformes {

    private static final String TODOS = "Todos";

    private final GestorInformesCliente gestor;

    @FXML private TextField filtroDni;
    @FXML private TextField filtroPrueba;
    @FXML private DatePicker filtroDesde;
    @FXML private DatePicker filtroHasta;
    @FXML private ComboBox<String> filtroEstado;
    @FXML private Button botonBuscar;
    @FXML private Button botonLimpiar;
    @FXML private Button botonNuevo;
    @FXML private TableView<Informe> tabla;
    @FXML private TableColumn<Informe, String> columnaId;
    @FXML private TableColumn<Informe, String> columnaPrueba;
    @FXML private TableColumn<Informe, String> columnaPaciente;
    @FXML private TableColumn<Informe, String> columnaEstado;
    @FXML private TableColumn<Informe, String> columnaCreado;
    @FXML private TableColumn<Informe, String> columnaFinalizado;
    @FXML private Button botonAbrir;
    @FXML private Label mensaje;

    public PantallaBusquedaInformes(GestorInformesCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        filtroEstado.getItems().add(TODOS);
        for (EstadoInforme estado : EstadoInforme.values()) {
            filtroEstado.getItems().add(FormatosInformes.estado(estado));
        }
        filtroEstado.getSelectionModel().select(0);
        // Las fechas se eligen en el calendario: así no hay texto de fecha que interpretar
        filtroDesde.setEditable(false);
        filtroHasta.setEditable(false);

        columna(columnaId, i -> String.valueOf(i.id()));
        columna(columnaPrueba, i -> String.valueOf(i.idPrueba()));
        columna(columnaPaciente, Informe::dni);
        columna(columnaEstado, i -> FormatosInformes.estado(i.estado()));
        columna(columnaCreado, i -> FormatosInformes.fechaHora(i.fechaCreacion()));
        columna(columnaFinalizado, i -> FormatosInformes.fechaHora(i.fechaFinalizacion()));
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, antes, ahora) -> actualizarBotones());
        tabla.setRowFactory(t -> {
            TableRow<Informe> fila = new TableRow<>();
            fila.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !fila.isEmpty()) {
                    abrir();
                }
            });
            return fila;
        });
        controles().values().forEach(c -> c.focusedProperty().addListener((obs, antes, ahora) -> {
            if (Boolean.TRUE.equals(ahora)) {
                c.getStyleClass().remove("campo-error");
            }
        }));
        mostrarInfo("Busca informes con los filtros (todos son opcionales) o crea uno nuevo.");
    }

    @FXML
    private void buscar() {
        String dni = filtroDni.getText();
        String prueba = filtroPrueba.getText();
        EstadoInforme estado = estadoElegido();
        var desde = filtroDesde.getValue();
        var hasta = filtroHasta.getValue();
        TareaInformes.ejecutar(() -> gestor.buscar(dni, prueba, desde, hasta, estado), this::ocupado, r -> {
            marcarErrores(r);
            if (r.exito()) {
                tabla.getItems().setAll(r.valor());
            }
            mostrarMensaje(r);
        });
    }

    @FXML
    private void limpiar() {
        filtroDni.clear();
        filtroPrueba.clear();
        filtroDesde.setValue(null);
        filtroHasta.setValue(null);
        filtroEstado.getSelectionModel().select(0);
        controles().values().forEach(c -> c.getStyleClass().remove("campo-error"));
        tabla.getItems().clear();
        mostrarInfo("Filtros borrados.");
    }

    @FXML
    private void nuevoInforme() {
        FormularioInforme.abrir(ventana(), gestor, null).ifPresent(this::tratarGuardado);
    }

    @FXML
    private void abrir() {
        Informe informe = tabla.getSelectionModel().getSelectedItem();
        if (informe == null) {
            return;
        }
        FormularioInforme.abrir(ventana(), gestor, informe).ifPresent(this::tratarGuardado);
    }

    private void tratarGuardado(ResultadoInformes<Informe> resultado) {
        Informe informe = resultado.valor();
        if (!sustituir(informe)) {
            tabla.getItems().add(informe);
        }
        tabla.getSelectionModel().select(informe);
        mostrarMensaje(resultado);
    }

    /** Cambia en la tabla el informe con el mismo número. Devuelve {@code false} si no estaba. */
    private boolean sustituir(Informe informe) {
        List<Informe> filas = tabla.getItems();
        for (int i = 0; i < filas.size(); i++) {
            if (filas.get(i).id() == informe.id()) {
                filas.set(i, informe);
                return true;
            }
        }
        return false;
    }

    private EstadoInforme estadoElegido() {
        int indice = filtroEstado.getSelectionModel().getSelectedIndex();
        return indice <= 0 ? null : EstadoInforme.values()[indice - 1];
    }

    /** Controles de los filtros, por el nombre de campo que usa {@link GestorInformesCliente}. */
    private Map<String, Control> controles() {
        return Map.of("dni", filtroDni, MensajesErrorInformes.CAMPO_PRUEBA, filtroPrueba, "hasta", filtroHasta);
    }

    private void marcarErrores(ResultadoInformes<?> r) {
        controles().values().forEach(c -> c.getStyleClass().remove("campo-error"));
        for (String campo : r.camposConError()) {
            Control control = controles().get(campo);
            if (control != null) {
                control.getStyleClass().add("campo-error");
            }
        }
    }

    private void actualizarBotones() {
        botonAbrir.setDisable(tabla.getSelectionModel().getSelectedItem() == null);
    }

    private void ocupado(boolean ocupado) {
        filtroDni.setDisable(ocupado);
        filtroPrueba.setDisable(ocupado);
        filtroDesde.setDisable(ocupado);
        filtroHasta.setDisable(ocupado);
        filtroEstado.setDisable(ocupado);
        botonBuscar.setDisable(ocupado);
        botonLimpiar.setDisable(ocupado);
        botonNuevo.setDisable(ocupado);
        if (ocupado) {
            botonAbrir.setDisable(true);
            mostrarInfo("Conectando con el servidor…");
        } else {
            actualizarBotones();
        }
    }

    private void mostrarMensaje(ResultadoInformes<?> resultado) {
        mensaje.setText(resultado.mensaje() == null ? "" : resultado.mensaje());
        estilo(resultado.exito() ? "mensaje-ok" : "mensaje-error");
    }

    private void mostrarInfo(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private Window ventana() {
        return tabla.getScene().getWindow();
    }

    private static void columna(TableColumn<Informe, String> columna, Function<Informe, String> valor) {
        columna.setCellValueFactory(fila -> new ReadOnlyStringWrapper(valor.apply(fila.getValue())));
    }
}
