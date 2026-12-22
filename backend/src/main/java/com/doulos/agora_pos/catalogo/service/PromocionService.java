package com.doulos.agora_pos.catalogo.service;
import com.doulos.agora_pos.catalogo.domain.DescuentoAplicado;
import com.doulos.agora_pos.catalogo.domain.ItemEvaluacionPromocion;
import com.doulos.agora_pos.catalogo.dto.promocion.*;
import com.doulos.agora_pos.catalogo.entity.*;
import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import com.doulos.agora_pos.catalogo.entity.promocion.*;
import com.doulos.agora_pos.catalogo.repository.PromocionRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
@RequiredArgsConstructor
public class PromocionService {

    private final PromocionRepository promocionRepository;
    private final CategoriaService categoriaService;
    private final RubroService rubroService;
    private final ProductoService productoService;
    private final EvaluadorPromociones evaluador = new EvaluadorPromociones();

    @Transactional(readOnly = true)
    public List<PromocionResponse> listar(boolean soloVigentes) {
        List<Promocion> lista = soloVigentes
                ? promocionRepository.findVigentes(OffsetDateTime.now(ZoneOffset.UTC))
                : promocionRepository.findAllByOrderByFechaInicioDesc();
        return lista.stream().map(PromocionResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public PromocionResponse buscar(Long id) {
        Promocion promo = promocionRepository.findWithDetalleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Promoción no encontrada con id: " + id));
        return PromocionResponse.fromEntity(promo);
    }

    @Transactional
    public PromocionResponse crear(CrearPromocionRequest dto) {
        List<PromocionProductoItemRequest> items = dto.productos() != null ? dto.productos() : List.of();
        validarAlcance(dto, items);

        // Válida duplicados y cantidades por unidad antes de insertar la cabecera
        Set<Long> productosVistos = new HashSet<>();
        List<ItemValidado> itemsValidados = new ArrayList<>();
        for (PromocionProductoItemRequest item : items) {
            if (!productosVistos.add(item.productoId())) {
                throw BusinessException.unprocessable("Producto duplicado en la promoción: " + item.productoId());
            }
            Producto producto = productoService.obtenerActivo(item.productoId());
            BigDecimal cantidadReq = item.cantidadRequerida() != null ? item.cantidadRequerida() : BigDecimal.ONE;
            producto.getUnidadMedida().validarCantidad(cantidadReq);
            itemsValidados.add(new ItemValidado(producto, cantidadReq));
        }

        Categoria categoria = dto.categoriaId() != null ? categoriaService.obtenerActiva(dto.categoriaId()) : null;
        Rubro rubro = dto.rubroId() != null ? rubroService.obtenerActivo(dto.rubroId()) : null;

        Promocion promo = instanciarSubclase(dto, categoria, rubro);
        promo = promocionRepository.saveAndFlush(promo);

        for (ItemValidado item : itemsValidados) {
            promo.agregarProducto(item.producto(), item.cantidadReq());
        }

        return PromocionResponse.fromEntity(promocionRepository.save(promo));
    }

    @Transactional
    public void activar(Long id) {
        obtenerPorId(id).activar();
    }

    @Transactional
    public void desactivar(Long id) {
        obtenerPorId(id).desactivar();
    }

    // Uso interno de ventas: evalúa todas las promociones vigentes sobre el carrito
    @Transactional(readOnly = true)
    public Map<Integer, DescuentoAplicado> evaluarCarrito(List<ItemEvaluacionPromocion> items) {
        // Las fechas se almacenan como timestamptz; comparar contra UTC evalúa el instante exacto
        List<Promocion> vigentes = promocionRepository.findVigentes(OffsetDateTime.now(ZoneOffset.UTC));
        return evaluador.evaluar(items, vigentes);
    }

    private Promocion instanciarSubclase(CrearPromocionRequest dto, Categoria categoria, Rubro rubro) {
        return switch (dto.tipo()) {
            case PORCENTAJE -> new PromocionPorcentaje(
                    dto.nombre(), dto.porcentajeDescuento(), categoria, rubro, dto.fechaInicio(), dto.fechaFin()
            );
            case LLEVA_PAGA -> new PromocionLlevaPaga(
                    dto.nombre(), dto.cantidadRequerida(), dto.cantidadPaga(),
                    categoria, rubro, dto.fechaInicio(), dto.fechaFin()
            );
            case PRECIO_CANTIDAD -> new PromocionPrecioCantidad(
                    dto.nombre(), dto.cantidadRequerida(), dto.precioPromocional(),
                    categoria, rubro, dto.fechaInicio(), dto.fechaFin()
            );
            case COMBO -> new PromocionCombo(
                    dto.nombre(), dto.precioPromocional(), dto.fechaInicio(), dto.fechaFin()
            );
        };
    }

    private void validarAlcance(CrearPromocionRequest dto, List<PromocionProductoItemRequest> items) {
        boolean tieneCategoria = dto.categoriaId() != null;
        boolean tieneRubro = dto.rubroId() != null;
        boolean tieneProductos = !items.isEmpty();

        if (dto.tipo() == TipoPromocion.COMBO) {
            // RN-PRO-04 y RN-PRO-05: COMBO exige al menos 2 productos y no admite categoría/rubro
            if (tieneCategoria || tieneRubro) {
                throw BusinessException.unprocessable("Una promoción COMBO no puede asignarse a categoría ni rubro");
            }
            if (items.size() < 2) {
                throw BusinessException.unprocessable("Una promoción COMBO requiere al menos 2 productos");
            }
            return;
        }

        int alcances = (tieneCategoria ? 1 : 0) + (tieneRubro ? 1 : 0) + (tieneProductos ? 1 : 0);
        if (alcances != 1) {
            throw BusinessException.unprocessable(
                    "La promoción debe aplicar exactamente a una categoría, un rubro o una lista de productos"
            );
        }
    }

    private Promocion obtenerPorId(Long id) {
        return promocionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Promoción no encontrada con id: " + id));
    }

    private record ItemValidado(Producto producto, BigDecimal cantidadReq) {}
}