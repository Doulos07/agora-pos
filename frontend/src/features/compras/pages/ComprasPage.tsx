import { zodResolver } from "@hookform/resolvers/zod";
import { Ban, CreditCard, Eye, Plus } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link } from "react-router";
import { toast } from "sonner";
import { FORMAS_PAGO_OPTIONS } from "@/features/cajas";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { useProveedoresQuery } from "@/features/proveedores";
import { handleFormApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Label, Select, Textarea } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useIdempotencyKey } from "@/shared/hooks/useIdempotencyKey";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  useAnularCompraMutation,
  useCompraQuery,
  useComprasQuery,
  usePagosCompraQuery,
  useRegistrarCompraPagoMutation,
} from "../hooks/useCompras";
import {
  anularCompraSchema,
  registrarCompraPagoSchema,
  type AnularCompraFormValues,
  type RegistrarCompraPagoFormValues,
} from "../schemas/compras.schema";
import type { CompraResponse, EstadoPago } from "../types/compras.types";

const pagoBadgeVariant = (estado: EstadoPago) =>
  estado === "PAGADO" ? "success" : estado === "PARCIAL" ? "warning" : "secondary";

const DetalleCompraModal = ({
  compraId,
  onClose,
}: {
  compraId: number | null;
  onClose: () => void;
}) => {
  const { data: compra, isLoading } = useCompraQuery(compraId);
  const { data: pagos = [] } = usePagosCompraQuery(compraId);

  return (
    <Modal
      open={Boolean(compraId)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={compra ? `Compra #${compra.id}` : "Detalle de compra"}
      description={
        compra
          ? `${compra.proveedorRazonSocial} · ${compra.nroComprobante ?? "Sin comprobante"}`
          : undefined
      }
      size="xl"
    >
      {isLoading || !compra ? (
        <p className="text-sm text-muted-foreground">Cargando detalle...</p>
      ) : (
        <div className="flex flex-col gap-4">
          <div className="flex flex-wrap gap-2 text-xs">
            <Badge
              variant={compra.estado === "CONFIRMADA" ? "success" : "destructive"}
            >
              {compra.estado}
            </Badge>
            <Badge variant={pagoBadgeVariant(compra.estadoPago)}>
              {compra.estadoPago}
            </Badge>
            <span className="text-muted-foreground">
              Total: {formatCurrency(compra.total)} ·{" "}
              {formatDateTime(compra.fecha)}
            </span>
          </div>

          {compra.motivoAnulacion && (
            <p className="rounded-lg border border-destructive/30 bg-destructive/10 p-3 text-xs text-destructive">
              Anulada por {compra.anuladaPorUsuario}: {compra.motivoAnulacion}
            </p>
          )}

          <div className="overflow-x-auto rounded-lg border border-border">
            <table className="w-full text-left text-xs">
              <thead>
                <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                  <th className="px-3 py-2">Producto</th>
                  <th className="px-3 py-2 text-right">Bultos × U/B</th>
                  <th className="px-3 py-2 text-right">Unidades</th>
                  <th className="px-3 py-2 text-right">Costo</th>
                  <th className="px-3 py-2 text-right">Subtotal</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border">
                {compra.items.map((item) => (
                  <tr key={item.id}>
                    <td className="px-3 py-2">{item.productoNombre}</td>
                    <td className="px-3 py-2 text-right font-mono">
                      {item.cantidadBultos} × {item.unidadesPorBulto}
                    </td>
                    <td className="px-3 py-2 text-right font-mono">
                      {item.cantidadUnidades}
                    </td>
                    <td className="px-3 py-2 text-right font-mono">
                      {formatCurrency(item.costoUnitario)}
                    </td>
                    <td className="px-3 py-2 text-right font-mono font-medium">
                      {formatCurrency(item.subtotal)}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div>
            <h3 className="mb-2 text-sm font-semibold">Pagos registrados</h3>
            {pagos.length === 0 ? (
              <p className="text-xs text-muted-foreground">
                Sin pagos registrados.
              </p>
            ) : (
              <div className="overflow-x-auto rounded-lg border border-border">
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-b border-border bg-muted/50 text-muted-foreground uppercase">
                      <th className="px-3 py-2">Fecha</th>
                      <th className="px-3 py-2">Fondo / Forma</th>
                      <th className="px-3 py-2 text-right">Monto</th>
                      <th className="px-3 py-2">Usuario</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {pagos.map((pago) => (
                      <tr key={pago.id}>
                        <td className="px-3 py-2 text-muted-foreground">
                          {formatDateTime(pago.fecha)}
                        </td>
                        <td className="px-3 py-2">
                          {pago.cuentaFondoNombre} · {pago.formaPago}
                        </td>
                        <td className="px-3 py-2 text-right font-mono">
                          {formatCurrency(pago.monto)}
                        </td>
                        <td className="px-3 py-2">{pago.usuarioNombre}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>
      )}
    </Modal>
  );
};

const PagoCompraModal = ({
  compra,
  onClose,
}: {
  compra: CompraResponse | null;
  onClose: () => void;
}) => {
  const { key: idempotencyKey, rotateKey } = useIdempotencyKey();
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const pagoMutation = useRegistrarCompraPagoMutation();

  const form = useForm<RegistrarCompraPagoFormValues>({
    resolver: zodResolver(registrarCompraPagoSchema),
    defaultValues: {
      cuentaFondoId: "",
      formaPago: "TRANSFERENCIA",
      monto: 0,
      comprobantePago: "",
    },
  });

  const onSubmit = (values: RegistrarCompraPagoFormValues) => {
    if (!compra) return;
    pagoMutation.mutate(
      {
        id: compra.id,
        payload: {
          idempotencyKey,
          cuentaFondoId: Number(values.cuentaFondoId),
          formaPago: values.formaPago,
          monto: values.monto,
          comprobantePago: values.comprobantePago || null,
        },
      },
      {
        onSuccess: (res) => {
          toast.success(
            `Pago registrado. Saldo pendiente: ${formatCurrency(res.saldoPendienteCompra)}`,
          );
          rotateKey();
          form.reset();
          onClose();
        },
        onError: (error) => handleFormApiError(error, form),
      },
    );
  };

  return (
    <Modal
      open={Boolean(compra)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={compra ? `Pagar compra #${compra.id}` : "Registrar pago"}
      description={
        compra
          ? `${compra.proveedorRazonSocial} · Total: ${formatCurrency(compra.total)}`
          : undefined
      }
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <div className="flex flex-col gap-1">
          <Label htmlFor="cp-fondo">Cuenta de fondo origen</Label>
          <Select id="cp-fondo" {...form.register("cuentaFondoId")}>
            <option value="">Seleccionar fondo...</option>
            {fondos.map((f) => (
              <option key={f.id} value={f.id}>
                {f.nombre} ({formatCurrency(f.saldoActual)})
              </option>
            ))}
          </Select>
          {form.formState.errors.cuentaFondoId?.message && (
            <p className="text-xs text-destructive">
              {form.formState.errors.cuentaFondoId.message}
            </p>
          )}
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="cp-forma">Forma de pago</Label>
          <Select id="cp-forma" {...form.register("formaPago")}>
            {FORMAS_PAGO_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.label}
              </option>
            ))}
          </Select>
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="cp-monto">Monto</Label>
          <Input
            id="cp-monto"
            type="number"
            step="0.01"
            min="0.01"
            {...form.register("monto", { valueAsNumber: true })}
          />
          {form.formState.errors.monto?.message && (
            <p className="text-xs text-destructive">
              {form.formState.errors.monto.message}
            </p>
          )}
        </div>
        <div className="flex flex-col gap-1">
          <Label htmlFor="cp-comp">Comprobante (opcional)</Label>
          <Input id="cp-comp" {...form.register("comprobantePago")} />
        </div>
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" disabled={pagoMutation.isPending}>
            {pagoMutation.isPending ? "Registrando..." : "Registrar pago"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const AnularCompraModal = ({
  compra,
  onClose,
}: {
  compra: CompraResponse | null;
  onClose: () => void;
}) => {
  const anularMutation = useAnularCompraMutation();
  const form = useForm<AnularCompraFormValues>({
    resolver: zodResolver(anularCompraSchema),
    defaultValues: { motivo: "" },
  });

  const onSubmit = (values: AnularCompraFormValues) => {
    if (!compra) return;
    anularMutation.mutate(
      { id: compra.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Compra anulada correctamente");
          form.reset();
          onClose();
        },
        onError: (error) => handleFormApiError(error, form),
      },
    );
  };

  return (
    <Modal
      open={Boolean(compra)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title={compra ? `Anular compra #${compra.id}` : "Anular compra"}
      description="Solo se pueden anular compras sin pagos (estado PENDIENTE, RN-COM-04)."
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        className="flex flex-col gap-4"
      >
        <div className="flex flex-col gap-1">
          <Label htmlFor="anular-compra-motivo">Motivo de anulación</Label>
          <Textarea
            id="anular-compra-motivo"
            {...form.register("motivo")}
          />
          {form.formState.errors.motivo?.message && (
            <p className="text-xs text-destructive">
              {form.formState.errors.motivo.message}
            </p>
          )}
        </div>
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button
            type="submit"
            variant="destructive"
            disabled={anularMutation.isPending}
          >
            {anularMutation.isPending ? "Anulando..." : "Anular compra"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const ComprasPage = () => {
  const [proveedorId, setProveedorId] = useState<string>("");
  const [detailId, setDetailId] = useState<number | null>(null);
  const [pagoTarget, setPagoTarget] = useState<CompraResponse | null>(null);
  const [anularTarget, setAnularTarget] = useState<CompraResponse | null>(null);

  const { data: proveedores = [] } = useProveedoresQuery();
  const { data: compras = [], isLoading } = useComprasQuery(
    proveedorId ? Number(proveedorId) : undefined,
  );

  const columns: readonly ColumnDef<CompraResponse>[] = [
    {
      key: "id",
      header: "Compra",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-mono text-xs font-medium">#{row.id}</span>
          <span className="text-xs text-muted-foreground">
            {row.nroComprobante ?? "Sin comprobante"}
          </span>
        </div>
      ),
    },
    {
      key: "proveedor",
      header: "Proveedor",
      cell: (row) => row.proveedorRazonSocial,
    },
    {
      key: "fecha",
      header: "Fecha",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha)}
        </span>
      ),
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
        <div className="flex flex-wrap gap-1">
          <Badge
            variant={row.estado === "CONFIRMADA" ? "success" : "destructive"}
          >
            {row.estado}
          </Badge>
          {row.estado === "CONFIRMADA" && (
            <Badge variant={pagoBadgeVariant(row.estadoPago)}>
              {row.estadoPago}
            </Badge>
          )}
        </div>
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
            aria-label={`Ver compra ${row.id}`}
            onClick={() => setDetailId(row.id)}
          >
            <Eye />
          </Button>
          {row.estado === "CONFIRMADA" && row.estadoPago !== "PAGADO" && (
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Pagar compra ${row.id}`}
              onClick={() => setPagoTarget(row)}
            >
              <CreditCard />
            </Button>
          )}
          {row.estado === "CONFIRMADA" && row.estadoPago === "PENDIENTE" && (
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Anular compra ${row.id}`}
              onClick={() => setAnularTarget(row)}
            >
              <Ban />
            </Button>
          )}
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Compras"
        description="Ingreso de mercadería por bulto, pagos a proveedores y anulaciones."
        actions={
          <Button render={<Link to="/admin/compras/nueva" />}>
            <Plus />
            Nueva compra
          </Button>
        }
      />

      <div className="flex items-end gap-3 rounded-xl border border-border bg-card p-4">
        <div className="flex min-w-64 flex-col gap-1">
          <Label htmlFor="compras-prov">Proveedor</Label>
          <Select
            id="compras-prov"
            value={proveedorId}
            onChange={(event) => setProveedorId(event.target.value)}
          >
            <option value="">Todos</option>
            {proveedores.map((p) => (
              <option key={p.id} value={p.id}>
                {p.razonSocial}
              </option>
            ))}
          </Select>
        </div>
      </div>

      <DataTable
        data={compras}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron compras."
      />

      <DetalleCompraModal
        compraId={detailId}
        onClose={() => setDetailId(null)}
      />
      <PagoCompraModal
        compra={pagoTarget}
        onClose={() => setPagoTarget(null)}
      />
      <AnularCompraModal
        compra={anularTarget}
        onClose={() => setAnularTarget(null)}
      />
    </section>
  );
};
