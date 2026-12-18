package com.doulos.agora_pos.compras.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.compras.dto.CompraPagoResponse;
import com.doulos.agora_pos.compras.dto.RegistrarCompraPagoRequest;
import com.doulos.agora_pos.compras.entity.Compra;
import com.doulos.agora_pos.compras.entity.CompraPago;
import com.doulos.agora_pos.compras.repository.CompraPagoRepository;
import com.doulos.agora_pos.compras.repository.CompraRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CompraPagoService {

    private final CompraPagoRepository compraPagoRepository;
    private final CompraRepository compraRepository;
    private final ProveedorService proveedorService;
    private final CuentaFondoService cuentaFondoService;
    private final CajaService cajaService;
    private final SesionCajaService sesionCajaService;
    private final AsientoContableService asientoContableService;

    @Transactional(readOnly = true)
    public List<CompraPagoResponse> listarPorCompra(Long compraId) {
        Compra compra = compraRepository.findById(compraId)
                .orElseThrow(() -> new ResourceNotFoundException("Compra no encontrada con id: " + compraId));
        BigDecimal totalPagado = compraPagoRepository.sumarPagosPorCompra(compraId);
        BigDecimal pendiente = compra.getTotal().subtract(totalPagado).setScale(2, RoundingMode.HALF_UP);

        return compraPagoRepository.findByCompraIdOrderByFechaAsc(compraId).stream()
                .map(p -> CompraPagoResponse.fromEntity(p, pendiente))
                .toList();
    }

    @Transactional
    public CompraPagoResponse registrarPago(Long compraId, RegistrarCompraPagoRequest dto, Usuario usuario) {
        // RN-SEG-07: devuelve el pago existente ante reintentos
        Optional<CompraPago> existente = compraPagoRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            CompraPago pago = existente.get();
            BigDecimal pagado = compraPagoRepository.sumarPagosPorCompra(pago.getCompra().getId());
            BigDecimal pendiente = pago.getCompra().getTotal().subtract(pagado).setScale(2, RoundingMode.HALF_UP);
            return CompraPagoResponse.fromEntity(pago, pendiente);
        }

        Compra compra = compraRepository.findByIdForUpdate(compraId)
                .orElseThrow(() -> new ResourceNotFoundException("Compra no encontrada con id: " + compraId));
        Proveedor proveedor = proveedorService.obtenerYBloquear(compra.getProveedor().getId());
        CuentaFondo fondo = cuentaFondoService.obtenerYBloquearActivo(dto.cuentaFondoId());

        // RN-COM-05 y RN-CAJ-02: si sale de caja física exige EFECTIVO y sesión abierta
        SesionCaja sesionCaja = resolverSesionSiEsCaja(fondo, dto.formaPago());

        BigDecimal monto = dto.monto().setScale(2, RoundingMode.HALF_UP);
        BigDecimal pagadoPrevio = compraPagoRepository.sumarPagosPorCompra(compraId);
        compra.aplicarPago(pagadoPrevio, monto);

        CompraPago pago = CompraPago.crear(
                dto.idempotencyKey(), compra, fondo, dto.formaPago(),
                usuario, sesionCaja, monto, dto.comprobantePago()
        );

        // RN-CAJ-09: valida saldo suficiente en efectivo dentro de CuentaFondo.debitar
        cuentaFondoService.debitar(fondo, pago.getMonto());
        proveedor.descontarDeuda(pago.getMonto());

        pago = compraPagoRepository.save(pago);
        asientoContableService.registrarDesdeOrigen(pago, usuario);

        BigDecimal pendienteFinal = compra.getTotal().subtract(pagadoPrevio.add(monto)).setScale(2, RoundingMode.HALF_UP);
        return CompraPagoResponse.fromEntity(pago, pendienteFinal);
    }

    private SesionCaja resolverSesionSiEsCaja(CuentaFondo fondo, FormaPago formaPago) {
        return cajaService.buscarPorCuentaFondoId(fondo.getId())
                .map(caja -> {
                    if (formaPago != FormaPago.EFECTIVO) {
                        throw BusinessException.unprocessable("Un pago desde una caja física debe ser en EFECTIVO");
                    }
                    return sesionCajaService.exigirSesionAbiertaPorCaja(caja);
                })
                .orElse(null);
    }
}