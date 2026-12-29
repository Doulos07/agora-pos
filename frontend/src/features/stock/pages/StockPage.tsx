import { zodResolver } from "@hookform/resolvers/zod";
import { AlertTriangle, MinusCircle, SlidersHorizontal } from "lucide-react";
import { useMemo, useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { Can } from "@/features/auth";
import {
  useProductosQuery,
  useReposicionQuery,
  type ProductoResponse,
} from "@/features/catalogo";
import { handleFormApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Label, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { formatDateTime } from "@/shared/utils/formatters";
import {
  useKardexQuery,
  useRegistrarAjusteMutation,
  useRegistrarMermaMutation,
} from "../hooks/useStock";
import {
  ajusteStockSchema,
  mermaSchema,
  type AjusteStockFormValues,
  type MermaFormValues,
} from "../schemas/stock.schema";
import type { MovimientoStockResponse } from "../types/stock.types";

const MermaModal = ({
  open,
  onOpenChange,
  defaultProductoId,
  productos,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  defaultProductoId: number | null;
  productos: readonly ProductoResponse[];
}) => {
  const mermaMutation = useRegistrarMermaMutation();
  const options = useMemo(
    () =>
      productos
        .filter((p) => p.controlaStock)
        .map((p) => ({
          label: `${p.nombre} (Stock: ${p.stockActual} ${p.unidadMedida})`,
          value: String(p.id),
        })),
    [productos],
  );

  const form = useForm<MermaFormValues>({
    resolver: zodResolver(mermaSchema),
    values: {
      productoId: defaultProductoId ? String(defaultProductoId) : "",
      cantidad: 1,
      motivo: "",
    },
  });

  const onSubmit = (values: MermaFormValues) => {
    mermaMutation.mutate(
      {
        productoId: Number(values.productoId),
        cantidad: values.cantidad,
        motivo: values.motivo,
      },
      {
        onSuccess: () => {
          toast.success("Merma registrada correctamente");
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(mermaSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Registrar merma"
      description="Registra una salida inmutable de stock con motivo obligatorio (RN-STK-06)."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={mermaSchema}
          form={form}
          dynamicOptions={{ productoId: options }}
        />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button
            type="submit"
            variant="destructive"
            disabled={mermaMutation.isPending}
          >
            {mermaMutation.isPending ? "Registrando..." : "Registrar merma"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const AjusteModal = ({
  open,
  onOpenChange,
  defaultProductoId,
  productos,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  defaultProductoId: number | null;
  productos: readonly ProductoResponse[];
}) => {
  const ajusteMutation = useRegistrarAjusteMutation();
  const options = useMemo(
    () =>
      productos
        .filter((p) => p.controlaStock)
        .map((p) => ({
          label: `${p.nombre} (Stock: ${p.stockActual} ${p.unidadMedida})`,
          value: String(p.id),
        })),
    [productos],
  );

  const form = useForm<AjusteStockFormValues>({
    resolver: zodResolver(ajusteStockSchema),
    values: {
      productoId: defaultProductoId ? String(defaultProductoId) : "",
      direccion: "ENTRADA",
      cantidad: 1,
      motivo: "",
    },
  });

  const onSubmit = (values: AjusteStockFormValues) => {
    ajusteMutation.mutate(
      {
        productoId: Number(values.productoId),
        direccion: values.direccion,
        cantidad: values.cantidad,
        motivo: values.motivo,
      },
      {
        onSuccess: () => {
          toast.success("Ajuste de stock registrado correctamente");
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(ajusteStockSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Registrar ajuste de stock"
      description="Los movimientos son inmutables; cada corrección genera un nuevo ajuste con motivo."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields
          schema={ajusteStockSchema}
          form={form}
          dynamicOptions={{ productoId: options }}
        />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={ajusteMutation.isPending}>
            {ajusteMutation.isPending ? "Registrando..." : "Registrar ajuste"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const StockPage = () => {
  const [tab, setTab] = useState<"kardex" | "reposicion">("kardex");
  const [productoId, setProductoId] = useState<number | null>(null);
  const [mermaOpen, setMermaOpen] = useState(false);
  const [ajusteOpen, setAjusteOpen] = useState(false);

  const { data: productos = [] } = useProductosQuery({ soloActivos: true });
  const { data: kardex = [], isLoading: loadingKardex } =
    useKardexQuery(productoId);
  const { data: reposicion = [], isLoading: loadingReposicion } =
    useReposicionQuery();

  const kardexColumns: readonly ColumnDef<MovimientoStockResponse>[] = [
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
      key: "tipo",
      header: "Tipo",
      cell: (row) => <Badge variant="outline">{row.tipo}</Badge>,
    },
    {
      key: "direccion",
      header: "Dirección",
      cell: (row) => (
        <Badge
          variant={row.direccion === "ENTRADA" ? "success" : "destructive"}
        >
          {row.direccion}
        </Badge>
      ),
    },
    {
      key: "cantidad",
      header: "Cantidad",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => row.cantidad,
    },
    {
      key: "motivo",
      header: "Motivo",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {row.motivo ?? "—"}
        </span>
      ),
    },
    {
      key: "usuario",
      header: "Usuario",
      cell: (row) => row.usuarioNombre,
    },
  ];

  const reposicionColumns: readonly ColumnDef<ProductoResponse>[] = [
    {
      key: "nombre",
      header: "Producto",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {row.categoriaNombre} · {row.rubroNombre}
          </span>
        </div>
      ),
    },
    {
      key: "actual",
      header: "Stock actual",
      headerClassName: "text-right",
      className: "text-right font-mono",
      cell: (row) => (
        <Badge variant="warning">
          {row.stockActual} {row.unidadMedida}
        </Badge>
      ),
    },
    {
      key: "minimo",
      header: "Stock mínimo",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => `${row.stockMinimo} ${row.unidadMedida}`,
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Stock y Kardex"
        description="Kardex inmutable por producto, registro de mermas/ajustes y alertas de reposición (RN-STK-10)."
        actions={
          <Can permission="productos:gestionar">
            <Button variant="outline" onClick={() => setMermaOpen(true)}>
              <MinusCircle />
              Registrar merma
            </Button>
            <Button onClick={() => setAjusteOpen(true)}>
              <SlidersHorizontal />
              Registrar ajuste
            </Button>
          </Can>
        }
      />

      <div className="flex flex-wrap items-end gap-3 rounded-xl border border-border bg-card p-4">
        <div className="flex gap-1 rounded-lg bg-muted p-1">
          <Button
            type="button"
            variant={tab === "kardex" ? "default" : "ghost"}
            size="sm"
            onClick={() => setTab("kardex")}
          >
            Kardex por producto
          </Button>
          <Button
            type="button"
            variant={tab === "reposicion" ? "default" : "ghost"}
            size="sm"
            onClick={() => setTab("reposicion")}
          >
            <AlertTriangle />
            Reposición ({reposicion.length})
          </Button>
        </div>

        {tab === "kardex" && (
          <div className="flex min-w-72 flex-col gap-1">
            <Label htmlFor="kardex-producto">Producto</Label>
            <Select
              id="kardex-producto"
              value={productoId ?? ""}
              onChange={(event) =>
                setProductoId(
                  event.target.value ? Number(event.target.value) : null,
                )
              }
            >
              <option value="">Seleccionar producto...</option>
              {productos.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.nombre} (Stock: {p.stockActual} {p.unidadMedida})
                </option>
              ))}
            </Select>
          </div>
        )}
      </div>

      {tab === "kardex" ? (
        !productoId ? (
          <p className="rounded-xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
            Seleccioná un producto para consultar sus movimientos de stock.
          </p>
        ) : (
          <DataTable
            data={kardex}
            columns={kardexColumns}
            getRowKey={(row) => row.id}
            loading={loadingKardex}
            emptyMessage="Este producto aún no registra movimientos de stock."
          />
        )
      ) : (
        <DataTable
          data={reposicion}
          columns={reposicionColumns}
          getRowKey={(row) => row.id}
          loading={loadingReposicion}
          emptyMessage="Todos los productos están por encima de su stock mínimo."
        />
      )}

      <MermaModal
        open={mermaOpen}
        onOpenChange={setMermaOpen}
        defaultProductoId={productoId}
        productos={productos}
      />
      <AjusteModal
        open={ajusteOpen}
        onOpenChange={setAjusteOpen}
        defaultProductoId={productoId}
        productos={productos}
      />
    </section>
  );
};
