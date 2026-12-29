package com.doulos.agora_pos.shared.config;

import com.doulos.agora_pos.auth.repository.UsuarioRepository;
import com.doulos.agora_pos.caja.repository.CajaRepository;
import com.doulos.agora_pos.caja.repository.MedioPagoRepository;
import com.doulos.agora_pos.catalogo.repository.CategoriaRepository;
import com.doulos.agora_pos.catalogo.repository.ProductoRepository;
import com.doulos.agora_pos.catalogo.repository.PromocionRepository;
import com.doulos.agora_pos.catalogo.repository.RubroRepository;
import com.doulos.agora_pos.clientes.repository.ClienteRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaAutomaticaRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaContableRepository;
import com.doulos.agora_pos.contabilidad.repository.CuentaFondoRepository;
import com.doulos.agora_pos.proveedores.repository.ProveedorRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "app.seed-demo.enabled=true")
@Transactional
class DemoDataSeederIntegrationTest {

    @Autowired private DemoDataSeeder seeder;
    @Autowired private UsuarioRepository usuarioRepository;
    @Autowired private CuentaContableRepository cuentaContableRepository;
    @Autowired private CuentaAutomaticaRepository cuentaAutomaticaRepository;
    @Autowired private CuentaFondoRepository cuentaFondoRepository;
    @Autowired private CajaRepository cajaRepository;
    @Autowired private MedioPagoRepository medioPagoRepository;
    @Autowired private CategoriaRepository categoriaRepository;
    @Autowired private RubroRepository rubroRepository;
    @Autowired private ProductoRepository productoRepository;
    @Autowired private PromocionRepository promocionRepository;
    @Autowired private ClienteRepository clienteRepository;
    @Autowired private ProveedorRepository proveedorRepository;

    @Test
    @DisplayName("DemoDataSeeder: siembra catálogo/contabilidad/cajas y es 100% idempotente al re-ejecutarse")
    void seeder_siembraYEsIdempotente() {
        assertTrue(usuarioRepository.existsByEmailIgnoreCase("supervisor@agora.local"));
        assertTrue(usuarioRepository.existsByEmailIgnoreCase("vendedor@agora.local"));
        assertEquals(9, cuentaAutomaticaRepository.count());
        assertEquals(2, cajaRepository.count());
        assertEquals(6, medioPagoRepository.count());
        assertEquals(6, categoriaRepository.count());
        assertEquals(4, rubroRepository.count());
        assertEquals(10, productoRepository.count());
        assertEquals(3, promocionRepository.count());
        assertEquals(3, clienteRepository.count());
        assertEquals(3, proveedorRepository.count());

        long cuentasAntes = cuentaContableRepository.count();
        long fondosAntes = cuentaFondoRepository.count();
        long productosAntes = productoRepository.count();
        long promosAntes = promocionRepository.count();

        // Re-ejecución idempotente: no debe duplicar ni lanzar errores
        seeder.run(new DefaultApplicationArguments());

        assertEquals(cuentasAntes, cuentaContableRepository.count());
        assertEquals(fondosAntes, cuentaFondoRepository.count());
        assertEquals(productosAntes, productoRepository.count());
        assertEquals(promosAntes, promocionRepository.count());
    }
}
