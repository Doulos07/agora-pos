package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.catalogo.dto.producto.*;
import com.doulos.agora_pos.catalogo.entity.*;
import com.doulos.agora_pos.catalogo.repository.HistorialPrecioRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoCodigoRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final ProductoCodigoRepository productoCodigoRepository;
    private final HistorialPrecioRepository historialPrecioRepository;
    private final CategoriaService categoriaService;
    private final RubroService rubroService;

    @Transactional(readOnly = true)
    public List<ProductoResponse> buscar(String texto, Long categoriaId, Long rubroId, boolean soloActivos) {
        String filtro = (texto != null && !texto.isBlank()) ? texto.trim() : null;
        return productoRepository.buscar(filtro, categoriaId, rubroId, soloActivos).stream()
                .map(ProductoResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerDetalle(Long id) {
        Producto producto = productoRepository.findWithRefsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
        return ProductoResponse.fromEntity(producto);
    }

    @Transactional(readOnly = true)
    public ProductoResponse buscarPorPlu(Integer plu) {
        Producto producto = productoRepository.findByPluAndActivoTrue(plu)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un producto activo con PLU: " + plu));
        return ProductoResponse.fromEntity(producto);
    }

    @Transactional(readOnly = true)
    public ProductoCodigoResponse buscarPorCodigo(String codigo) {
        ProductoCodigo pc = productoCodigoRepository.findByCodigo(codigo.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Código de barras no encontrado: " + codigo));
        if (!pc.getProducto().isActivo()) {
            throw BusinessException.unprocessable("El producto asociado al código está inactivo");
        }
        return ProductoCodigoResponse.fromEntity(pc);
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listarReposicion() {
        return productoRepository.findParaReposicion().stream()
                .map(ProductoResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ProductoResponse crear(CrearProductoRequest dto) {
        String sku = normalizarOpcional(dto.sku());
        validarUnicidad(sku, dto.plu(), null);

        Categoria categoria = categoriaService.obtenerActiva(dto.categoriaId());
        Rubro rubro = rubroService.obtenerActivo(dto.rubroId());
        BigDecimal stockMinimo = dto.stockMinimo() != null
                ? dto.stockMinimo().setScale(3, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(3, RoundingMode.HALF_UP);

        Producto producto = Producto.builder()
                .sku(sku)
                .nombre(dto.nombre().trim())
                .categoria(categoria)
                .rubro(rubro)
                .plu(dto.plu())
                .unidadMedida(dto.unidadMedida())
                .precioCompra(dto.precioCompra().setScale(2, RoundingMode.HALF_UP))
                .precioVenta(dto.precioVenta().setScale(2, RoundingMode.HALF_UP))
                .controlaStock(dto.controlaStock())
                .stockMinimo(stockMinimo)
                .imagenUrl(normalizarOpcional(dto.imagenUrl()))
                .build();

        return ProductoResponse.fromEntity(productoRepository.save(producto));
    }

    @Transactional
    public ProductoResponse editar(Long id, ActualizarProductoRequest dto) {
        Producto producto = obtenerEntidad(id);
        String sku = normalizarOpcional(dto.sku());
        validarUnicidad(sku, dto.plu(), id);

        producto.setSku(sku);
        producto.setNombre(dto.nombre().trim());
        producto.setCategoria(categoriaService.obtenerActiva(dto.categoriaId()));
        producto.setRubro(rubroService.obtenerActivo(dto.rubroId()));
        producto.setPlu(dto.plu());
        producto.setUnidadMedida(dto.unidadMedida());
        producto.setControlaStock(dto.controlaStock());
        producto.setStockMinimo(dto.stockMinimo().setScale(3, RoundingMode.HALF_UP));
        producto.setImagenUrl(normalizarOpcional(dto.imagenUrl()));

        return ProductoResponse.fromEntity(producto);
    }

    @Transactional
    public ProductoResponse cambiarPrecios(Long id, CambiarPreciosRequest dto, Usuario usuario) {
        Producto producto = obtenerEntidad(id);
        producto.cambiarPrecios(dto.precioCompra(), dto.precioVenta(), usuario)
                .ifPresent(historialPrecioRepository::save);
        return ProductoResponse.fromEntity(producto);
    }

    @Transactional(readOnly = true)
    public List<HistorialPrecioResponse> listarHistorialPrecios(Long productoId) {
        obtenerEntidad(productoId);
        return historialPrecioRepository.findByProductoIdOrderByFechaDesc(productoId).stream()
                .map(HistorialPrecioResponse::fromEntity)
                .toList();
    }

    @Transactional
    public void activar(Long id) {
        obtenerEntidad(id).setActivo(true);
    }

    @Transactional
    public void desactivar(Long id) {
        obtenerEntidad(id).setActivo(false);
    }

    @Transactional(readOnly = true)
    public List<ProductoCodigoResponse> listarCodigos(Long productoId) {
        obtenerEntidad(productoId);
        return productoCodigoRepository.findByProductoIdOrderByUnidadesPorBultoAsc(productoId).stream()
                .map(ProductoCodigoResponse::fromEntity)
                .toList();
    }

    @Transactional
    public ProductoCodigoResponse agregarCodigo(Long productoId, ProductoCodigoRequest dto) {
        Producto producto = obtenerEntidad(productoId);
        String codigo = dto.codigo().trim();
        if (productoCodigoRepository.existsByCodigo(codigo)) {
            throw BusinessException.conflict("El código de barras '" + codigo + "' ya pertenece a otro producto");
        }

        BigDecimal precioEspecial = dto.precioEspecial() != null
                ? dto.precioEspecial().setScale(2, RoundingMode.HALF_UP)
                : null;

        ProductoCodigo nuevo = ProductoCodigo.builder()
                .producto(producto)
                .codigo(codigo)
                .unidadesPorBulto(dto.unidadesPorBulto())
                .precioEspecial(precioEspecial)
                .build();

        return ProductoCodigoResponse.fromEntity(productoCodigoRepository.save(nuevo));
    }

    @Transactional
    public void eliminarCodigo(Long productoId, Long codigoId) {
        ProductoCodigo pc = productoCodigoRepository.findById(codigoId)
                .orElseThrow(() -> new ResourceNotFoundException("Código no encontrado con id: " + codigoId));
        if (!pc.getProducto().getId().equals(productoId)) {
            throw BusinessException.unprocessable("El código no pertenece al producto indicado");
        }
        productoCodigoRepository.delete(pc);
    }

    // Uso interno de stock, ventas y compras (Nivel 2 y 3)

    @Transactional(readOnly = true)
    public Producto obtenerActivo(Long id) {
        Producto producto = obtenerEntidad(id);
        if (!producto.isActivo()) {
            throw BusinessException.unprocessable("El producto '" + producto.getNombre() + "' está inactivo");
        }
        return producto;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Producto obtenerYBloquear(Long id) {
        return productoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
    }

    @Transactional(readOnly = true)
    public ProductoCodigo obtenerCodigoOperable(Long codigoId, Long productoId) {
        ProductoCodigo pc = productoCodigoRepository.findById(codigoId)
                .orElseThrow(() -> new ResourceNotFoundException("Código de producto no encontrado: " + codigoId));
        if (!pc.getProducto().getId().equals(productoId)) {
            throw BusinessException.unprocessable("El código escaneado no corresponde al producto indicado");
        }
        return pc;
    }

    // RN-STK-03: al confirmar compra actualiza precio_compra y registra historial si cambió
    @Transactional(propagation = Propagation.MANDATORY)
    public void actualizarPrecioCompraDesdeCompra(Producto producto, BigDecimal costoUnitario, Usuario usuario) {
        producto.cambiarPrecios(costoUnitario, producto.getPrecioVenta(), usuario)
                .ifPresent(historialPrecioRepository::save);
    }

    private Producto obtenerEntidad(Long id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
    }

    private void validarUnicidad(String sku, Integer plu, Long idExcluir) {
        if (sku != null) {
            boolean skuDuplicado = (idExcluir == null)
                    ? productoRepository.existsBySkuIgnoreCase(sku)
                    : productoRepository.existsBySkuIgnoreCaseAndIdNot(sku, idExcluir);
            if (skuDuplicado) {
                throw BusinessException.conflict("Ya existe un producto con el SKU: " + sku);
            }
        }
        if (plu != null) {
            boolean pluDuplicado = (idExcluir == null)
                    ? productoRepository.existsByPlu(plu)
                    : productoRepository.existsByPluAndIdNot(plu, idExcluir);
            if (pluDuplicado) {
                throw BusinessException.conflict("Ya existe un producto con el PLU: " + plu);
            }
        }
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}