package com.doulos.agora_pos.clientes.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.SesionCajaService;
import com.doulos.agora_pos.clientes.dto.cobro.CobroClienteResponse;
import com.doulos.agora_pos.clientes.dto.cobro.RegistrarCobroClienteRequest;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.entity.CobroCliente;
import com.doulos.agora_pos.clientes.repository.CobroClienteRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.service.AsientoContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CobroClienteService {

    private final CobroClienteRepository cobroClienteRepository;
    private final ClienteService clienteService;
    private final CuentaFondoService cuentaFondoService;
    private final CajaService cajaService;
    private final SesionCajaService sesionCajaService;
    private final AsientoContableService asientoContableService;

    @Transactional(readOnly = true)
    public List<CobroClienteResponse> listarPorCliente(Long clienteId) {
        clienteService.obtener(clienteId);
        return cobroClienteRepository.findByClienteIdOrderByFechaDesc(clienteId).stream()
                .map(CobroClienteResponse::fromEntity)
                .toList();
    }

    @Transactional
    public CobroClienteResponse registrarCobro(RegistrarCobroClienteRequest dto, Usuario usuario) {
        // RN-SEG-07: serializa reintentos concurrentes y devuelve el cobro existente
        cobroClienteRepository.adquirirLockIdempotencia("cobro-cliente:" + dto.idempotencyKey());
        Optional<CobroCliente> existente = cobroClienteRepository.findByIdempotencyKey(dto.idempotencyKey());
        if (existente.isPresent()) {
            return CobroClienteResponse.fromEntity(existente.get());
        }

        // Orden global anti-deadlock: SesionCaja (FOR SHARE) -> CuentaFondo -> Cliente
        SesionCaja sesionCaja = resolverSesionSiEsCaja(dto.cuentaFondoId(), dto.formaPago());
        CuentaFondo fondo = cuentaFondoService.obtenerYBloquearActivo(dto.cuentaFondoId());
        validarCompatibilidadFormaPagoYFondo(dto.formaPago(), fondo);
        Cliente cliente = clienteService.obtenerYBloquear(dto.clienteId());
        cliente.validarActivo();

        CobroCliente cobro = CobroCliente.crear(
                dto.idempotencyKey(), cliente, fondo, dto.formaPago(),
                usuario, sesionCaja, dto.monto(), dto.comprobantePago(), dto.observacion()
        );

        cuentaFondoService.acreditar(fondo, cobro.getMonto());
        cliente.acreditarSaldo(cobro.getMonto());

        cobro = cobroClienteRepository.save(cobro);
        asientoContableService.registrarDesdeOrigen(cobro, usuario);

        return CobroClienteResponse.fromEntity(cobro);
    }

    private SesionCaja resolverSesionSiEsCaja(Long cuentaFondoId, FormaPago formaPago) {
        return cajaService.buscarPorCuentaFondoId(cuentaFondoId)
                .map(caja -> {
                    if (formaPago != FormaPago.EFECTIVO) {
                        throw BusinessException.unprocessable("Un cobro dirigido a una caja física debe ser en EFECTIVO");
                    }
                    return sesionCajaService.exigirSesionAbiertaPorCaja(caja);
                })
                .orElse(null);
    }

    private void validarCompatibilidadFormaPagoYFondo(FormaPago formaPago, CuentaFondo fondo) {
        if (formaPago == FormaPago.EFECTIVO && fondo.getTipo() != TipoCuentaFondo.EFECTIVO) {
            throw BusinessException.unprocessable(
                    "Un cobro en EFECTIVO debe acreditarse en una cuenta de fondo de tipo EFECTIVO"
            );
        }
        if (formaPago != FormaPago.EFECTIVO && fondo.getTipo() == TipoCuentaFondo.EFECTIVO) {
            throw BusinessException.unprocessable(
                    "Un cobro con " + formaPago + " debe acreditarse en un banco o billetera virtual"
            );
        }
    }
}