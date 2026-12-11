package com.doulos.agora_pos.caja.service;

import com.doulos.agora_pos.caja.dto.caja.CajaDetailResponse;
import com.doulos.agora_pos.caja.dto.caja.CajaListResponse;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.repository.CajaRepository;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CajaService {

    private final CajaRepository cajaRepository;
    private final CuentaFondoService cuentaFondoService;

    @Transactional(readOnly = true)
    public List<CajaListResponse> listarCajas () {
        List<Caja> cajas = cajaRepository.findAll();
        return cajas.stream().map(CajaListResponse::from).toList();
    }

    @Transactional
    public CajaDetailResponse crearCaja(CrearCajaRequest dto) {
        String nombreNormalizado = dto.nombre().trim();

        if (cajaRepository.existsByNombreIgnoreCase(nombreNormalizado)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una caja con ese nombre");
        }

        if (cajaRepository.existsByCuentaFondoId(dto.cuentaFondoId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La cuenta de fondo ya está asignada a otra caja");
        }

        CuentaFondo cuentaFondo = cuentaFondoService.obtenerFondoEfectivoActivo(dto.cuentaFondoId());

        Caja caja = dto.toEntity(cuentaFondo);
        Caja guardada = cajaRepository.save(caja);

        return CajaDetailResponse.from(guardada);
    }
}
