package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.caja.dto.caja.CajaDetailResponse;
import com.doulos.agora_pos.caja.dto.caja.CajaListResponse;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.enums.EstadoCaja;
import com.doulos.agora_pos.caja.repository.CajaRepository;
import com.doulos.agora_pos.caja.repository.SesionCajaRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CajaService {

    private final CajaRepository cajaRepository;
    private final CuentaFondoService cuentaFondoService;
    private final SesionCajaRepository sesionCajaRepository;

    @Transactional(readOnly = true)
    public List<CajaListResponse> listarCajas() {
        return listarCajas(true);
    }

    @Transactional(readOnly = true)
    public List<CajaListResponse> listarCajas(boolean puedeVerSaldoAbierta) {
        return cajaRepository.findAll().stream()
                .map(caja -> {
                    CajaListResponse res = CajaListResponse.fromEntity(caja);
                    if (!puedeVerSaldoAbierta && sesionCajaRepository.existsByCajaIdAndEstado(caja.getId(), EstadoCaja.ABIERTA)) {
                        return res.sinSaldo();
                    }
                    return res;
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public CajaDetailResponse buscarCaja(Long id) {
        return buscarCaja(id, true);
    }

    @Transactional(readOnly = true)
    public CajaDetailResponse buscarCaja(Long id, boolean puedeVerSaldoAbierta) {
        Caja caja = obtenerPorId(id);
        CajaDetailResponse res = CajaDetailResponse.fromEntity(caja);
        if (!puedeVerSaldoAbierta && sesionCajaRepository.existsByCajaIdAndEstado(id, EstadoCaja.ABIERTA)) {
            return res.sinSaldo();
        }
        return res;
    }

    @Transactional
    public CajaDetailResponse crearCaja(CrearCajaRequest dto) {
        String nombre = dto.nombre().trim();
        validarUnicidad(nombre, dto.cuentaFondoId(), null);

        CuentaFondo cuentaFondo = cuentaFondoService.obtenerFondoEfectivoActivo(dto.cuentaFondoId());
        Caja guardada = cajaRepository.save(dto.toEntity(cuentaFondo));

        return CajaDetailResponse.fromEntity(guardada);
    }

    @Transactional
    public CajaDetailResponse editarCaja(Long id, CrearCajaRequest dto) {
        Caja caja = obtenerPorId(id);
        String nombre = dto.nombre().trim();
        validarUnicidad(nombre, dto.cuentaFondoId(), id);

        // Bloquea cambio de fondo si la caja ya tuvo sesiones registradas
        if (dto.cuentaFondoId() != null && !dto.cuentaFondoId().equals(caja.getCuentaFondo().getId())) {
            if (sesionCajaRepository.existsByCajaId(id)) {
                throw new IllegalStateException("No se puede cambiar la cuenta de fondo de una caja que ya tuvo sesiones");
            }
            CuentaFondo cuentaFondo = cuentaFondoService.obtenerFondoEfectivoActivo(dto.cuentaFondoId());
            caja.setCuentaFondo(cuentaFondo);
        }

        caja.setNombre(nombre);
        caja.setUbicacion(normalizarOpcional(dto.ubicacion()));

        return CajaDetailResponse.fromEntity(cajaRepository.saveAndFlush(caja));
    }

    @Transactional
    public void desactivarCaja(Long id) {
        Caja caja = obtenerPorId(id);

        if (sesionCajaRepository.existsByCajaIdAndEstado(id, EstadoCaja.ABIERTA)) {
            throw new IllegalStateException("No se puede desactivar una caja con una sesión abierta");
        }

        caja.desactivar();
    }

    @Transactional
    public void activarCaja(Long id) {
        obtenerPorId(id).activar();
    }

    @Transactional(readOnly = true)
    public Caja obtenerCajaActiva(Long id) {
        Caja caja = obtenerPorId(id);
        caja.validarOperable();
        return caja;
    }

    // Bloquea el fondo antes de inicializar su proxy para leer saldoActual fresco en apertura
    @Transactional(propagation = Propagation.MANDATORY)
    public Caja obtenerCajaParaApertura(Long id) {
        Caja caja = obtenerPorId(id);
        cuentaFondoService.obtenerYBloquearActivo(caja.getCuentaFondo().getId());
        caja.validarOperable();
        return caja;
    }

    @Transactional(readOnly = true)
    public Optional<Caja> buscarPorCuentaFondoId(Long cuentaFondoId) {
        return cajaRepository.findByCuentaFondoId(cuentaFondoId);
    }

    private Caja obtenerPorId(Long id) {
        return cajaRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Caja no encontrada con id: " + id));
    }

    private void validarUnicidad(String nombre, Long cuentaFondoId, Long idExcluir) {
        boolean nombreDuplicado = (idExcluir == null)
                ? cajaRepository.existsByNombreIgnoreCase(nombre)
                : cajaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, idExcluir);

        if (nombreDuplicado) {
            throw new IllegalStateException("Ya existe una caja con ese nombre");
        }

        if (cuentaFondoId != null) {
            boolean fondoAsignado = (idExcluir == null)
                    ? cajaRepository.existsByCuentaFondoId(cuentaFondoId)
                    : cajaRepository.existsByCuentaFondoIdAndIdNot(cuentaFondoId, idExcluir);

            if (fondoAsignado) {
                throw new IllegalStateException("La cuenta de fondo ya está asignada a otra caja");
            }
        }
    }

    private String normalizarOpcional(String valor) {
        return (valor == null || valor.isBlank()) ? null : valor.trim();
    }
}