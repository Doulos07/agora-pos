package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.caja.dto.medioPago.ActualizarMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.CrearMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.medioPago.MedioPagoResponse;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.repository.MedioPagoRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MedioPagoService {

    private final MedioPagoRepository medioPagoRepository;
    private final CuentaFondoService cuentaFondoService;
    private final CajaService cajaService;

    @Transactional(readOnly = true)
    public List<MedioPagoResponse> listar(boolean soloActivos) {
        List<MedioPago> lista = soloActivos
                ? medioPagoRepository.findByActivoTrueOrderByNombreAsc()
                : medioPagoRepository.findAllByOrderByNombreAsc();
        return lista.stream().map(MedioPagoResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public MedioPagoResponse buscar(Long id) {
        return MedioPagoResponse.fromEntity(obtenerPorId(id));
    }

    @Transactional
    public MedioPagoResponse crear(CrearMedioPagoRequest dto) {
        if (medioPagoRepository.existsByNombreIgnoreCase(dto.nombre().trim())) {
            throw BusinessException.conflict("Ya existe un medio de pago con ese nombre");
        }
        if (dto.esCuentaCorriente() && dto.usaFondoCaja()) {
            throw BusinessException.unprocessable("Un medio de pago no puede ser cuenta corriente y usar fondo de caja a la vez");
        }

        MedioPago medioPago = construirSegunModalidad(dto);
        return MedioPagoResponse.fromEntity(medioPagoRepository.save(medioPago));
    }

    @Transactional
    public MedioPagoResponse editar(Long id, ActualizarMedioPagoRequest dto) {
        MedioPago medioPago = obtenerPorId(id);
        if (medioPagoRepository.existsByNombreIgnoreCaseAndIdNot(dto.nombre().trim(), id)) {
            throw BusinessException.conflict("Ya existe otro medio de pago con ese nombre");
        }
        medioPago.actualizarDatos(dto.nombre(), dto.recargoPorcentaje(), dto.descuentoPorcentaje());
        return MedioPagoResponse.fromEntity(medioPago);
    }

    @Transactional
    public void activar(Long id) {
        obtenerPorId(id).activar();
    }

    @Transactional
    public void desactivar(Long id) {
        obtenerPorId(id).desactivar();
    }

    // Uso interno de ventas y devoluciones (el fondo se valida al bloquearlo con FOR UPDATE)
    @Transactional(readOnly = true)
    public MedioPago obtenerOperable(Long id) {
        MedioPago medioPago = obtenerPorId(id);
        medioPago.validarActivo();
        return medioPago;
    }



    private MedioPago construirSegunModalidad(CrearMedioPagoRequest dto) {
        if (dto.esCuentaCorriente()) {
            if (dto.cuentaFondoId() != null || dto.formaPago() != null) {
                throw BusinessException.unprocessable("Cuenta corriente no admite cuenta de fondo ni forma de pago");
            }
            return MedioPago.crearCuentaCorriente(dto.nombre(), dto.recargoPorcentaje(), dto.descuentoPorcentaje());
        }

        if (dto.usaFondoCaja()) {
            if (dto.cuentaFondoId() != null) {
                throw BusinessException.unprocessable("Un medio que usa fondo de caja no debe indicar cuentaFondoId");
            }
            if (dto.formaPago() != null && dto.formaPago() != FormaPago.EFECTIVO) {
                throw BusinessException.unprocessable("Un medio que usa fondo de caja debe tener formaPago EFECTIVO");
            }
            return MedioPago.crearEfectivoCaja(dto.nombre(), dto.recargoPorcentaje(), dto.descuentoPorcentaje());
        }

        if (dto.cuentaFondoId() == null || dto.formaPago() == null) {
            throw BusinessException.unprocessable("Los medios de pago directos requieren formaPago y cuentaFondoId");
        }
        // RN-CAJ-02: el efectivo de una caja física debe operarse con usaFondoCaja = true
        if (cajaService.buscarPorCuentaFondoId(dto.cuentaFondoId()).isPresent()) {
            throw BusinessException.unprocessable(
                    "No se puede asignar el fondo de una caja física a un medio de pago directo; use usaFondoCaja = true"
            );
        }
        CuentaFondo fondo = cuentaFondoService.obtenerCuenta(dto.cuentaFondoId());
        return MedioPago.crearFondoDirecto(dto.nombre(), dto.formaPago(), fondo, dto.recargoPorcentaje(), dto.descuentoPorcentaje());
    }

    private MedioPago obtenerPorId(Long id) {
        return medioPagoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medio de pago no encontrado con id: " + id));
    }
}