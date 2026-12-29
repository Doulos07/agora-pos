import { Ban, Eye, Printer, Undo2 } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { Can } from "@/features/auth";
import { useMediosPagoQuery, useMiSesionActivaQuery } from "@/features/cajas";
import { useConfiguracionQuery } from "@/features/configuracion";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Label, Select, Textarea } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useIdempotencyKey } from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import { TicketImprimible } from "../components/TicketImprimible";
import {
  useAnularVentaMutation,
  useCrearDevolucionMutation,
  useDevolucionesVentaQuery,
  useVentaQuery,
  useVentasRangoQuery,
} from "../hooks/useVentas";
import type { VentaResponse } from "../types/ventas.types";

const toIsoRange = (desdeDate: string, hastaDate: string) => ({
  desde: new Date(`${desdeDate}T00:00:00`).toISOString(),
  hasta: new Date(`${hastaDate}T23:59:59.999`).toISOString(),
});

const DetalleVentaModal = ({
  ventaId,
  onClose,
}: {
  ventaId: number | null;
  onClose: () => void;
}) => {
  const { data: venta, isLoading } = useVentaQuery(ventaId);
  const { data: devoluciones = [] } = useDevolucionesVentaQuery(ventaId);
  const { data: configuracion } = useConfiguracionQuery();

  return (
    <Modal
      open={Boolean(ventaId)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={venta ? `Venta #${venta.id}` : "Detalle de venta"}
      size="xl"
    >
      {isLoading || !venta ? (
        <p className="text-sm text-muted-foreground">Cargando venta...</p>
      ) : (
        <div className="grid grid-cols-1 gap-4 lg:grid-cols-2">
          <div className="flex flex-col gap-3">
            <div className="flex flex-wrap gap-2 text-xs">
              <Badge
                variant={venta.estado === "CONFIRMADA" ? "success" : "destructive"}
              >
                {venta.estado}
              </Badge>
              <span className="text-muted-foreground">
                {formatDateTime(venta.fecha, configuracion?.zonaHoraria)}
              </span>
            </div>
            {venta.motivoAnulacion && (
              <p className="rounded-lg border border-destructive/30 bg-destructive/10 p-2 text-xs text-destructive">
                Anulada por {venta.anuladaPorUsuario}: {venta.motivoAnulacion}
              </p>
            )}
            <div className="overflow-x-auto rounded-lg border border-border">
              <table className="w-full text-left text-xs">
                <thead>
                  <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                    <th className="px-3 py-1.5">Devoluciones previas</th>
                    <th className="px-3 py-1.5 text-right">Total</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-border">
                  {devoluciones.length === 0 ? (
                    <tr>
                      <td colSpan={2} className="px-3 py-2 text-muted-foreground">
                        Sin devoluciones.
                      </td>
                    </tr>
                  ) : (
                    devoluciones.map((d) => (
                      <tr key={d.id}>
                        <td className="px-3 py-2">
                          #{d.id} · {d.motivo} ({d.medioPagoNombre})
                        </td>
                        <td className="px-3 py-2 text-right font-mono">
                          {formatCurrency(d.total)}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
            <Button
              className="no-print self-start"
              variant="outline"
              size="sm"
              onClick={() => window.print()}
            >
              <Printer />
              Imprimir ticket
            </Button>
          </div>
          <TicketImprimible venta={venta} configuracion={configuracion} />
        </div>
      )}
    </Modal>
  );
};

const AnularVentaModal = ({
  venta,
  onClose,
}: {
  venta: VentaResponse | null;
  onClose: () => void;
}) => {
  const [motivo, setMotivo] = useState("");
  const [fondoId, setFondoId] = useState("");
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const anularMutation = useAnularVentaMutation();

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (!venta || !motivo.trim()) {
      toast.error("El motivo de anulación es obligatorio.");
      return;
    }
    anularMutation.mutate(
      {
        id: venta.id,
        payload: {
          motivo: motivo.trim(),
          cuentaFondoReversaId: fondoId ? Number(fondoId) : null,
        },
      },
      {
        onSuccess: () => {
          toast.success(`Venta #${venta.id} anulada`);
          setMotivo("");
          setFondoId("");
          onClose();
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  return (
    <Modal
      open={Boolean(venta)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={venta ? `Anular venta #${venta.id}` : "Anular venta"}
      description="Genera contra-asiento y reversa de stock/saldo (RN-VEN-03)."
      size="sm"
    >
      <form onSubmit={handleSubmit} className="flex flex-col gap-4">
        <div className="flex flex-col gap-1">
          <Label htmlFor="av-motivo">Motivo</Label>
          <Textarea
            id="av-motivo"
            value={motivo}
            onChange={(event) => setMotivo(event.target.value)}
          />
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="av-fondo">
            Fondo de reversa alternativo (RN-VEN-12, opcional)
          </Label>
          <Select
            id="av-fondo"
            value={fondoId}
            onChange={(event) => setFondoId(event.target.value)}
          >
            <option value="">Usar sesión abierta actual</option>
            {fondos.map((f) => (
              <option key={f.id} value={f.id}>
                {f.nombre} ({formatCurrency(f.saldoActual)})
              </option>
            ))}
          </Select>
        </div>
        <div className="flex justify-end gap-2">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button
            type="submit"
            variant="destructive"
            disabled={anularMutation.isPending}
          >
            {anularMutation.isPending ? "Anulando..." : "Anular venta"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const DevolucionModal = ({
  ventaId,
  onClose,
}: {
  ventaId: number | null;
  onClose: () => void;
}) => {
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: venta } = useVentaQuery(ventaId);
  const { data: sesionActiva } = useMiSesionActivaQuery(Boolean(ventaId));
  const { data: mediosPago = [] } = useMediosPagoQuery(true);
  const devolverMutation = useCrearDevolucionMutation();

  const [medioPagoId, setMedioPagoId] = useState("");
  const [motivo, setMotivo] = useState("");
  const [cantidades, setCantidades] = useState<Record<number, string>>({});
  const [reingresan, setReingresan] = useState<Record<number, boolean>>({});

  const handleSubmit = (event: React.FormEvent) => {
    event.preventDefault();
    if (!venta || !sesionActiva || !medioPagoId || !motivo.trim()) {
      toast.error(
        "Necesitás sesión abierta, medio de pago de reintegro y motivo.",
      );
      return;
    }

    const items = venta.items
      .filter((item) => item.id !== null)
      .map((item) => ({
        ventaItemId: item.id as number,
        cantidad: Number(cantidades[item.id as number] ?? 0),
        reingresaStock: reingresan[item.id as number] ?? true,
      }))
      .filter((item) => item.cantidad > 0);

    if (items.length === 0) {
      toast.error("Indicá una cantidad mayor a cero en al menos un ítem.");
      return;
    }

    devolverMutation.mutate(
      {
        idempotencyKey,
        ventaId: venta.id,
        sesionCajaId: sesionActiva.id,
        medioPagoId: Number(medioPagoId),
        motivo: motivo.trim(),
        items,
      },
      {
        onSuccess: (dev) => {
          toast.success(`Devolución #${dev.id} registrada`);
          rotateKey();
          setMotivo("");
          setCantidades({});
          onClose();
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  return (
    <Modal
      open={Boolean(ventaId)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={venta ? `Devolución Venta #${venta.id}` : "Devolución"}
      description="Indicá cantidades a devolver y si reingresan al stock (RN-VEN-04 / RN-STK-02)."
      size="lg"
    >
      {!venta ? (
        <p className="text-sm text-muted-foreground">Cargando ítems...</p>
      ) : (
        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          {!sesionActiva && (
            <p className="rounded-lg border border-amber-500/40 bg-amber-500/10 p-2 text-xs text-amber-800 dark:text-amber-300">
              No tenés una sesión de caja abierta. Abrí un turno para registrar
              devoluciones.
            </p>
          )}
          <div className="overflow-x-auto rounded-lg border border-border">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                  <th className="px-3 py-2">Ítem</th>
                  <th className="px-3 py-2 text-right">Vendido</th>
                  <th className="w-24 px-3 py-2 text-right">Devolver</th>
                  <th className="px-3 py-2 text-center">Reingresa stock</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {venta.items.map((item) => {
                  const itemId = item.id ?? 0;
                  return (
                    <tr key={itemId}>
                      <td className="px-3 py-2">{item.descripcion}</td>
                      <td className="px-3 py-2 text-right font-mono">
                        {item.cantidad}
                      </td>
                      <td className="px-3 py-2">
                        <Input
                          type="number"
                          step="0.001"
                          min="0"
                          max={item.cantidad}
                          value={cantidades[itemId] ?? ""}
                          onChange={(event) =>
                            setCantidades((prev) => ({
                              ...prev,
                              [itemId]: event.target.value,
                            }))
                          }
                          className="h-7 text-right font-mono"
                        />
                      </td>
                      <td className="px-3 py-2 text-center">
                        <input
                          type="checkbox"
                          checked={reingresan[itemId] ?? true}
                          onChange={(event) =>
                            setReingresan((prev) => ({
                              ...prev,
                              [itemId]: event.target.checked,
                            }))
                          }
                          className="size-4 accent-primary"
                        />
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <div className="flex flex-col gap-1">
              <Label htmlFor="dev-mp">Medio de pago de reintegro</Label>
              <Select
                id="dev-mp"
                value={medioPagoId}
                onChange={(event) => setMedioPagoId(event.target.value)}
              >
                <option value="">Seleccionar...</option>
                {mediosPago.map((mp) => (
                  <option key={mp.id} value={mp.id}>
                    {mp.nombre}
                  </option>
                ))}
              </Select>
            </div>
            <div className="flex flex-col gap-1">
              <Label htmlFor="dev-motivo">Motivo</Label>
              <Input
                id="dev-motivo"
                value={motivo}
                onChange={(event) => setMotivo(event.target.value)}
              />
            </div>
          </div>

          <div className="flex justify-end gap-2">
            <Button type="button" variant="outline" onClick={onClose}>
              Cancelar
            </Button>
            <Button
              type="submit"
              disabled={!sesionActiva || devolverMutation.isPending}
            >
              {devolverMutation.isPending
                ? "Registrando..."
                : "Registrar devolución"}
            </Button>
          </div>
        </form>
      )}
    </Modal>
  );
};

export const VentasHistorialPage = () => {
  const today = new Date().toISOString().slice(0, 10);
  const [desdeDate, setDesdeDate] = useState(today);
  const [hastaDate, setHastaDate] = useState(today);
  const [detailId, setDetailId] = useState<number | null>(null);
  const [anularTarget, setAnularTarget] = useState<VentaResponse | null>(null);
  const [devolucionId, setDevolucionId] = useState<number | null>(null);

  const range = toIsoRange(desdeDate, hastaDate);
  const { data: configuracion } = useConfiguracionQuery();
  const { data: ventas = [], isLoading } = useVentasRangoQuery(
    range.desde,
    range.hasta,
  );

  const columns: readonly ColumnDef<VentaResponse>[] = [
    {
      key: "id",
      header: "Ticket",
      cell: (row) => <span className="font-mono text-xs">#{row.id}</span>,
    },
    {
      key: "fecha",
      header: "Fecha",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha, configuracion?.zonaHoraria)}
        </span>
      ),
    },
    {
      key: "caja",
      header: "Caja / Cajero",
      cell: (row) => (
        <div className="flex flex-col text-xs">
          <span className="font-medium text-foreground">
            {row.cajaNombre ?? `Sesión #${row.sesionCajaId}`}
          </span>
          <span className="text-muted-foreground">{row.usuarioNombre}</span>
        </div>
      ),
    },
    {
      key: "cliente",
      header: "Cliente",
      cell: (row) => row.clienteNombre ?? "Consumidor final",
    },
    {
      key: "total",
      header: "Total",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => formatCurrency(row.total),
    },
    {
      key: "estado",
      header: "Estado",
      cell: (row) => (
        <Badge
          variant={row.estado === "CONFIRMADA" ? "success" : "destructive"}
        >
          {row.estado}
        </Badge>
      ),
    },
    {
      key: "acciones",
      header: "Acciones",
      headerClassName: "text-right",
      className: "text-right",
      cell: (row) => (
        <div className="flex justify-end gap-1">
          <Button
            variant="ghost"
            size="icon-sm"
            aria-label={`Ver venta ${row.id}`}
            onClick={() => setDetailId(row.id)}
          >
            <Eye />
          </Button>
          {row.estado === "CONFIRMADA" && (
            <>
              <Can permission="devoluciones:crear">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Devolución venta ${row.id}`}
                  onClick={() => setDevolucionId(row.id)}
                >
                  <Undo2 />
                </Button>
              </Can>
              <Can permission="ventas:anular">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Anular venta ${row.id}`}
                  onClick={() => setAnularTarget(row)}
                >
                  <Ban />
                </Button>
              </Can>
            </>
          )}
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Historial de ventas"
        description="Consulta por rango ISO-8601, reimpresión de tickets, devoluciones y anulaciones."
      />

      <div className="flex flex-wrap items-end gap-3 rounded-xl border border-border bg-card p-4">
        <div className="flex flex-col gap-1">
          <Label htmlFor="ventas-desde">Desde</Label>
          <Input
            id="ventas-desde"
            type="date"
            value={desdeDate}
            onChange={(event) => setDesdeDate(event.target.value)}
          />
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="ventas-hasta">Hasta</Label>
          <Input
            id="ventas-hasta"
            type="date"
            value={hastaDate}
            onChange={(event) => setHastaDate(event.target.value)}
          />
        </div>
      </div>

      <DataTable
        data={ventas}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron ventas en el rango seleccionado."
      />

      <DetalleVentaModal
        ventaId={detailId}
        onClose={() => setDetailId(null)}
      />
      <AnularVentaModal
        venta={anularTarget}
        onClose={() => setAnularTarget(null)}
      />
      <DevolucionModal
        ventaId={devolucionId}
        onClose={() => setDevolucionId(null)}
      />
    </section>
  );
};
