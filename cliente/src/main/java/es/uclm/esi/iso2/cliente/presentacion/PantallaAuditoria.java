package es.uclm.esi.iso2.cliente.presentacion;

import es.uclm.esi.iso2.cliente.logica.FormatosAuditoria;
import es.uclm.esi.iso2.cliente.logica.GestorAuditoriaCliente;
import es.uclm.esi.iso2.cliente.logica.MensajesAuditoria;
import es.uclm.esi.iso2.cliente.logica.ResultadoAuditoria;
import es.uclm.esi.iso2.comun.dominio.EventoAuditoria;
import es.uclm.esi.iso2.comun.dominio.FiltroAuditoria;
import es.uclm.esi.iso2.comun.dominio.PaginaEventos;
import es.uclm.esi.iso2.comun.dominio.ResultadoEvento;
import es.uclm.esi.iso2.comun.dominio.TipoAuditoria;
import es.uclm.esi.iso2.comun.protocolo.CodigoError;
import es.uclm.esi.iso2.comun.protocolo.ProtocoloAuditoria;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public class PantallaAuditoria {

    public static final String TIPO_ACTIVIDADES = "Actividades";
    public static final String TIPO_ACCESOS_CLINICOS = "Accesos a datos clínicos";
    public static final String RESULTADO_TODOS = "Todos";
    public static final String RESULTADO_EXITO = "Éxito";
    public static final String RESULTADO_FALLO = "Fallo";
    public static final String RESULTADO_DENEGADO = "Denegado";

    private final GestorAuditoriaCliente gestor;
    private int paginaActual = 1;
    private int totalPaginas;

    @FXML private TextField filtroDesde;
    @FXML private TextField filtroHasta;
    @FXML private TextField filtroUsuario;
    @FXML private TextField filtroOperacion;
    @FXML private TextField filtroPaciente;
    @FXML private ComboBox<String> comboResultado;
    @FXML private ComboBox<String> comboTipo;
    @FXML private Button botonConsultar;
    @FXML private Button botonLimpiar;
    @FXML private Button botonAnterior;
    @FXML private Button botonSiguiente;
    @FXML private Button botonDetalle;
    @FXML private TableView<EventoAuditoria> tablaAuditoria;
    @FXML private Label etiquetaPagina;
    @FXML private Label etiquetaTotal;
    @FXML private Label mensaje;

    public PantallaAuditoria(GestorAuditoriaCliente gestor) {
        this.gestor = gestor;
    }

    @FXML
    private void initialize() {
        columna("Fecha y hora", 150, e -> FormatosAuditoria.fechaHora(e.fechaHora()));
        columna("Usuario", 110, e -> FormatosAuditoria.textoOGuion(e.idUsuario()));
        columna("Rol", 120, e -> e.rol() == null ? "—" : e.rol().name());
        columna("Operación", 190, e -> FormatosAuditoria.textoOGuion(e.operacion()));
        columna("Módulo", 170, e -> FormatosAuditoria.modulo(e.modulo()));
        columna("Entidad", 150, e -> entidad(e));
        columna("Paciente", 110, e -> FormatosAuditoria.textoOGuion(e.paciente()));
        columna("Resultado", 100, e -> FormatosAuditoria.resultado(e.resultado()));
        tablaAuditoria.setPlaceholder(new Label(MensajesAuditoria.SIN_EVENTOS));
        tablaAuditoria.getSelectionModel().selectedItemProperty()
                .addListener((o, antes, ahora) -> botonDetalle.setDisable(ahora == null));
        tablaAuditoria.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                verDetalle();
            }
        });

        comboResultado.setItems(FXCollections.observableArrayList(
                RESULTADO_TODOS, RESULTADO_EXITO, RESULTADO_FALLO, RESULTADO_DENEGADO));
        comboResultado.getSelectionModel().selectFirst();
        comboTipo.setItems(FXCollections.observableArrayList(TIPO_ACTIVIDADES, TIPO_ACCESOS_CLINICOS));
        comboTipo.getSelectionModel().selectFirst();
        ponerFiltrosPorDefecto();
        consultar(1);
    }

    private void columna(String titulo, double ancho, Function<EventoAuditoria, String> valor) {
        TableColumn<EventoAuditoria, String> c = new TableColumn<>(titulo);
        c.setPrefWidth(ancho);
        c.setCellValueFactory(f -> new ReadOnlyStringWrapper(valor.apply(f.getValue())));
        tablaAuditoria.getColumns().add(c);
    }

    private static String entidad(EventoAuditoria evento) {
        String entidad = FormatosAuditoria.textoOGuion(evento.entidad());
        String idEntidad = evento.idEntidad();
        return idEntidad == null || idEntidad.isBlank() ? entidad : entidad + " " + idEntidad;
    }

    @FXML
    private void consultar() {
        consultar(1);
    }

    private void consultar(int pagina) {
        EntradaFiltro entrada = leerFiltro();
        if (entrada.error() != null) {
            mostrarError(entrada.error());
            return;
        }
        FiltroAuditoria filtros = entrada.filtro();
        TareaAuditoria.ejecutar(() -> gestor.consultar(filtros, pagina), this::ocupado, resultado -> {
            limpiarMarcas();
            if (resultado.exito()) {
                mostrarPagina(resultado.valor(), resultado.mensaje());
            } else {
                mostrarError(resultado);
            }
        });
    }

    private EntradaFiltro leerFiltro() {
        Optional<LocalDate> desde = FormatosAuditoria.fecha(filtroDesde.getText());
        if (desde.isEmpty() && !vacio(filtroDesde.getText())) {
            return EntradaFiltro.error(ProtocoloAuditoria.CAMPO_DESDE, CodigoError.CAMPO_NO_VALIDO);
        }
        Optional<LocalDate> hasta = FormatosAuditoria.fecha(filtroHasta.getText());
        if (hasta.isEmpty() && !vacio(filtroHasta.getText())) {
            return EntradaFiltro.error(ProtocoloAuditoria.CAMPO_HASTA, CodigoError.CAMPO_NO_VALIDO);
        }
        String operacion = filtroOperacion.getText() == null ? "" : filtroOperacion.getText().strip();
        boolean esModulo = operacion.startsWith("CU");
        ResultadoEvento resultado = resultadoSeleccionado();
        TipoAuditoria tipo = TIPO_ACCESOS_CLINICOS.equals(comboTipo.getValue())
                ? TipoAuditoria.ACCESOS_CLINICOS
                : TipoAuditoria.ACTIVIDADES;
        return EntradaFiltro.correcta(new FiltroAuditoria(desde.orElse(null), hasta.orElse(null),
                filtroUsuario.getText(), esModulo ? "" : operacion, esModulo ? operacion : "",
                filtroPaciente.getText(), resultado, tipo));
    }

    private ResultadoEvento resultadoSeleccionado() {
        String opcion = comboResultado.getValue();
        if (RESULTADO_EXITO.equals(opcion)) {
            return ResultadoEvento.EXITO;
        }
        if (RESULTADO_FALLO.equals(opcion)) {
            return ResultadoEvento.FALLO;
        }
        if (RESULTADO_DENEGADO.equals(opcion)) {
            return ResultadoEvento.DENEGADO;
        }
        return null;
    }

    private void mostrarPagina(PaginaEventos pagina, String texto) {
        paginaActual = pagina.pagina();
        totalPaginas = pagina.totalPaginas();
        List<EventoAuditoria> eventos = pagina.eventos();
        tablaAuditoria.setItems(FXCollections.observableArrayList(eventos));
        tablaAuditoria.setPlaceholder(new Label(texto));
        etiquetaPagina.setText(totalPaginas == 0
                ? "Página 1 de 1"
                : "Página " + paginaActual + " de " + totalPaginas);
        etiquetaTotal.setText(MensajesAuditoria.recuento(pagina.total()));
        botonAnterior.setDisable(paginaActual <= 1);
        botonSiguiente.setDisable(totalPaginas == 0 || paginaActual >= totalPaginas);
        botonDetalle.setDisable(true);
        informar(texto);
    }

    @FXML
    private void anterior() {
        if (paginaActual > 1) {
            consultar(paginaActual - 1);
        }
    }

    @FXML
    private void siguiente() {
        if (totalPaginas > 0 && paginaActual < totalPaginas) {
            consultar(paginaActual + 1);
        }
    }

    @FXML
    private void limpiar() {
        filtroUsuario.clear();
        filtroOperacion.clear();
        filtroPaciente.clear();
        comboResultado.getSelectionModel().selectFirst();
        comboTipo.getSelectionModel().selectFirst();
        ponerFiltrosPorDefecto();
        consultar(1);
    }

    private void ponerFiltrosPorDefecto() {
        FiltroAuditoria defecto = gestor.filtrosPorDefecto();
        filtroDesde.setText(FormatosAuditoria.fecha(defecto.desde()));
        filtroHasta.setText(FormatosAuditoria.fecha(defecto.hasta()));
    }

    @FXML
    private void verDetalle() {
        EventoAuditoria evento = tablaAuditoria.getSelectionModel().getSelectedItem();
        if (evento == null) {
            return;
        }
        TareaAuditoria.ejecutar(() -> gestor.obtener(evento.id()), this::ocupado, resultado -> {
            if (resultado.exito()) {
                informar("");
                mostrarDetalle(resultado.valor());
            } else {
                mostrarError(resultado);
            }
        });
    }

    private void mostrarDetalle(EventoAuditoria e) {
        GridPane datos = new GridPane();
        datos.setHgap(12);
        datos.setVgap(7);
        fila(datos, 0, "Fecha y hora", FormatosAuditoria.fechaHora(e.fechaHora()));
        fila(datos, 1, "Usuario y rol", FormatosAuditoria.textoOGuion(e.idUsuario())
                + " · " + (e.rol() == null ? "—" : e.rol().name()));
        fila(datos, 2, "Operación", FormatosAuditoria.textoOGuion(e.operacion())
                + " · " + FormatosAuditoria.textoOGuion(e.descripcionOperacion()));
        fila(datos, 3, "Módulo / CU", FormatosAuditoria.modulo(e.modulo()));
        fila(datos, 4, "Entidad e id", entidad(e));
        fila(datos, 5, "Paciente", FormatosAuditoria.textoOGuion(e.paciente()));
        fila(datos, 6, "Resultado", FormatosAuditoria.resultado(e.resultado()));
        fila(datos, 7, "Motivo", FormatosAuditoria.textoOGuion(e.motivo()));
        fila(datos, 8, "Detalle", FormatosAuditoria.textoOGuion(e.detalle()));
        fila(datos, 9, "Acceso clínico", FormatosAuditoria.accesoClinico(e.accesoClinico()));

        Label nota = new Label("Solo identificadores: no se muestran datos clínicos ni texto libre del paciente. "
                + "El registro es de solo lectura.");
        nota.setWrapText(true);
        VBox contenido = new VBox(12, datos, nota);
        contenido.setPadding(new Insets(10));

        Dialog<Void> dialogo = new Dialog<>();
        dialogo.initOwner(mensaje.getScene().getWindow());
        dialogo.setTitle("Detalle del evento de auditoría");
        dialogo.getDialogPane().setContent(contenido);
        dialogo.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialogo.getDialogPane().setPrefWidth(620);
        dialogo.showAndWait();
    }

    private static void fila(GridPane rejilla, int fila, String etiqueta, String valor) {
        Label nombre = new Label(etiqueta + ":");
        nombre.setStyle("-fx-font-weight: bold;");
        Label dato = new Label(valor);
        dato.setWrapText(true);
        rejilla.addRow(fila, nombre, dato);
    }

    private void ocupado(boolean ocupado) {
        botonConsultar.setDisable(ocupado);
        botonLimpiar.setDisable(ocupado);
        if (ocupado) {
            botonAnterior.setDisable(true);
            botonSiguiente.setDisable(true);
            botonDetalle.setDisable(true);
            informar("Conectando con el servidor…");
        } else {
            botonAnterior.setDisable(paginaActual <= 1);
            botonSiguiente.setDisable(totalPaginas == 0 || paginaActual >= totalPaginas);
            botonDetalle.setDisable(tablaAuditoria.getSelectionModel().getSelectedItem() == null);
        }
    }

    private void mostrarError(ResultadoAuditoria<?> resultado) {
        mensaje.setText(resultado.mensaje());
        estilo("mensaje-error");
        resultado.campo().ifPresent(this::marcar);
    }

    private void marcar(String campo) {
        TextField afectado = switch (campo) {
            case ProtocoloAuditoria.CAMPO_DESDE -> filtroDesde;
            case ProtocoloAuditoria.CAMPO_HASTA -> filtroHasta;
            case ProtocoloAuditoria.CAMPO_USUARIO -> filtroUsuario;
            case ProtocoloAuditoria.CAMPO_OPERACION -> filtroOperacion;
            case ProtocoloAuditoria.CAMPO_PACIENTE -> filtroPaciente;
            default -> null;
        };
        if (afectado != null) {
            afectado.getStyleClass().add("campo-error");
            afectado.requestFocus();
        }
    }

    private void limpiarMarcas() {
        filtroDesde.getStyleClass().remove("campo-error");
        filtroHasta.getStyleClass().remove("campo-error");
        filtroUsuario.getStyleClass().remove("campo-error");
        filtroOperacion.getStyleClass().remove("campo-error");
        filtroPaciente.getStyleClass().remove("campo-error");
    }

    private void informar(String texto) {
        mensaje.setText(texto);
        estilo("mensaje-info");
    }

    private void estilo(String clase) {
        mensaje.getStyleClass().removeAll("mensaje-ok", "mensaje-error", "mensaje-info");
        mensaje.getStyleClass().add(clase);
    }

    private static boolean vacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private record EntradaFiltro(FiltroAuditoria filtro, ResultadoAuditoria<PaginaEventos> error) {

        static EntradaFiltro correcta(FiltroAuditoria filtro) {
            return new EntradaFiltro(filtro, null);
        }

        static EntradaFiltro error(String campo, CodigoError codigo) {
            return new EntradaFiltro(null,
                    ResultadoAuditoria.error(MensajesAuditoria.mensaje(codigo, campo), campo));
        }
    }
}
