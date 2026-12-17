package com.doulos.agora_pos.contabilidad.service;

import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.caja.entity.MovimientoFondo;
import com.doulos.agora_pos.caja.entity.SesionCaja;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.AsientoContableDetailResponse;
import com.doulos.agora_pos.contabilidad.dto.asientoContable.CrearAsientoContableRequest;
import com.doulos.agora_pos.contabilidad.dto.lineaAsiento.CrearLineaAsientoRequest;
import com.doulos.agora_pos.contabilidad.entity.*;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.repository.AsientoContableRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AsientoContableService {

    private static final Set<ConceptoContable> CONCEPTOS_SUBMAYOR = EnumSet.of(
            ConceptoContable.MERCADERIAS,
            ConceptoContable.DEUDORES,
            ConceptoContable.PROVEEDORES
    );

    private final CuentaAutomaticaService cuentaAutomaticaService;
    private final CuentaContableService cuentaContableService;
    private final CuentaFondoService cuentaFondoService;

    private final AsientoContableRepository asientoRepository;


    @Transactional
    public AsientoContableDetailResponse crearAsientoManual(CrearAsientoContableRequest dto, Usuario usuario) {
        AsientoContable asiento = construirAsientoBase(dto.descripcion(), usuario);
        Set<Long> cuentasBloqueadas = cuentaAutomaticaService.obtenerIdsCuentasDeSubmayor(CONCEPTOS_SUBMAYOR);

        for (CrearLineaAsientoRequest item : dto.lineas()) {
            CuentaContable cuenta = cuentaContableService.obtenerEntidadActivaEImputable(item.cuentaContableId());

            // Evita desfasar stock o saldos de clientes/proveedores desde un asiento manual
            if (cuentasBloqueadas.contains(cuenta.getId())) {
                throw new IllegalStateException(
                        "La cuenta '" + cuenta.getNombre() + "' pertenece a un sub mayor y no admite asientos manuales"
                );
            }

            BigDecimal debe = normalizarMonto(item.debe());
            BigDecimal haber = normalizarMonto(item.haber());
            validarExclusividadLinea(debe, haber);

            agregarLinea(asiento, cuenta, debe, haber);
            cuentaFondoService.impactarSiEsFondo(cuenta.getId(), debe, haber);
        }

        validarBalance(asiento.getLineas());
        AsientoContable guardado = asientoRepository.save(asiento);

        return AsientoContableDetailResponse.fromEntity(guardado);
    }


    @Transactional
    public AsientoContable registrarAsientoDiferenciaCaja(
            SesionCaja sesion,
            BigDecimal diferencia,
            Usuario usuario
    ) {
        // Positivo = sobrante en caja; negativo = faltante en caja
        CuentaContable cuentaFondo = sesion.getCaja().getCuentaFondo().getCuentaContable();
        CuentaContable cuentaDiferencia = cuentaAutomaticaService.obtenerCuentaAutomaticaActiva(ConceptoContable.DIFERENCIA_CAJA);
        BigDecimal monto = diferencia.abs().setScale(2, RoundingMode.HALF_UP);

        AsientoContable asiento = construirAsientoBase(
                "Diferencia de arqueo - Sesión #" + sesion.getId(),
                usuario
        );
        asiento.setSesionCaja(sesion);

        if (diferencia.compareTo(BigDecimal.ZERO) > 0) {
            // Sobrante: entra activo al fondo contra resultado positivo
            agregarLinea(asiento, cuentaFondo, monto, BigDecimal.ZERO);
            agregarLinea(asiento, cuentaDiferencia, BigDecimal.ZERO, monto);
        } else {
            // Faltante: pérdida por diferencia contra salida del fondo
            agregarLinea(asiento, cuentaDiferencia, monto, BigDecimal.ZERO);
            agregarLinea(asiento, cuentaFondo, BigDecimal.ZERO, monto);
        }

        validarBalance(asiento.getLineas());
        return asientoRepository.save(asiento);
    }

    // Desde MovimientoFondo
    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarAsientoMovimientoFondo(MovimientoFondo movimiento, Usuario usuario) {
        CuentaFondo origen = movimiento.getCuentaFondoOrigen();
        CuentaFondo destino = movimiento.getCuentaFondoDestino();
        CuentaContable contrapartida = movimiento.getCuentaContableContrapartida();

        // Destino al debe, origen al haber y contrapartida en el lado vacío
        CuentaContable cuentaDebe = (destino != null) ? destino.getCuentaContable() : contrapartida;
        CuentaContable cuentaHaber = (origen != null) ? origen.getCuentaContable() : contrapartida;

        if (cuentaDebe == null || cuentaHaber == null) {
            throw new IllegalStateException("El movimiento no tiene definidas ambas cuentas del asiento");
        }

        BigDecimal monto = normalizarMonto(movimiento.getMonto());
        AsientoContable asiento = construirAsientoBase(
                movimiento.getTipo() + ": " + movimiento.getMotivo(),
                usuario
        );

        asiento.setMovimientoFondo(movimiento);

        agregarLinea(asiento, cuentaDebe, monto, BigDecimal.ZERO);
        agregarLinea(asiento, cuentaHaber, BigDecimal.ZERO, monto);

        validarBalance(asiento.getLineas());
        asientoRepository.save(asiento);
    }

    // Helper Private

    private void agregarLinea(AsientoContable asiento, CuentaContable cuenta, BigDecimal debe, BigDecimal haber) {
        LineaAsiento linea = new LineaAsiento();
        linea.setAsientoContable(asiento);
        linea.setCuentaContable(cuenta);
        linea.setDebe(debe);
        linea.setHaber(haber);
        asiento.getLineas().add(linea);
    }


    private AsientoContable construirAsientoBase(String descripcion, Usuario usuario) {
        AsientoContable asiento = new AsientoContable();
        asiento.setDescripcion(descripcion);
        asiento.setUsuario(usuario);
        return asiento;
    }


    private BigDecimal normalizarMonto(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP);
    }


    private void validarExclusividadLinea(BigDecimal debe, BigDecimal haber) {
        boolean soloDebe = debe.compareTo(BigDecimal.ZERO) > 0 && haber.compareTo(BigDecimal.ZERO) == 0;
        boolean soloHaber = haber.compareTo(BigDecimal.ZERO) > 0 && debe.compareTo(BigDecimal.ZERO) == 0;

        if (!soloDebe && !soloHaber) {
            throw new IllegalArgumentException("Cada línea debe tener importe mayor a 0 solo en debe o solo en haber");
        }
    }


    private void validarBalance(List<LineaAsiento> lineas) {
        if (lineas == null || lineas.size() < 2) {
            throw new IllegalArgumentException("El asiento debe tener al menos dos líneas");
        }

        BigDecimal totalDebe = lineas.stream()
                .map(LineaAsiento::getDebe)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalHaber = lineas.stream()
                .map(LineaAsiento::getHaber)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalDebe.compareTo(totalHaber) != 0) {
            throw new IllegalArgumentException(
                    "El asiento está desbalanceado: debe=" + totalDebe + ", haber=" + totalHaber
            );
        }
    }
}