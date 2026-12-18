package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroResponse;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.repository.RubroRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RubroService {

    private final RubroRepository rubroRepository;

    @Transactional(readOnly = true)
    public List<RubroResponse> listar(boolean soloActivos) {
        List<Rubro> lista = soloActivos
                ? rubroRepository.findByActivoTrueOrderByNombreAsc()
                : rubroRepository.findAllByOrderByNombreAsc();
        return lista.stream().map(RubroResponse::fromEntity).toList();
    }

    @Transactional
    public RubroResponse crear(RubroRequest dto) {
        String nombre = dto.nombre().trim();
        if (rubroRepository.existsByNombreIgnoreCase(nombre)) {
            throw BusinessException.conflict("Ya existe un rubro con ese nombre");
        }
        Rubro guardado = rubroRepository.save(Rubro.builder().nombre(nombre).build());
        return RubroResponse.fromEntity(guardado);
    }

    @Transactional
    public RubroResponse editar(Long id, RubroRequest dto) {
        Rubro rubro = obtenerPorId(id);
        String nombre = dto.nombre().trim();
        if (rubroRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw BusinessException.conflict("Ya existe otro rubro con ese nombre");
        }
        rubro.setNombre(nombre);
        return RubroResponse.fromEntity(rubro);
    }

    @Transactional
    public void activar(Long id) {
        obtenerPorId(id).setActivo(true);
    }

    @Transactional
    public void desactivar(Long id) {
        obtenerPorId(id).setActivo(false);
    }

    @Transactional(readOnly = true)
    public Rubro obtenerActivo(Long id) {
        Rubro rubro = obtenerPorId(id);
        if (!rubro.isActivo()) {
            throw BusinessException.unprocessable("El rubro '" + rubro.getNombre() + "' está inactivo");
        }
        return rubro;
    }

    private Rubro obtenerPorId(Long id) {
        return rubroRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Rubro no encontrado con id: " + id));
    }
}