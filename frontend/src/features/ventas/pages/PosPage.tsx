import { useEffect, useRef, useState } from "react";
import { Link } from "react-router";
import { toast } from "sonner";
import { usePermission } from "@/features/auth";
import {
  useMediosPagoQuery,
  useMiSesionActivaQuery,
  useSesionesAbiertasQuery,
} from "@/features/cajas";
import { useProductosQuery, useRubrosQuery } from "@/features/catalogo";
import { useClientesQuery } from "@/features/clientes";
import { useConfiguracionQuery } from "@/features/configuracion";
import { toastApiError } from "@/shared/api/apiError";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import { useBarcodeScanner } from "@/shared/hooks/useBarcodeScanner";
import { useOnlineStatus } from "@/shared/hooks/useOnlineStatus";
import { CarritoPosTable } from "../components/CarritoPosTable";
import { ItemLibreModal } from "../components/ItemLibreModal";
import { PanelCobroModal } from "../components/PanelCobroModal";
import { PosPluRapidos } from "../components/PosPluRapidos";
import { PosResumenCard } from "../components/PosResumenCard";
import { PosSearchBar } from "../components/PosSearchBar";
import { TicketModal } from "../components/TicketModal";
import { toItemRequests, usePosCarrito } from "../hooks/usePosCarrito";
import { useCrearVentaMutation } from "../hooks/useVentas";
import type { VentaResponse } from "../types/ventas.types";

export const PosPage = () => {
  const canOmitirAjuste = usePermission({
    anyPermission: ["cajas:gestionar", "ventas:anular"],
  });
  const isOnline = useOnlineStatus();
  const scanInputRef = useRef<HTMLInputElement>(null);

  const { data: miSesionActiva, isLoading: loadingSesion } =
    useMiSesionActivaQuery(true);
  const { data: sesionesAbiertas = [], isLoading: loadingAbiertas } =
    useSesionesAbiertasQuery(!loadingSesion && !miSesionActiva);
  const sesionActiva = miSesionActiva ?? sesionesAbiertas[0] ?? null;
  const { data: mediosPago = [] } = useMediosPagoQuery(true);
  const { data: clientes = [] } = useClientesQuery({ soloActivos: true });
  const { data: rubros = [] } = useRubrosQuery(true);
  const { data: productos = [] } = useProductosQuery({ soloActivos: true });
  const { data: configuracion } = useConfiguracionQuery();

  const crearVentaMutation = useCrearVentaMutation();

  const [clienteId, setClienteId] = useState("");
  const [libreOpen, setLibreOpen] = useState(false);
  const [cobroOpen, setCobroOpen] = useState(false);
  const [ticketVenta, setTicketVenta] = useState<VentaResponse | null>(null);

  const pos = usePosCarrito({ mediosPago, canOmitirAjuste, cobroOpen });

  const openCobroModal = () => {
    pos.initPagos();
    setCobroOpen(true);
  };

  // Atajos de teclado: F2 enfoca escáner, F4 abre cobro
  useEffect(() => {
    const handleShortcuts = (event: KeyboardEvent) => {
      if (event.key === "F2") {
        event.preventDefault();
        scanInputRef.current?.focus();
      } else if (event.key === "F4" && pos.cart.length > 0 && sesionActiva) {
        event.preventDefault();
        openCobroModal();
      }
    };
    window.addEventListener("keydown", handleShortcuts);
    return () => window.removeEventListener("keydown", handleShortcuts);
  });

  useBarcodeScanner({
    enabled: Boolean(sesionActiva) && !cobroOpen && !libreOpen && !ticketVenta,
    onScan: (code) => {
      void pos.addProductCode(code);
    },
  });

  const handleConfirmarVenta = () => {
    if (!isOnline) {
      toast.error("Sin conexión. Verificá la red antes de confirmar la venta.");
      return;
    }
    if (!sesionActiva) {
      toast.error("Necesitás abrir un turno de caja antes de confirmar.");
      return;
    }
    if (pos.simError || !pos.simulacion) {
      toast.error("No se pudo recalcular el ticket. Reintentá en un momento.");
      return;
    }
    if (!pos.pagosCubrenSubtotal) {
      pos.warnInvalidPagos();
      return;
    }

    crearVentaMutation.mutate(
      {
        idempotencyKey: pos.idempotencyKey,
        sesionCajaId: sesionActiva.id,
        clienteId: clienteId ? Number(clienteId) : null,
        items: toItemRequests(pos.cart),
        pagos: pos.buildPagosPayload(),
      },
      {
        onSuccess: (venta) => {
          toast.success(`Venta #${venta.id} confirmada`);
          setCobroOpen(false);
          setClienteId("");
          pos.clearCart();
          setTicketVenta(venta);
        },
        // 409 / 422 NO limpian el carrito ni rotan la idempotencyKey
        onError: (error) => {
          toastApiError(error, "No se pudo confirmar la venta.");
        },
      },
    );
  };

  if (loadingSesion || (!miSesionActiva && loadingAbiertas)) {
    return (
      <p className="text-sm text-muted-foreground">Cargando mostrador...</p>
    );
  }

  if (!sesionActiva) {
    return (
      <Card className="mx-auto mt-8 max-w-md">
        <CardHeader>
          <CardTitle>Turno de caja cerrado</CardTitle>
        </CardHeader>
        <CardContent className="flex flex-col gap-3">
          <p className="text-sm text-muted-foreground">
            Para operar el mostrador POS necesitás abrir un turno de caja.
          </p>
          <Button render={<Link to="/pos/turno" />} nativeButton={false}>Ir a abrir turno</Button>
        </CardContent>
      </Card>
    );
  }

  return (
    <section className="grid grid-cols-1 gap-4 lg:grid-cols-3">
      <div className="flex flex-col gap-4 lg:col-span-2">
        <PosSearchBar
          scanInputRef={scanInputRef}
          productos={productos}
          onScanSubmit={pos.addProductCode}
          onSelectProducto={pos.addProductoManual}
          onOpenLibre={() => setLibreOpen(true)}
        />
        <PosPluRapidos
          productos={productos}
          onSelect={(producto) => {
            pos.addProductoManual(producto);
            scanInputRef.current?.focus();
          }}
        />
        <CarritoPosTable
          cart={pos.cart}
          simulacion={pos.simulacion}
          onUpdateCantidad={pos.updateCantidad}
          onRemoveLine={pos.removeLine}
          onClear={pos.clearCart}
        />
      </div>

      <PosResumenCard
        cajaNombre={sesionActiva.cajaNombre}
        clientes={clientes}
        clienteId={clienteId}
        onClienteChange={(id) => {
          setClienteId(id);
          pos.rotateKey();
        }}
        simulacion={pos.simulacion}
        canCobrar={
          isOnline &&
          pos.cart.length > 0 &&
          Boolean(pos.simulacion) &&
          !pos.simulating &&
          !pos.simError
        }
        onCobrar={openCobroModal}
      />

      <ItemLibreModal
        open={libreOpen}
        onOpenChange={setLibreOpen}
        rubros={rubros}
        onAdd={pos.addItemLibre}
      />

      <PanelCobroModal
        open={cobroOpen}
        onOpenChange={setCobroOpen}
        mediosPago={mediosPago}
        pagos={pos.pagos}
        sumPagosBaseCents={pos.sumPagosBaseCents}
        pagosCubrenSubtotal={pos.pagosCubrenSubtotal}
        simulacion={pos.simulacion}
        canOmitirAjuste={canOmitirAjuste}
        totalEfectivoPagos={pos.totalEfectivoPagos}
        efectivoRecibido={pos.efectivoRecibido}
        onEfectivoRecibidoChange={pos.setEfectivoRecibido}
        vuelto={pos.vuelto}
        loading={crearVentaMutation.isPending || pos.simulating}
        confirmDisabled={!isOnline || pos.simError}
        onAddPago={pos.addPago}
        onUpdatePago={pos.updatePago}
        onRemovePago={pos.removePago}
        onConfirm={handleConfirmarVenta}
      />

      <TicketModal
        venta={ticketVenta}
        configuracion={configuracion}
        onClose={() => {
          setTicketVenta(null);
          scanInputRef.current?.focus();
        }}
      />
    </section>
  );
};
