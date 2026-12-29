package com.doulos.agora_pos.shared.config;

import com.doulos.agora_pos.auth.dto.usuario.CrearUsuarioRequest;
import com.doulos.agora_pos.auth.entity.Rol;
import com.doulos.agora_pos.auth.entity.Usuario;
import com.doulos.agora_pos.auth.repository.RolRepository;
import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.auth.service.UsuarioService;
import com.doulos.agora_pos.caja.dto.caja.CrearCajaRequest;
import com.doulos.agora_pos.caja.dto.medioPago.CrearMedioPagoRequest;
import com.doulos.agora_pos.caja.dto.movimientoFondo.MovimientoFondoRequest;
import com.doulos.agora_pos.caja.entity.Caja;
import com.doulos.agora_pos.caja.entity.MedioPago;
import com.doulos.agora_pos.caja.entity.enums.FormaPago;
import com.doulos.agora_pos.caja.entity.enums.TipoMovimientoFondo;
import com.doulos.agora_pos.caja.repository.CajaRepository;
import com.doulos.agora_pos.caja.repository.MedioPagoRepository;
import com.doulos.agora_pos.caja.repository.MovimientoFondoRepository;
import com.doulos.agora_pos.caja.service.CajaService;
import com.doulos.agora_pos.caja.service.MedioPagoService;
import com.doulos.agora_pos.caja.service.MovimientoFondoService;
import com.doulos.agora_pos.catalogo.dto.categoria.CategoriaRequest;
import com.doulos.agora_pos.catalogo.dto.producto.CrearProductoRequest;
import com.doulos.agora_pos.catalogo.dto.producto.ProductoCodigoRequest;
import com.doulos.agora_pos.catalogo.dto.promocion.CrearPromocionRequest;
import com.doulos.agora_pos.catalogo.dto.promocion.PromocionProductoItemRequest;
import com.doulos.agora_pos.catalogo.dto.rubro.RubroRequest;
import com.doulos.agora_pos.catalogo.entity.Categoria;
import com.doulos.agora_pos.catalogo.entity.Producto;
import com.doulos.agora_pos.catalogo.entity.promocion.Promocion;
import com.doulos.agora_pos.catalogo.entity.Rubro;
import com.doulos.agora_pos.catalogo.entity.enums.TipoPromocion;
import com.doulos.agora_pos.catalogo.entity.enums.UnidadMedida;
import com.doulos.agora_pos.catalogo.repository.CategoriaRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoCodigoRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
import com.doulos.agora_pos.catalogo.repository.PromocionRepository;
import com.doulos.agora_pos.catalogo.repository.RubroRepository;
import com.doulos.agora_pos.catalogo.service.CategoriaService;
import com.doulos.agora_pos.catalogo.service.ProductoService;
import com.doulos.agora_pos.catalogo.service.PromocionService;
import com.doulos.agora_pos.catalogo.service.RubroService;
import com.doulos.agora_pos.clientes.dto.cliente.CrearClienteRequest;
import com.doulos.agora_pos.clientes.entity.Cliente;
import com.doulos.agora_pos.clientes.repository.ClienteRepository;
import com.doulos.agora_pos.clientes.service.ClienteService;
import com.doulos.agora_pos.contabilidad.dto.cuentaContable.CuentaContableRequest;
import com.doulos.agora_pos.contabilidad.dto.cuentaFondo.CrearCuentaFondoRequest;
import com.doulos.agora_pos.contabilidad.entity.CuentaContable;
import com.doulos.agora_pos.contabilidad.entity.CuentaFondo;
import com.doulos.agora_pos.contabilidad.entity.enums.ConceptoContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaContable;
import com.doulos.agora_pos.contabilidad.entity.enums.TipoCuentaFondo;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.contabilidad.service.CuentaAutomaticaService;
import com.doulos.agora_pos.contabilidad.service.CuentaContableService;
import com.doulos.agora_pos.contabilidad.service.CuentaFondoService;
import com.doulos.agora_pos.proveedores.dto.ProveedorRequest;
import com.doulos.agora_pos.proveedores.entity.Proveedor;
import com.doulos.agora_pos.proveedores.repository.ProveedorRepository;
import com.doulos.agora_pos.proveedores.service.ProveedorService;
import com.doulos.agora_pos.stock.dto.RegistrarAjusteStockRequest;
import com.doulos.agora_pos.stock.entity.enums.DireccionMovimientoStock;
import com.doulos.agora_pos.stock.service.MovimientoStockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Inicializador idempotente de datos de demostración para entornos de desarrollo.
 * <p>
 * Se activa únicamente con {@code app.seed-demo.enabled=true} (desactivado en
 * {@code prod} y {@code test}) y utiliza los servicios reales del dominio para
 * respetar todas las reglas de negocio, contabilidad y auditoría.
 * </p>
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class DemoDataSeeder implements ApplicationRunner {

    private static final String ADMIN_EMAIL = "admin@agora.local";

    private final TransactionTemplate transactionTemplate;
    private final UsuarioRepository usuarioRepository;
    private final RolRepository rolRepository;
    private final UsuarioService usuarioService;
    private final CuentaContableRepository cuentaContableRepository;
    private final CuentaContableService cuentaContableService;
    private final CuentaAutomaticaRepository cuentaAutomaticaRepository;
    private final CuentaAutomaticaService cuentaAutomaticaService;
    private final CuentaFondoRepository cuentaFondoRepository;
    private final CuentaFondoService cuentaFondoService;
    private final CajaRepository cajaRepository;
    private final CajaService cajaService;
    private final MedioPagoRepository medioPagoRepository;
    private final MedioPagoService medioPagoService;
    private final MovimientoFondoRepository movimientoFondoRepository;
    private final MovimientoFondoService movimientoFondoService;
    private final CategoriaRepository categoriaRepository;
    private final CategoriaService categoriaService;
    private final RubroRepository rubroRepository;
    private final RubroService rubroService;
    private final ProductoRepository productoRepository;
    private final ProductoCodigoRepository productoCodigoRepository;
    private final ProductoService productoService;
    private final MovimientoStockService movimientoStockService;
    private final PromocionRepository promocionRepository;
    private final PromocionService promocionService;
    private final ClienteRepository clienteRepository;
    private final ClienteService clienteService;
    private final ProveedorRepository proveedorRepository;
    private final ProveedorService proveedorService;

    @Override
    public void run(ApplicationArguments args) {
        transactionTemplate.executeWithoutResult(status -> seed());
    }

    private void seed() {
        Usuario admin = usuarioRepository.findByEmailWithRolesAndPermisos(ADMIN_EMAIL)
                .orElseThrow(() -> new IllegalStateException("No existe el usuario inicial " + ADMIN_EMAIL));

        seedUsuariosDemo();
        Map<String, Long> cuentas = seedPlanDeCuentas();
        seedCuentasAutomaticas(cuentas);
        Map<String, Long> fondos = seedCuentasFondoYCajas(cuentas);
        seedAportesIniciales(fondos, cuentas.get("3.1.01"), admin);
        seedMediosPago(fondos);
        Map<String, Long> categorias = seedCategorias();
        Map<String, Long> rubros = seedRubros();
        Map<String, Long> productos = seedProductosYStock(categorias, rubros, admin);
        seedPromociones(categorias, productos);
        seedClientes();
        seedProveedores();

        log.info("Datos demo verificados/inicializados (supervisor@agora.local / supervisor123, vendedor@agora.local / vendedor123).");
    }

    private void seedUsuariosDemo() {
        Map<String, Long> rolesPorNombre = rolRepository.findAll().stream()
                .collect(Collectors.toMap(Rol::getNombre, Rol::getId));

        crearUsuarioSiFalta("Supervisor Ágora", "supervisor@agora.local", "supervisor123", rolesPorNombre.get("SUPERVISOR"));
        crearUsuarioSiFalta("Vendedor Ágora", "vendedor@agora.local", "vendedor123", rolesPorNombre.get("VENDEDOR"));
    }

    private void crearUsuarioSiFalta(String nombre, String email, String password, Long rolId) {
        if (rolId == null || usuarioRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        usuarioService.crear(new CrearUsuarioRequest(nombre, email, password, Set.of(rolId)));
    }

    private Map<String, Long> seedPlanDeCuentas() {
        Map<String, Long> existentes = cuentaContableRepository.findAll().stream()
                .collect(Collectors.toMap(CuentaContable::getCodigo, CuentaContable::getId, (a, b) -> a, HashMap::new));

        Long activo = ensureCuenta(existentes, null, "1", "Activo", TipoCuentaContable.ACTIVO, false);
        Long activoCorriente = ensureCuenta(existentes, activo, "1.1", "Activo Corriente", TipoCuentaContable.ACTIVO, false);
        ensureCuenta(existentes, activoCorriente, "1.1.01", "Caja Principal", TipoCuentaContable.ACTIVO, true);
        ensureCuenta(existentes, activoCorriente, "1.1.02", "Caja Secundaria", TipoCuentaContable.ACTIVO, true);
        ensureCuenta(existentes, activoCorriente, "1.1.03", "Banco Cuenta Corriente", TipoCuentaContable.ACTIVO, true);
        ensureCuenta(existentes, activoCorriente, "1.1.04", "Billetera Virtual (Mercado Pago)", TipoCuentaContable.ACTIVO, true);
        ensureCuenta(existentes, activoCorriente, "1.1.05", "Deudores por Ventas", TipoCuentaContable.ACTIVO, true);
        ensureCuenta(existentes, activoCorriente, "1.1.06", "Mercaderías", TipoCuentaContable.ACTIVO, true);
        ensureCuenta(existentes, activoCorriente, "1.1.07", "Caja Fuerte", TipoCuentaContable.ACTIVO, true);

        Long pasivo = ensureCuenta(existentes, null, "2", "Pasivo", TipoCuentaContable.PASIVO, false);
        Long pasivoCorriente = ensureCuenta(existentes, pasivo, "2.1", "Pasivo Corriente", TipoCuentaContable.PASIVO, false);
        ensureCuenta(existentes, pasivoCorriente, "2.1.01", "Proveedores", TipoCuentaContable.PASIVO, true);

        Long patrimonio = ensureCuenta(existentes, null, "3", "Patrimonio Neto", TipoCuentaContable.PATRIMONIO_NETO, false);
        ensureCuenta(existentes, patrimonio, "3.1.01", "Capital Social", TipoCuentaContable.PATRIMONIO_NETO, true);

        Long ingresos = ensureCuenta(existentes, null, "4", "Ingresos", TipoCuentaContable.INGRESO, false);
        ensureCuenta(existentes, ingresos, "4.1.01", "Ventas", TipoCuentaContable.INGRESO, true);
        ensureCuenta(existentes, ingresos, "4.1.02", "Recargos Financieros", TipoCuentaContable.INGRESO, true);

        Long egresos = ensureCuenta(existentes, null, "5", "Egresos", TipoCuentaContable.EGRESO, false);
        ensureCuenta(existentes, egresos, "5.1.01", "Costo de Mercaderías Vendidas", TipoCuentaContable.EGRESO, true);
        ensureCuenta(existentes, egresos, "5.1.02", "Ajustes de Stock", TipoCuentaContable.EGRESO, true);
        ensureCuenta(existentes, egresos, "5.1.03", "Diferencias de Caja", TipoCuentaContable.EGRESO, true);
        ensureCuenta(existentes, egresos, "5.1.04", "Descuentos Otorgados", TipoCuentaContable.EGRESO, true);

        return existentes;
    }

    private Long ensureCuenta(
            Map<String, Long> cache, Long padreId, String codigo, String nombre,
            TipoCuentaContable tipo, boolean imputable
    ) {
        Long id = cache.get(codigo);
        if (id != null) {
            return id;
        }
        Long creada = cuentaContableService
                .crearCuentaContable(new CuentaContableRequest(padreId, codigo, nombre, tipo, imputable))
                .id();
        cache.put(codigo, creada);
        return creada;
    }

    private void seedCuentasAutomaticas(Map<String, Long> cuentas) {
        asignarSiFalta(ConceptoContable.VENTAS, cuentas.get("4.1.01"));
        asignarSiFalta(ConceptoContable.MERCADERIAS, cuentas.get("1.1.06"));
        asignarSiFalta(ConceptoContable.DEUDORES, cuentas.get("1.1.05"));
        asignarSiFalta(ConceptoContable.PROVEEDORES, cuentas.get("2.1.01"));
        asignarSiFalta(ConceptoContable.AJUSTES_STOCK, cuentas.get("5.1.02"));
        asignarSiFalta(ConceptoContable.CMV, cuentas.get("5.1.01"));
        asignarSiFalta(ConceptoContable.DIFERENCIA_CAJA, cuentas.get("5.1.03"));
        asignarSiFalta(ConceptoContable.DESCUENTOS_OTORGADOS, cuentas.get("5.1.04"));
        asignarSiFalta(ConceptoContable.RECARGOS_FINANCIEROS, cuentas.get("4.1.02"));
    }

    private void asignarSiFalta(ConceptoContable concepto, Long cuentaId) {
        if (cuentaAutomaticaRepository.findByConcepto(concepto).isEmpty()) {
            cuentaAutomaticaService.asignarCuenta(concepto, cuentaId);
        }
    }

    private Map<String, Long> seedCuentasFondoYCajas(Map<String, Long> cuentas) {
        Map<String, Long> fondos = cuentaFondoRepository.findAll().stream()
                .collect(Collectors.toMap(CuentaFondo::getNombre, CuentaFondo::getId, (a, b) -> a, HashMap::new));

        Long fondoCaja1 = ensureFondo(fondos, "Efectivo Caja 1", cuentas.get("1.1.01"), TipoCuentaFondo.EFECTIVO);
        Long fondoCaja2 = ensureFondo(fondos, "Efectivo Caja 2", cuentas.get("1.1.02"), TipoCuentaFondo.EFECTIVO);
        ensureFondo(fondos, "Caja Fuerte", cuentas.get("1.1.07"), TipoCuentaFondo.EFECTIVO);
        ensureFondo(fondos, "Banco Galicia CC", cuentas.get("1.1.03"), TipoCuentaFondo.BANCO);
        ensureFondo(fondos, "Mercado Pago", cuentas.get("1.1.04"), TipoCuentaFondo.BILLETERA_VIRTUAL);

        Set<String> cajasExistentes = cajaRepository.findAll().stream()
                .map(Caja::getNombre)
                .collect(Collectors.toSet());

        if (!cajasExistentes.contains("Caja 1")) {
            cajaService.crearCaja(new CrearCajaRequest("Caja 1", "Mostrador principal", fondoCaja1));
        }
        if (!cajasExistentes.contains("Caja 2")) {
            cajaService.crearCaja(new CrearCajaRequest("Caja 2", "Mostrador rápido", fondoCaja2));
        }

        return fondos;
    }

    private Long ensureFondo(Map<String, Long> cache, String nombre, Long cuentaContableId, TipoCuentaFondo tipo) {
        Long id = cache.get(nombre);
        if (id != null) {
            return id;
        }
        Long creado = cuentaFondoService.crearCuenta(new CrearCuentaFondoRequest(cuentaContableId, nombre, tipo)).id();
        cache.put(nombre, creado);
        return creado;
    }

    private void seedAportesIniciales(Map<String, Long> fondos, Long cuentaCapitalId, Usuario admin) {
        aportarSiFalta("demo-aporte-caja-fuerte", fondos.get("Caja Fuerte"), cuentaCapitalId, "50000.00", "Aporte inicial caja fuerte (demo)", admin);
        aportarSiFalta("demo-aporte-banco", fondos.get("Banco Galicia CC"), cuentaCapitalId, "250000.00", "Aporte inicial banco (demo)", admin);
        aportarSiFalta("demo-aporte-mp", fondos.get("Mercado Pago"), cuentaCapitalId, "80000.00", "Aporte inicial Mercado Pago (demo)", admin);
    }

    private void aportarSiFalta(String clave, Long fondoDestinoId, Long contrapartidaId, String monto, String motivo, Usuario admin) {
        UUID idempotencyKey = UUID.nameUUIDFromBytes(clave.getBytes(StandardCharsets.UTF_8));
        if (movimientoFondoRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            return;
        }
        movimientoFondoService.registrarMovimiento(new MovimientoFondoRequest(
                idempotencyKey,
                TipoMovimientoFondo.APORTE,
                null,
                fondoDestinoId,
                contrapartidaId,
                new BigDecimal(monto),
                motivo
        ), admin);
    }

    private void seedMediosPago(Map<String, Long> fondos) {
        Set<String> existentes = medioPagoRepository.findAll().stream()
                .map(MedioPago::getNombre)
                .collect(Collectors.toSet());

        crearMedioSiFalta(existentes, new CrearMedioPagoRequest("Efectivo", FormaPago.EFECTIVO, null, false, true, BigDecimal.ZERO, new BigDecimal("5.00")));
        crearMedioSiFalta(existentes, new CrearMedioPagoRequest("Transferencia", FormaPago.TRANSFERENCIA, fondos.get("Banco Galicia CC"), false, false, BigDecimal.ZERO, BigDecimal.ZERO));
        crearMedioSiFalta(existentes, new CrearMedioPagoRequest("Débito", FormaPago.DEBITO, fondos.get("Banco Galicia CC"), false, false, BigDecimal.ZERO, BigDecimal.ZERO));
        crearMedioSiFalta(existentes, new CrearMedioPagoRequest("Crédito 1 pago", FormaPago.CREDITO, fondos.get("Banco Galicia CC"), false, false, new BigDecimal("10.00"), BigDecimal.ZERO));
        crearMedioSiFalta(existentes, new CrearMedioPagoRequest("Mercado Pago QR", FormaPago.QR, fondos.get("Mercado Pago"), false, false, BigDecimal.ZERO, BigDecimal.ZERO));
        crearMedioSiFalta(existentes, new CrearMedioPagoRequest("Cuenta Corriente", null, null, true, false, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    private void crearMedioSiFalta(Set<String> existentes, CrearMedioPagoRequest dto) {
        if (!existentes.contains(dto.nombre())) {
            medioPagoService.crear(dto);
        }
    }

    private Map<String, Long> seedCategorias() {
        Map<String, Long> existentes = categoriaRepository.findAll().stream()
                .collect(Collectors.toMap(Categoria::getNombre, Categoria::getId, (a, b) -> a, HashMap::new));

        for (String nombre : List.of("Bebidas", "Almacén", "Lácteos", "Panadería", "Limpieza", "Golosinas")) {
            if (!existentes.containsKey(nombre)) {
                existentes.put(nombre, categoriaService.crear(new CategoriaRequest(nombre)).id());
            }
        }
        return existentes;
    }

    private Map<String, Long> seedRubros() {
        Map<String, Long> existentes = rubroRepository.findAll().stream()
                .collect(Collectors.toMap(Rubro::getNombre, Rubro::getId, (a, b) -> a, HashMap::new));

        for (String nombre : List.of("Autoservicio", "Carnicería", "Verdulería", "Fiambrería")) {
            if (!existentes.containsKey(nombre)) {
                existentes.put(nombre, rubroService.crear(new RubroRequest(nombre)).id());
            }
        }
        return existentes;
    }

    private Map<String, Long> seedProductosYStock(
            Map<String, Long> categorias, Map<String, Long> rubros, Usuario admin
    ) {
        Map<String, Long> porSku = productoRepository.findAll().stream()
                .filter(p -> p.getSku() != null)
                .collect(Collectors.toMap(Producto::getSku, Producto::getId, (a, b) -> a, HashMap::new));

        Long auto = rubros.get("Autoservicio");
        Long carn = rubros.get("Carnicería");

        Long coca = ensureProducto(porSku, new CrearProductoRequest("BEB-001", "Coca-Cola 2.25L", categorias.get("Bebidas"), auto, null, UnidadMedida.UNIDAD, bd("1800.00"), bd("2800.00"), true, bd("12"), null), bd("48"), admin);
        ensureCodigo(coca, "07790895000997", 1, null);
        ensureCodigo(coca, "17790895000994", 6, bd("15600.00"));

        Long agua = ensureProducto(porSku, new CrearProductoRequest("BEB-002", "Agua Villavicencio 1.5L", categorias.get("Bebidas"), auto, null, UnidadMedida.UNIDAD, bd("700.00"), bd("1200.00"), true, bd("12"), null), bd("36"), admin);
        ensureCodigo(agua, "07790315000125", 1, null);

        Long leche = ensureProducto(porSku, new CrearProductoRequest("LAC-001", "Leche La Serenísima 1L", categorias.get("Lácteos"), auto, null, UnidadMedida.UNIDAD, bd("1100.00"), bd("1650.00"), true, bd("10"), null), bd("24"), admin);
        ensureCodigo(leche, "7790742000101", 1, null);

        // Stock inicial por debajo del mínimo para mostrar la alerta de reposición
        Long yogur = ensureProducto(porSku, new CrearProductoRequest("LAC-002", "Yogur bebible 1L", categorias.get("Lácteos"), auto, null, UnidadMedida.UNIDAD, bd("1300.00"), bd("1950.00"), true, bd("8"), null), bd("5"), admin);
        ensureCodigo(yogur, "7790742000200", 1, null);

        Long fideos = ensureProducto(porSku, new CrearProductoRequest("ALM-001", "Fideos Tallarín 500g", categorias.get("Almacén"), auto, null, UnidadMedida.UNIDAD, bd("650.00"), bd("1150.00"), true, bd("15"), null), bd("40"), admin);
        ensureCodigo(fideos, "7790070411112", 1, null);

        Long yerba = ensureProducto(porSku, new CrearProductoRequest("ALM-002", "Yerba Playadito 1kg", categorias.get("Almacén"), auto, null, UnidadMedida.UNIDAD, bd("2900.00"), bd("4200.00"), true, bd("10"), null), bd("25"), admin);
        ensureCodigo(yerba, "7793704000904", 1, null);

        ensureProducto(porSku, new CrearProductoRequest("PAN-001", "Pan Francés", categorias.get("Panadería"), auto, 101, UnidadMedida.KG, bd("1200.00"), bd("2400.00"), true, bd("5"), null), bd("12.500"), admin);
        ensureProducto(porSku, new CrearProductoRequest("CAR-001", "Asado de tira", categorias.get("Almacén"), carn, 201, UnidadMedida.KG, bd("6200.00"), bd("9500.00"), true, bd("5"), null), bd("18.000"), admin);

        Long detergente = ensureProducto(porSku, new CrearProductoRequest("LIM-001", "Detergente Magistral 500ml", categorias.get("Limpieza"), auto, null, UnidadMedida.UNIDAD, bd("1350.00"), bd("2200.00"), true, bd("6"), null), bd("15"), admin);
        ensureCodigo(detergente, "7500435123457", 1, null);

        Long alfajor = ensureProducto(porSku, new CrearProductoRequest("GOL-001", "Alfajor Havanna", categorias.get("Golosinas"), auto, null, UnidadMedida.UNIDAD, bd("950.00"), bd("1600.00"), true, bd("12"), null), bd("30"), admin);
        ensureCodigo(alfajor, "7791293012346", 1, null);

        return porSku;
    }

    private Long ensureProducto(
            Map<String, Long> cache, CrearProductoRequest dto, BigDecimal stockInicial, Usuario admin
    ) {
        Long existente = cache.get(dto.sku());
        if (existente != null) {
            return existente;
        }
        Long id = productoService.crear(dto).id();
        movimientoStockService.registrarAjuste(
                new RegistrarAjusteStockRequest(id, DireccionMovimientoStock.ENTRADA, stockInicial, "Stock inicial demo"),
                admin
        );
        cache.put(dto.sku(), id);
        return id;
    }

    private void ensureCodigo(Long productoId, String codigo, int unidadesPorBulto, BigDecimal precioEspecial) {
        if (!productoCodigoRepository.existsByCodigo(codigo)) {
            productoService.agregarCodigo(productoId, new ProductoCodigoRequest(codigo, unidadesPorBulto, precioEspecial));
        }
    }

    private void seedPromociones(Map<String, Long> categorias, Map<String, Long> productos) {
        Set<String> existentes = promocionRepository.findAll().stream()
                .map(Promocion::getNombre)
                .collect(Collectors.toSet());

        OffsetDateTime inicio = OffsetDateTime.now(ZoneOffset.UTC).minusDays(1);
        OffsetDateTime fin = inicio.plusMonths(6);

        if (!existentes.contains("10% OFF en Lácteos")) {
            promocionService.crear(new CrearPromocionRequest(
                    "10% OFF en Lácteos", TipoPromocion.PORCENTAJE, bd("10.00"),
                    null, null, null, categorias.get("Lácteos"), null, inicio, fin, List.of()
            ));
        }
        if (!existentes.contains("2x1 en Alfajores")) {
            promocionService.crear(new CrearPromocionRequest(
                    "2x1 en Alfajores", TipoPromocion.LLEVA_PAGA, null,
                    2, 1, null, null, null, inicio, fin,
                    List.of(new PromocionProductoItemRequest(productos.get("GOL-001"), BigDecimal.ONE))
            ));
        }
        if (!existentes.contains("Pack Coca-Cola x3")) {
            promocionService.crear(new CrearPromocionRequest(
                    "Pack Coca-Cola x3", TipoPromocion.PRECIO_CANTIDAD, null,
                    3, null, bd("7500.00"), null, null, inicio, fin,
                    List.of(new PromocionProductoItemRequest(productos.get("BEB-001"), BigDecimal.ONE))
            ));
        }
    }

    private void seedClientes() {
        Set<String> existentes = clienteRepository.findAll().stream()
                .map(Cliente::getDni)
                .collect(Collectors.toSet());

        crearClienteSiFalta(existentes, new CrearClienteRequest("30123456", "Juan Pérez", "2215551001", null, bd("50000.00")));
        crearClienteSiFalta(existentes, new CrearClienteRequest("32987654", "María González", "2215551002", null, bd("30000.00")));
        crearClienteSiFalta(existentes, new CrearClienteRequest("28456789", "Carlos López", "2215551003", null, bd("20000.00")));
    }

    private void crearClienteSiFalta(Set<String> existentes, CrearClienteRequest dto) {
        if (!existentes.contains(dto.dni())) {
            clienteService.crear(dto);
        }
    }

    private void seedProveedores() {
        Set<String> existentes = proveedorRepository.findAll().stream()
                .map(Proveedor::getCuit)
                .collect(Collectors.toSet());

        crearProveedorSiFalta(existentes, new ProveedorRequest("Distribuidora La Plata SRL", "La Plata Distribuidora", "30711111118", "2214002001", null));
        crearProveedorSiFalta(existentes, new ProveedorRequest("Lácteos del Sur SA", "Lácteos del Sur", "30722222226", "2214002002", null));
        crearProveedorSiFalta(existentes, new ProveedorRequest("Almacén Mayorista Centro", "Mayorista Centro", "30733333334", "2214002003", null));
    }

    private void crearProveedorSiFalta(Set<String> existentes, ProveedorRequest dto) {
        if (!existentes.contains(dto.cuit())) {
            proveedorService.crear(dto);
        }
    }

    private BigDecimal bd(String valor) {
        return new BigDecimal(valor);
    }
}
