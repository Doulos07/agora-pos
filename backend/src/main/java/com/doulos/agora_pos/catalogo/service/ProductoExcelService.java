package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.domain.AjustadorStockMasivo;
import com.doulos.agora_pos.catalogo.dto.producto.ErrorFilaExcel;
import com.doulos.agora_pos.catalogo.dto.producto.ImportacionExcelResponse;
import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.ProductoCodigo;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProductoExcelService {

    private static final String HOJA_PRODUCTOS = "Productos";
    private static final String HOJA_CATALOGOS = "Catalogos";
    private static final String MOTIVO_AJUSTE = "Ajuste masivo por Excel";

    private static final String[] ENCABEZADOS = {
            "id", "sku", "nombre", "categoria", "rubro", "plu", "unidad_medida",
            "precio_compra", "precio_venta", "controla_stock", "stock_minimo",
            "activo", "stock_actual", "nuevo_stock", "codigo_barras"
    };

    private final ProductoRepository productoRepository;
    private final ProductoCodigoRepository productoCodigoRepository;
    private final HistorialPrecioRepository historialPrecioRepository;
    private final CategoriaRepository categoriaRepository;
    private final RubroRepository rubroRepository;
    private final AjustadorStockMasivo ajustadorStockMasivo;

    @Transactional(readOnly = true)
    public byte[] exportarExcel(Long categoriaId, Long rubroId, boolean soloActivos) {
        List<Producto> productos = productoRepository.buscar(null, categoriaId, rubroId, soloActivos);
        List<Categoria> categorias = categoriaRepository.findByActivoTrueOrderByNombreAsc();
        List<Rubro> rubros = rubroRepository.findByActivoTrueOrderByNombreAsc();

        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet hoja = wb.createSheet(HOJA_PRODUCTOS);
            Sheet catalogos = wb.createSheet(HOJA_CATALOGOS);

            CellStyle estiloHeader = crearEstiloHeader(wb);
            CellStyle estiloSoloLectura = crearEstiloSoloLectura(wb);

            // Escribe encabezados y congela la primera fila
            Row header = hoja.createRow(0);
            for (int i = 0; i < ENCABEZADOS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(ENCABEZADOS[i]);
                cell.setCellStyle(estiloHeader);
            }
            hoja.createFreezePane(0, 1);

            // Carga hoja auxiliar de catálogos para desplegables
            cargarHojaCatalogos(catalogos, categorias, rubros);

            int rowIdx = 1;
            for (Producto p : productos) {
                Row row = hoja.createRow(rowIdx++);
                Cell cId = row.createCell(0);
                cId.setCellValue(p.getId());
                cId.setCellStyle(estiloSoloLectura);

                if (p.getSku() != null) row.createCell(1).setCellValue(neutralizarFormula(p.getSku()));
                row.createCell(2).setCellValue(neutralizarFormula(p.getNombre()));
                row.createCell(3).setCellValue(neutralizarFormula(p.getCategoria().getNombre()));
                row.createCell(4).setCellValue(neutralizarFormula(p.getRubro().getNombre()));
                if (p.getPlu() != null) row.createCell(5).setCellValue(p.getPlu());
                row.createCell(6).setCellValue(p.getUnidadMedida().name());
                row.createCell(7).setCellValue(p.getPrecioCompra().doubleValue());
                row.createCell(8).setCellValue(p.getPrecioVenta().doubleValue());
                row.createCell(9).setCellValue(p.isControlaStock() ? "SI" : "NO");
                row.createCell(10).setCellValue(p.getStockMinimo().doubleValue());
                row.createCell(11).setCellValue(p.isActivo() ? "SI" : "NO");

                Cell cStock = row.createCell(12);
                cStock.setCellValue(p.getStockActual().doubleValue());
                cStock.setCellStyle(estiloSoloLectura);

                // Columna 13 (nuevo_stock) queda intencionalmente vacía
                obtenerPrimerCodigoUnitario(p.getId())
                        .ifPresent(cod -> row.createCell(14).setCellValue(neutralizarFormula(cod)));
            }

            agregarDesplegables(hoja, categorias.size(), rubros.size(), Math.max(rowIdx + 200, 500));
            for (int i = 0; i < ENCABEZADOS.length; i++) {
                hoja.autoSizeColumn(i);
            }

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el archivo Excel", e);
        }
    }

    @Transactional
    public ImportacionExcelResponse importarExcel(MultipartFile archivo, boolean soloValidar, Usuario usuario) {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("El archivo Excel es obligatorio");
        }
        String originalName = archivo.getOriginalFilename();
        if (originalName != null) {
            String lower = originalName.toLowerCase(Locale.ROOT);
            if (!lower.endsWith(".xlsx") && !lower.endsWith(".xls")) {
                throw new IllegalArgumentException("Formato no soportado: subí un archivo .xlsx o .xls");
            }
        }

        List<FilaLeida> filas = leerArchivo(archivo);
        List<ErrorFilaExcel> errores = new ArrayList<>();

        Map<String, Categoria> categoriasPorNombre = new HashMap<>();
        categoriaRepository.findByActivoTrueOrderByNombreAsc()
                .forEach(c -> categoriasPorNombre.put(c.getNombre().toLowerCase(Locale.ROOT), c));

        Map<String, Rubro> rubrosPorNombre = new HashMap<>();
        rubroRepository.findByActivoTrueOrderByNombreAsc()
                .forEach(r -> rubrosPorNombre.put(r.getNombre().toLowerCase(Locale.ROOT), r));

        // Bloquea existentes en orden ascendente de ID para evitar deadlocks
        Map<Long, Producto> existentesBloqueados = new HashMap<>();
        filas.stream()
                .map(FilaLeida::id)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .forEach(id -> productoRepository.findByIdForUpdate(id)
                        .ifPresent(p -> existentesBloqueados.put(id, p)));

        Set<Long> idsVistos = new HashSet<>();
        Set<String> skusVistos = new HashSet<>();
        Set<Integer> plusVistos = new HashSet<>();
        Set<String> codigosVistos = new HashSet<>();
        List<FilaValidada> validadas = new ArrayList<>();

        for (FilaLeida f : filas) {
            validarFila(
                    f, existentesBloqueados, categoriasPorNombre, rubrosPorNombre,
                    idsVistos, skusVistos, plusVistos, codigosVistos, errores, validadas
            );
        }

        if (!errores.isEmpty()) {
            return new ImportacionExcelResponse(false, soloValidar, 0, 0, 0, 0, errores);
        }

        int aCrear = 0, aActualizar = 0, cambiosPrecio = 0, ajustesStock = 0;

        for (FilaValidada v : validadas) {
            if (v.existente() == null) {
                aCrear++;
                if (v.nuevoStock() != null && v.controlaStock() && v.nuevoStock().compareTo(BigDecimal.ZERO) > 0) {
                    ajustesStock++;
                }
            } else {
                aActualizar++;
                if (v.existente().getPrecioCompra().compareTo(v.precioCompra()) != 0
                        || v.existente().getPrecioVenta().compareTo(v.precioVenta()) != 0) {
                    cambiosPrecio++;
                }
                if (v.nuevoStock() != null && v.controlaStock()
                        && v.nuevoStock().compareTo(v.existente().getStockActual()) != 0) {
                    ajustesStock++;
                }
            }
        }

        if (soloValidar) {
            return new ImportacionExcelResponse(true, true, aCrear, aActualizar, cambiosPrecio, ajustesStock, List.of());
        }

        // Aplica altas, ediciones, historial de precios y ajustes de stock en la misma transacción
        for (FilaValidada v : validadas) {
            Producto producto;
            if (v.existente() == null) {
                producto = Producto.builder()
                        .sku(v.sku())
                        .nombre(v.nombre())
                        .categoria(v.categoria())
                        .rubro(v.rubro())
                        .plu(v.plu())
                        .unidadMedida(v.unidadMedida())
                        .precioCompra(v.precioCompra())
                        .precioVenta(v.precioVenta())
                        .controlaStock(v.controlaStock())
                        .stockMinimo(v.stockMinimo())
                        .activo(v.activo())
                        .build();
                producto = productoRepository.saveAndFlush(producto);
            } else {
                producto = v.existente();
                if (v.unidadMedida() == UnidadMedida.UNIDAD
                        && producto.getStockActual() != null
                        && producto.getStockActual().stripTrailingZeros().scale() > 0) {
                    throw new IllegalArgumentException(
                            "No se puede cambiar '" + producto.getNombre()
                                    + "' a UNIDAD mientras tenga stock fraccionario (" + producto.getStockActual() + ")"
                    );
                }
                producto.setSku(v.sku());
                producto.setNombre(v.nombre());
                producto.setCategoria(v.categoria());
                producto.setRubro(v.rubro());
                producto.setPlu(v.plu());
                producto.setUnidadMedida(v.unidadMedida());
                producto.setControlaStock(v.controlaStock());
                producto.setStockMinimo(v.stockMinimo());
                producto.setActivo(v.activo());
                // Actualiza precios antes del ajuste de stock para valorizar con el costo nuevo
                producto.cambiarPrecios(v.precioCompra(), v.precioVenta(), usuario)
                        .ifPresent(historialPrecioRepository::save);
            }

            if (v.codigoBarras() != null && !productoCodigoRepository.existsByCodigo(v.codigoBarras())) {
                productoCodigoRepository.save(ProductoCodigo.builder()
                        .producto(producto)
                        .codigo(v.codigoBarras())
                        .unidadesPorBulto(1)
                        .build());
            }

            if (v.nuevoStock() != null && producto.isControlaStock()) {
                BigDecimal delta = v.nuevoStock().subtract(producto.getStockActual());
                ajustadorStockMasivo.registrarAjustePorDelta(producto.getId(), delta, MOTIVO_AJUSTE, usuario);
            }
        }

        return new ImportacionExcelResponse(true, false, aCrear, aActualizar, cambiosPrecio, ajustesStock, List.of());
    }

    private void validarFila(
            FilaLeida f,
            Map<Long, Producto> existentes,
            Map<String, Categoria> categorias,
            Map<String, Rubro> rubros,
            Set<Long> idsVistos,
            Set<String> skusVistos,
            Set<Integer> plusVistos,
            Set<String> codigosVistos,
            List<ErrorFilaExcel> errores,
            List<FilaValidada> validadas
    ) {
        int inicioErrores = errores.size();
        Producto existente = null;

        if (f.id() != null) {
            if (!idsVistos.add(f.id())) {
                errores.add(new ErrorFilaExcel(f.numFila(), "id", "ID repetido dentro del archivo: " + f.id()));
            }
            existente = existentes.get(f.id());
            if (existente == null) {
                errores.add(new ErrorFilaExcel(f.numFila(), "id", "Producto no encontrado con id: " + f.id()));
            }
        }

        if (f.nombre() == null) {
            errores.add(new ErrorFilaExcel(f.numFila(), "nombre", "El nombre es obligatorio"));
        }

        Categoria cat = (f.categoria() != null) ? categorias.get(f.categoria().toLowerCase(Locale.ROOT)) : null;
        if (cat == null) {
            errores.add(new ErrorFilaExcel(f.numFila(), "categoria", "Categoría inexistente o inactiva: " + f.categoria()));
        }

        Rubro rub = (f.rubro() != null) ? rubros.get(f.rubro().toLowerCase(Locale.ROOT)) : null;
        if (rub == null) {
            errores.add(new ErrorFilaExcel(f.numFila(), "rubro", "Rubro inexistente o inactivo: " + f.rubro()));
        }

        UnidadMedida unidad = null;
        if (f.unidadMedida() == null) {
            errores.add(new ErrorFilaExcel(f.numFila(), "unidad_medida", "La unidad de medida es obligatoria"));
        } else {
            try {
                unidad = UnidadMedida.valueOf(f.unidadMedida().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                errores.add(new ErrorFilaExcel(f.numFila(), "unidad_medida", "Unidad inválida: " + f.unidadMedida()));
            }
        }

        if (f.sku() != null) {
            if (f.sku().length() > 100) {
                errores.add(new ErrorFilaExcel(f.numFila(), "sku", "El SKU supera 100 caracteres"));
            } else if (!skusVistos.add(f.sku().toLowerCase(Locale.ROOT))) {
                errores.add(new ErrorFilaExcel(f.numFila(), "sku", "SKU duplicado dentro del archivo: " + f.sku()));
            } else {
                boolean dupBd = (f.id() == null)
                        ? productoRepository.existsBySkuIgnoreCase(f.sku())
                        : productoRepository.existsBySkuIgnoreCaseAndIdNot(f.sku(), f.id());
                if (dupBd) {
                    errores.add(new ErrorFilaExcel(f.numFila(), "sku", "SKU ya pertenece a otro producto: " + f.sku()));
                }
            }
        }

        if (f.plu() != null) {
            if (f.plu() <= 0) {
                errores.add(new ErrorFilaExcel(f.numFila(), "plu", "El PLU debe ser mayor a cero"));
            } else if (!plusVistos.add(f.plu())) {
                errores.add(new ErrorFilaExcel(f.numFila(), "plu", "PLU duplicado dentro del archivo: " + f.plu()));
            } else {
                boolean dupBd = (f.id() == null)
                        ? productoRepository.existsByPlu(f.plu())
                        : productoRepository.existsByPluAndIdNot(f.plu(), f.id());
                if (dupBd) {
                    errores.add(new ErrorFilaExcel(f.numFila(), "plu", "PLU ya pertenece a otro producto: " + f.plu()));
                }
            }
        }

        if (f.precioCompra() == null || f.precioCompra().compareTo(BigDecimal.ZERO) < 0) {
            errores.add(new ErrorFilaExcel(f.numFila(), "precio_compra", "Debe ser un número >= 0"));
        }
        if (f.precioVenta() == null || f.precioVenta().compareTo(BigDecimal.ZERO) < 0) {
            errores.add(new ErrorFilaExcel(f.numFila(), "precio_venta", "Debe ser un número >= 0"));
        }
        BigDecimal stockMin = (f.stockMinimo() != null) ? f.stockMinimo() : BigDecimal.ZERO;
        if (stockMin.compareTo(BigDecimal.ZERO) < 0) {
            errores.add(new ErrorFilaExcel(f.numFila(), "stock_minimo", "No puede ser negativo"));
        }

        if (f.nuevoStock() != null) {
            if (f.nuevoStock().compareTo(BigDecimal.ZERO) < 0) {
                errores.add(new ErrorFilaExcel(f.numFila(), "nuevo_stock", "No puede ser negativo"));
            } else if (unidad != null && f.nuevoStock().compareTo(BigDecimal.ZERO) > 0) {
                try {
                    unidad.validarCantidad(f.nuevoStock());
                } catch (IllegalArgumentException ex) {
                    errores.add(new ErrorFilaExcel(f.numFila(), "nuevo_stock", ex.getMessage()));
                }
            }
        }

        if (f.codigoBarras() != null) {
            if (f.codigoBarras().length() > 50) {
                errores.add(new ErrorFilaExcel(f.numFila(), "codigo_barras", "Supera 50 caracteres"));
            } else if (!codigosVistos.add(f.codigoBarras())) {
                errores.add(new ErrorFilaExcel(f.numFila(), "codigo_barras", "Código repetido en el archivo: " + f.codigoBarras()));
            } else {
                productoCodigoRepository.findByCodigo(f.codigoBarras()).ifPresent(pc -> {
                    if (f.id() == null || !pc.getProducto().getId().equals(f.id())) {
                        errores.add(new ErrorFilaExcel(f.numFila(), "codigo_barras", "Código ya pertenece a otro producto"));
                    }
                });
            }
        }

        if (errores.size() == inicioErrores) {
            validadas.add(new FilaValidada(
                    existente, f.sku(), f.nombre(), cat, rub, f.plu(), unidad,
                    f.precioCompra().setScale(2, RoundingMode.HALF_UP),
                    f.precioVenta().setScale(2, RoundingMode.HALF_UP),
                    f.controlaStock(),
                    stockMin.setScale(3, RoundingMode.HALF_UP),
                    f.activo(),
                    f.nuevoStock() != null ? f.nuevoStock().setScale(3, RoundingMode.HALF_UP) : null,
                    f.codigoBarras()
            ));
        }
    }

    private List<FilaLeida> leerArchivo(MultipartFile archivo) {
        try (Workbook wb = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet hoja = wb.getSheet(HOJA_PRODUCTOS);
            if (hoja == null) {
                hoja = wb.getSheetAt(0);
            }
            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            List<FilaLeida> resultado = new ArrayList<>();

            for (int i = 1; i <= hoja.getLastRowNum(); i++) {
                Row row = hoja.getRow(i);
                if (esFilaVacia(row, formatter)) {
                    continue;
                }
                int numFila = i + 1;
                resultado.add(new FilaLeida(
                        numFila,
                        leerLong(row.getCell(0), formatter, numFila, "id"),
                        leerTexto(row.getCell(1), formatter),
                        leerTexto(row.getCell(2), formatter),
                        leerTexto(row.getCell(3), formatter),
                        leerTexto(row.getCell(4), formatter),
                        leerInteger(row.getCell(5), formatter, numFila, "plu"),
                        leerTexto(row.getCell(6), formatter),
                        leerDecimal(row.getCell(7), formatter, numFila, "precio_compra"),
                        leerDecimal(row.getCell(8), formatter, numFila, "precio_venta"),
                        leerBooleano(row.getCell(9), formatter, true),
                        leerDecimal(row.getCell(10), formatter, numFila, "stock_minimo"),
                        leerBooleano(row.getCell(11), formatter, true),
                        leerDecimal(row.getCell(13), formatter, numFila, "nuevo_stock"),
                        leerTexto(row.getCell(14), formatter)
                ));
            }
            if (resultado.isEmpty()) {
                throw new IllegalArgumentException("El archivo Excel no contiene filas de productos");
            }
            return resultado;
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo leer el archivo Excel (.xlsx inválido o corrupto)");
        }
    }

    private Optional<String> obtenerPrimerCodigoUnitario(Long productoId) {
        return productoCodigoRepository.findByProductoIdOrderByUnidadesPorBultoAsc(productoId).stream()
                .filter(pc -> pc.getUnidadesPorBulto() == 1)
                .map(ProductoCodigo::getCodigo)
                .findFirst();
    }

    private void cargarHojaCatalogos(Sheet catalogos, List<Categoria> categorias, List<Rubro> rubros) {
        int max = Math.max(Math.max(categorias.size(), rubros.size()), UnidadMedida.values().length);
        for (int i = 0; i < max; i++) {
            Row r = catalogos.createRow(i);
            if (i < categorias.size()) r.createCell(0).setCellValue(categorias.get(i).getNombre());
            if (i < rubros.size()) r.createCell(1).setCellValue(rubros.get(i).getNombre());
            if (i < UnidadMedida.values().length) r.createCell(2).setCellValue(UnidadMedida.values()[i].name());
        }
    }

    private void agregarDesplegables(Sheet hoja, int cantCat, int cantRub, int maxFila) {
        DataValidationHelper helper = hoja.getDataValidationHelper();
        if (cantCat > 0) {
            hoja.addValidationData(helper.createValidation(
                    helper.createFormulaListConstraint(HOJA_CATALOGOS + "!$A$1:$A$" + cantCat),
                    new CellRangeAddressList(1, maxFila, 3, 3)
            ));
        }
        if (cantRub > 0) {
            hoja.addValidationData(helper.createValidation(
                    helper.createFormulaListConstraint(HOJA_CATALOGOS + "!$B$1:$B$" + cantRub),
                    new CellRangeAddressList(1, maxFila, 4, 4)
            ));
        }
        hoja.addValidationData(helper.createValidation(
                helper.createFormulaListConstraint(HOJA_CATALOGOS + "!$C$1:$C$" + UnidadMedida.values().length),
                new CellRangeAddressList(1, maxFila, 6, 6)
        ));
    }

    private CellStyle crearEstiloHeader(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        Font font = wb.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle crearEstiloSoloLectura(Workbook wb) {
        CellStyle style = wb.createCellStyle();
        style.setFillForegroundColor(IndexedColors.LEMON_CHIFFON.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private boolean esFilaVacia(Row row, DataFormatter formatter) {
        if (row == null) return true;
        for (int c = 0; c < ENCABEZADOS.length; c++) {
            if (leerTexto(row.getCell(c), formatter) != null) return false;
        }
        return true;
    }

    private String leerTexto(Cell cell, DataFormatter formatter) {
        if (cell == null) return null;
        String val = formatter.formatCellValue(cell).trim();
        return val.isEmpty() ? null : val;
    }

    private String neutralizarFormula(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        char first = value.charAt(0);
        if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
            return "'" + value;
        }
        return value;
    }

    private String normalizarNumeroExcel(String raw) {
        String s = raw.trim().replace(" ", "");
        int lastComma = s.lastIndexOf(',');
        int lastDot = s.lastIndexOf('.');
        if (lastComma >= 0 && lastDot >= 0) {
            // El último separador presente actúa como decimal; el otro como miles
            if (lastComma > lastDot) {
                return s.replace(".", "").replace(",", ".");
            }
            return s.replace(",", "");
        }
        return s.replace(",", ".");
    }

    private Long leerLong(Cell cell, DataFormatter formatter, int fila, String col) {
        String txt = leerTexto(cell, formatter);
        if (txt == null) return null;
        try {
            return new BigDecimal(normalizarNumeroExcel(txt)).longValueExact();
        } catch (Exception e) {
            throw new IllegalArgumentException("Fila " + fila + " (" + col + "): valor numérico inválido '" + txt + "'");
        }
    }

    private Integer leerInteger(Cell cell, DataFormatter formatter, int fila, String col) {
        String txt = leerTexto(cell, formatter);
        if (txt == null) return null;
        try {
            return new BigDecimal(normalizarNumeroExcel(txt)).intValueExact();
        } catch (Exception e) {
            throw new IllegalArgumentException("Fila " + fila + " (" + col + "): entero inválido '" + txt + "'");
        }
    }

    private BigDecimal leerDecimal(Cell cell, DataFormatter formatter, int fila, String col) {
        if (cell == null) return null;
        if (cell.getCellType() == CellType.NUMERIC) {
            return BigDecimal.valueOf(cell.getNumericCellValue());
        }
        String txt = leerTexto(cell, formatter);
        if (txt == null) return null;
        try {
            return new BigDecimal(normalizarNumeroExcel(txt));
        } catch (Exception e) {
            throw new IllegalArgumentException("Fila " + fila + " (" + col + "): decimal inválido '" + txt + "'");
        }
    }

    private boolean leerBooleano(Cell cell, DataFormatter formatter, boolean porDefecto) {
        String txt = leerTexto(cell, formatter);
        if (txt == null) return porDefecto;
        return switch (txt.toUpperCase(Locale.ROOT)) {
            case "SI", "SÍ", "TRUE", "1" -> true;
            case "NO", "FALSE", "0" -> false;
            default -> throw new IllegalArgumentException("Valor booleano inválido (use SI/NO): " + txt);
        };
    }

    private record FilaLeida(
            int numFila, Long id, String sku, String nombre, String categoria, String rubro,
            Integer plu, String unidadMedida, BigDecimal precioCompra, BigDecimal precioVenta,
            boolean controlaStock, BigDecimal stockMinimo, boolean activo,
            BigDecimal nuevoStock, String codigoBarras
    ) {}

    private record FilaValidada(
            Producto existente, String sku, String nombre, Categoria categoria, Rubro rubro,
            Integer plu, UnidadMedida unidadMedida, BigDecimal precioCompra, BigDecimal precioVenta,
            boolean controlaStock, BigDecimal stockMinimo, boolean activo,
            BigDecimal nuevoStock, String codigoBarras
    ) {}
}