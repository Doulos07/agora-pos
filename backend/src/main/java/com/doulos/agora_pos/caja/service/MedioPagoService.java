package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.auditoria.entity.enums.AccionAuditoria;
import com.doulos.agora_pos.auditoria.entity.enums.EntidadAuditada;
import com.doulos.agora_pos.auditoria.service.AuditoriaService;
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
import java.util.Map;

@Service
@RequiredArgsConstructor
public class MedioPagoService {

    private final MedioPagoRepository medioPagoRepository;
    private final CuentaFondoService cuentaFondoService;
    private final CajaService cajaService;
    private final AuditoriaService auditoriaService;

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
        medioPago = medioPagoRepository.save(medioPago);

        auditoriaService.registrar(
                EntidadAuditada.MEDIO_PAGO,
                medioPago.getId(),
                AccionAuditoria.CREAR,
                null,
                snapshot(medioPago)
        );

        return MedioPagoResponse.fromEntity(medioPago);
    }

    @Transactional
    public MedioPagoResponse editar(Long id, ActualizarMedioPagoRequest dto) {
        MedioPago medioPago = obtenerPorId(id);
        if (medioPagoRepository.existsByNombreIgnoreCaseAndIdNot(dto.nombre().trim(), id)) {
            throw BusinessException.conflict("Ya existe otro medio de pago con ese nombre");
        }
        Map<String, Object> datosViejos = snapshot(medioPago);
        medioPago.actualizarDatos(dto.nombre(), dto.recargoPorcentaje(), dto.descuentoPorcentaje());

        auditoriaService.registrar(
                EntidadAuditada.MEDIO_PAGO,
                medioPago.getId(),
                AccionAuditoria.ACTUALIZAR,
                datosViejos,
                snapshot(medioPago)
        );

        return MedioPagoResponse.fromEntity(medioPago);
    }

    @Transactional
    public void activar(Long id) {
        MedioPago medioPago = obtenerPorId(id);
        if (medioPago.isActivo()) {
            return;
        }

        Map<String, Object> antes = snapshot(medioPago);
        medioPago.activar();

        auditoriaService.registrar(
                EntidadAuditada.MEDIO_PAGO,
                medioPago.getId(),
                AccionAuditoria.ACTIVAR,
                antes,
                snapshot(medioPago)
        );
    }

    @Transactional
    public void desactivar(Long id) {
        MedioPago medioPago = obtenerPorId(id);
        if (!medioPago.isActivo()) {
            return;
        }

        Map<String, Object> antes = snapshot(medioPago);
        medioPago.desactivar();

        auditoriaService.registrar(
                EntidadAuditada.MEDIO_PAGO,
                medioPago.getId(),
                AccionAuditoria.DESACTIVAR,
                antes,
                snapshot(medioPago)
        );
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

    private Map<String, Object> snapshot(MedioPago mp) {
        return AuditoriaService.snapshot(
                "nombre", mp.getNombre(),
                "cuentaFondoId", mp.getCuentaFondo() != null ? mp.getCuentaFondo().getId() : null,
                "esCuentaCorriente", mp.isEsCuentaCorriente(),
                "usaFondoCaja", mp.isUsaFondoCaja(),
                "recargoPorcentaje", mp.getRecargoPorcentaje(),
                "descuentoPorcentaje", mp.getDescuentoPorcentaje(),
                "activo", mp.isActivo()
        );
    }
}