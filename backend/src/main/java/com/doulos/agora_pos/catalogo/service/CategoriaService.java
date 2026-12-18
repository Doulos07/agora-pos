package com.doulos.agora_pos.catalogo.service;

import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaResponse;
import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.repository.CategoriaRepository;
import com.doulos.agora_pos.shared.exception.BusinessException;
import com.doulos.agora_pos.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listar(boolean soloActivas) {
        List<Categoria> lista = soloActivas
                ? categoriaRepository.findByActivoTrueOrderByNombreAsc()
                : categoriaRepository.findAllByOrderByNombreAsc();
        return lista.stream().map(CategoriaResponse::fromEntity).toList();
    }

    @Transactional
    public CategoriaResponse crear(CategoriaRequest dto) {
        String nombre = dto.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw BusinessException.conflict("Ya existe una categoría con ese nombre");
        }
        Categoria guardada = categoriaRepository.save(Categoria.builder().nombre(nombre).build());
        return CategoriaResponse.fromEntity(guardada);
    }

    @Transactional
    public CategoriaResponse editar(Long id, CategoriaRequest dto) {
        Categoria categoria = obtenerPorId(id);
        String nombre = dto.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCaseAndIdNot(nombre, id)) {
            throw BusinessException.conflict("Ya existe otra categoría con ese nombre");
        }
        categoria.setNombre(nombre);
        return CategoriaResponse.fromEntity(categoria);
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
    public Categoria obtenerActiva(Long id) {
        Categoria categoria = obtenerPorId(id);
        if (!categoria.isActivo()) {
            throw BusinessException.unprocessable("La categoría '" + categoria.getNombre() + "' está inactiva");
        }
        return categoria;
    }

    private Categoria obtenerPorId(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada con id: " + id));
    }
}