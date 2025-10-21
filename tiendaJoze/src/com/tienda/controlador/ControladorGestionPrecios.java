package com.tienda.controlador;

import com.tienda.modelo.Producto;
import com.tienda.modelo.ModeloProducto;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.SQLException;
import java.time.LocalDate;

public class ControladorGestionPrecios {
    @FXML private TableView<Producto> tablaProductos;
    @FXML private TableColumn<Producto, String> columnaCodigo;
    @FXML private TableColumn<Producto, String> columnaDescripcion;
    @FXML private TableColumn<Producto, Double> columnaPrecio;
    @FXML private TableColumn<Producto, String> columnaMarca;
    @FXML private TableColumn<Producto, String> columnaCategoria;
    @FXML private TableColumn<Producto, String> columnaTemporada;
    @FXML private TableColumn<Producto, String> columnaTipoPrecio;
    @FXML private TableColumn<Producto, Double> columnaDescuento;
    @FXML private TableColumn<Producto, LocalDate> columnaFechaFin;

    @FXML private TextField campoNuevoPrecio;
    @FXML private TextField campoPorcentajeIndividual;
    @FXML private ComboBox<String> comboTipoEspecialIndividual;
    @FXML private TextField campoDescuentoIndividual;
    @FXML private DatePicker dateFinIndividual;

    @FXML private ComboBox<String> comboCriterioMasivo;
    @FXML private ComboBox<String> comboValorMasivo;
    @FXML private TextField campoPorcentajeMasivo;

    @FXML private ComboBox<String> comboTipoEspecialMasivo;
    @FXML private ComboBox<String> comboCriterioEspecialMasivo;
    @FXML private ComboBox<String> comboValorEspecialMasivo;
    @FXML private TextField campoDescuentoMasivo;
    @FXML private DatePicker dateFinMasivo;

    private ModeloProducto modeloProducto;
    private ObservableList<Producto> productos;
    private Producto productoSeleccionado;

    @FXML private void initialize() {
        modeloProducto = new ModeloProducto();
        productos = FXCollections.observableArrayList();
        configurarColumnas();
        cargarProductos();
        cargarCombos();

        tablaProductos.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> productoSeleccionado = newVal);

        comboCriterioMasivo.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> cargarValoresMasivo(newVal, comboValorMasivo));
        comboCriterioEspecialMasivo.getSelectionModel().selectedItemProperty().addListener((obs, old, newVal) -> cargarValoresMasivo(newVal, comboValorEspecialMasivo));
    }

    private void configurarColumnas() {
        columnaCodigo.setCellValueFactory(new PropertyValueFactory<>("codigo"));
        columnaDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        columnaPrecio.setCellValueFactory(new PropertyValueFactory<>("precio"));
        columnaMarca.setCellValueFactory(new PropertyValueFactory<>("marca"));
        columnaCategoria.setCellValueFactory(new PropertyValueFactory<>("categoria"));
        columnaTemporada.setCellValueFactory(new PropertyValueFactory<>("temporada"));
        columnaTipoPrecio.setCellValueFactory(new PropertyValueFactory<>("tipoPrecioProducto"));
        columnaDescuento.setCellValueFactory(new PropertyValueFactory<>("descuentoProducto"));
        columnaFechaFin.setCellValueFactory(new PropertyValueFactory<>("fechaFinEspecial"));
        tablaProductos.setItems(productos);
    }

    private void cargarProductos() {
        try {
            productos.setAll(modeloProducto.obtenerProductos());
        } catch (SQLException e) {
            mostrarError("Error al cargar productos: " + e.getMessage());
        }
    }

    private void cargarCombos() {
        try {
            // Inicializar ComboBox para tipo de promoción/liquidación
            comboTipoEspecialIndividual.setItems(FXCollections.observableArrayList("Promocion", "Liquidacion"));
            comboTipoEspecialMasivo.setItems(FXCollections.observableArrayList("Promocion", "Liquidacion"));
            
            // Inicializar ComboBox para criterios
            comboCriterioMasivo.setItems(FXCollections.observableArrayList("Categoria", "Marca", "Temporada"));
            comboCriterioEspecialMasivo.setItems(FXCollections.observableArrayList("Categoria", "Marca", "Temporada"));
            
            // Limpiar los ComboBox de valores (se cargan dinámicamente)
            comboValorMasivo.getItems().clear();
            comboValorEspecialMasivo.getItems().clear();
        } catch (Exception e) {
            mostrarError("Error al cargar combos: " + e.getMessage());
        }
    }

    private void cargarValoresMasivo(String criterio, ComboBox<String> combo) {
        try {
            combo.getItems().clear();
            if ("Categoria".equals(criterio)) {
                combo.getItems().addAll(modeloProducto.obtenerCategorias());
            } else if ("Marca".equals(criterio)) {
                combo.getItems().addAll(modeloProducto.obtenerMarcas());
            } else if ("Temporada".equals(criterio)) {
                combo.getItems().addAll(modeloProducto.obtenerTemporadas());
            }
        } catch (SQLException e) {
            mostrarError("Error al cargar valores: " + e.getMessage());
        }
    }

    @FXML private void aplicarPrecioIndividual() {
        if (productoSeleccionado == null) { mostrarError("Seleccione un producto."); return; }
        try {
            double nuevoPrecio = Double.parseDouble(campoNuevoPrecio.getText().trim());
            if (nuevoPrecio < 0) { mostrarError("Precio no puede ser negativo."); return; }
            modeloProducto.actualizarPrecioIndividual(productoSeleccionado.getCodigo(), nuevoPrecio);
            cargarProductos();
            mostrarInfo("Precio actualizado.");
        } catch (NumberFormatException | SQLException e) {
            mostrarError("Error: " + e.getMessage());
        }
    }

    @FXML private void aplicarPorcentajeIndividual() {
        if (productoSeleccionado == null) { mostrarError("Seleccione un producto."); return; }
        try {
            double porcentaje = Double.parseDouble(campoPorcentajeIndividual.getText().trim());
            modeloProducto.aplicarPorcentajeIndividual(productoSeleccionado.getCodigo(), porcentaje);
            cargarProductos();
            mostrarInfo("Porcentaje aplicado.");
        } catch (NumberFormatException | SQLException e) {
            mostrarError("Error: " + e.getMessage());
        }
    }

    @FXML private void aplicarEspecialIndividual() {
        if (productoSeleccionado == null) { mostrarError("Seleccione un producto."); return; }
        try {
            String tipo = comboTipoEspecialIndividual.getValue();
            double descuento = Double.parseDouble(campoDescuentoIndividual.getText().trim());
            LocalDate fechaFin = dateFinIndividual.getValue();
            if (tipo == null) { mostrarError("Seleccione un tipo de promoción/liquidación."); return; }
            if (descuento < 0 || descuento > 100) { mostrarError("Descuento entre 0-100."); return; }
            if (fechaFin == null || fechaFin.isBefore(LocalDate.now())) { mostrarError("Fecha fin futura."); return; }
            modeloProducto.aplicarEspecialIndividual(productoSeleccionado.getCodigo(), tipo, descuento, fechaFin);
            cargarProductos();
            mostrarInfo(tipo + " aplicada.");
        } catch (NumberFormatException | SQLException e) {
            mostrarError("Error: " + e.getMessage());
        }
    }

    @FXML private void aplicarPorcentajeMasivo() {
        try {
            String criterio = comboCriterioMasivo.getValue();
            String valor = comboValorMasivo.getValue();
            double porcentaje = Double.parseDouble(campoPorcentajeMasivo.getText().trim());
            if (criterio == null || valor == null) { mostrarError("Seleccione criterio y valor."); return; }
            modeloProducto.actualizarPreciosMasivos(criterio.toLowerCase(), valor, porcentaje);
            cargarProductos();
            mostrarInfo("Ajuste masivo aplicado.");
        } catch (NumberFormatException | SQLException e) {
            mostrarError("Error: " + e.getMessage());
        }
    }

    @FXML private void aplicarEspecialMasivo() {
        try {
            String tipo = comboTipoEspecialMasivo.getValue();
            String criterio = comboCriterioEspecialMasivo.getValue();
            String valor = comboValorEspecialMasivo.getValue();
            double descuento = Double.parseDouble(campoDescuentoMasivo.getText().trim());
            LocalDate fechaFin = dateFinMasivo.getValue();
            if (tipo == null || criterio == null || valor == null) { mostrarError("Seleccione tipo, criterio y valor."); return; }
            if (descuento < 0 || descuento > 100) { mostrarError("Descuento entre 0-100."); return; }
            if (fechaFin == null || fechaFin.isBefore(LocalDate.now())) { mostrarError("Fecha fin futura."); return; }
            modeloProducto.aplicarEspecialMasivo(criterio.toLowerCase(), valor, tipo, descuento, fechaFin);
            cargarProductos();
            mostrarInfo(tipo + " masiva aplicada.");
        } catch (NumberFormatException | SQLException e) {
            mostrarError("Error: " + e.getMessage());
        }
    }

    private void mostrarError(String msg) {
        new Alert(AlertType.ERROR, msg).showAndWait();
    }

    private void mostrarInfo(String msg) {
        new Alert(AlertType.INFORMATION, msg).showAndWait();
    }
}