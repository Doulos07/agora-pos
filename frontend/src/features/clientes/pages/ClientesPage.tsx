import { zodResolver } from "@hookform/resolvers/zod";
import { Banknote, History, Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { Link } from "react-router";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { useConfiguracionQuery } from "@/features/configuracion";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Label } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  useClientesQuery,
  useCobrosClienteQuery,
  useCrearClienteMutation,
  useEditarClienteMutation,
  useToggleClienteMutation,
} from "../hooks/useClientes";
import {
  clienteSchema,
  type ClienteFormValues,
} from "../schemas/clientes.schema";
import type { ClienteResponse } from "../types/clientes.types";

const ClienteModal = ({
  open,
  onOpenChange,
  cliente,
  limiteDefault,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  cliente: ClienteResponse | null;
  limiteDefault: number;
}) => {
  const crearMutation = useCrearClienteMutation();
  const editarMutation = useEditarClienteMutation();
  const isEditing = Boolean(cliente);

  const form = useForm<ClienteFormValues>({
    resolver: zodResolver(clienteSchema),
    values: cliente
      ? {
          dni: cliente.dni,
          nombreCompleto: cliente.nombreCompleto,
          telefono: cliente.telefono ?? "",
          telefonoOpcional: cliente.telefonoOpcional ?? "",
          limiteCredito: cliente.limiteCredito,
        }
      : {
          dni: "",
          nombreCompleto: "",
          telefono: "",
          telefonoOpcional: "",
          limiteCredito: limiteDefault,
        },
  });

  const onSubmit = (values: ClienteFormValues) => {
    const payload = {
      dni: values.dni,
      nombreCompleto: values.nombreCompleto,
      telefono: values.telefono || null,
      telefonoOpcional: values.telefonoOpcional || null,
      limiteCredito: values.limiteCredito,
    };

    const opts = {
      onSuccess: () => {
        toast.success(isEditing ? "Cliente actualizado" : "Cliente creado");
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(clienteSchema.shape),
        });
      },
    };

    if (cliente) {
      editarMutation.mutate({ id: cliente.id, payload }, opts);
    } else {
      crearMutation.mutate(payload, opts);
    }
  };

  const pending = crearMutation.isPending || editarMutation.isPending;

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar cliente" : "Nuevo cliente"}
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={clienteSchema} form={form} />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={pending}>
            {pending
              ? "Guardando..."
              : isEditing
                ? "Guardar cambios"
                : "Crear cliente"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const HistorialCobrosModal = ({
  cliente,
  onClose,
}: {
  cliente: ClienteResponse | null;
  onClose: () => void;
}) => {
  const { data: cobros = [], isLoading } = useCobrosClienteQuery(
    cliente?.id ?? null,
  );

  return (
    <Modal
      open={Boolean(cliente)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Historial de cobros"
      description={cliente?.nombreCompleto}
      size="lg"
    >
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
            {isLoading ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  Cargando cobros...
                </td>
              </tr>
            ) : cobros.length === 0 ? (
              <tr>
                <td colSpan={4} className="px-3 py-4 text-center text-muted-foreground">
                  No registra cobros.
                </td>
              </tr>
            ) : (
              cobros.map((cobro) => (
                <tr key={cobro.id}>
                  <td className="px-3 py-2 text-muted-foreground">
                    {formatDateTime(cobro.fecha)}
                  </td>
                  <td className="px-3 py-2">
                    {cobro.cuentaFondoNombre} · {cobro.formaPago}
                  </td>
                  <td className="px-3 py-2 text-right font-mono font-medium">
                    {formatCurrency(cobro.monto)}
                  </td>
                  <td className="px-3 py-2">{cobro.usuarioNombre}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </Modal>
  );
};

export const ClientesPage = () => {
  const canManage = usePermission({ permission: "clientes:gestionar" });
  const canCobrar = usePermission({
    anyPermission: ["clientes:cobrar", "clientes:gestionar"],
  });

  const [texto, setTexto] = useState("");
  const [soloActivos, setSoloActivos] = useState(false);
  const [soloConDeuda, setSoloConDeuda] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ClienteResponse | null>(null);
  const [cobrosTarget, setCobrosTarget] = useState<ClienteResponse | null>(
    null,
  );

  const debouncedTexto = useDebouncedValue(texto, 250);
  const { data: config } = useConfiguracionQuery();
  const { data: clientes = [], isLoading } = useClientesQuery({
    texto: debouncedTexto || undefined,
    soloActivos,
    soloConDeuda,
  });
  const toggleMutation = useToggleClienteMutation();

  const columns: readonly ColumnDef<ClienteResponse>[] = [
    {
      key: "nombre",
      header: "Cliente",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombreCompleto}</span>
          <span className="text-xs text-muted-foreground">
            DNI {row.dni}
            {row.telefono ? ` · ${row.telefono}` : ""}
          </span>
        </div>
      ),
    },
    {
      key: "saldo",
      header: "Saldo CC",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => (
        <Badge
          variant={
            row.saldo > 0
              ? "warning"
              : row.saldo < 0
                ? "success"
                : "secondary"
          }
        >
          {formatCurrency(row.saldo)}
        </Badge>
      ),
    },
    {
      key: "limite",
      header: "Límite / Disp.",
      headerClassName: "text-right",
      className: "text-right font-mono text-xs tabular-nums",
      cell: (row) => (
        <div className="flex flex-col">
          <span>{formatCurrency(row.limiteCredito)}</span>
          <span className="text-muted-foreground">
            Disp: {formatCurrency(row.creditoDisponible)}
          </span>
        </div>
      ),
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => (
        <Badge variant={row.activo ? "success" : "destructive"}>
          {row.activo ? "Activo" : "Inactivo"}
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
          {canCobrar && (
            <Button
              variant="ghost"
              size="icon-sm"
              aria-label={`Historial cobros ${row.nombreCompleto}`}
              onClick={() => setCobrosTarget(row)}
            >
              <History />
            </Button>
          )}
          {canManage && (
            <>
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={`Editar ${row.nombreCompleto}`}
                onClick={() => {
                  setEditing(row);
                  setModalOpen(true);
                }}
              >
                <Pencil />
              </Button>
              <Button
                variant="ghost"
                size="icon-sm"
                aria-label={
                  row.activo
                    ? `Desactivar ${row.nombreCompleto}`
                    : `Activar ${row.nombreCompleto}`
                }
                onClick={() => {
                  toggleMutation.mutate(
                    { id: row.id, activar: !row.activo },
                    {
                      onSuccess: () =>
                        toast.success(
                          row.activo
                            ? "Cliente desactivado"
                            : "Cliente activado",
                        ),
                      onError: (error) => toastApiError(error),
                    },
                  );
                }}
              >
                {row.activo ? <PowerOff /> : <Power />}
              </Button>
            </>
          )}
        </div>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Clientes"
        description="Padrón de clientes, límites de crédito y estado de cuenta corriente."
        actions={
          <>
            <Can anyPermission={["clientes:cobrar", "clientes:gestionar"]}>
              <Button render={<Link to="/pos/cobros" />} variant="outline">
                <Banknote />
                Registrar cobro
              </Button>
            </Can>
            <Can permission="clientes:gestionar">
              <Button
                onClick={() => {
                  setEditing(null);
                  setModalOpen(true);
                }}
              >
                <Plus />
                Nuevo cliente
              </Button>
            </Can>
          </>
        }
      />

      <div className="flex flex-wrap items-end gap-4 rounded-xl border border-border bg-card p-4">
        <div className="flex min-w-64 flex-1 flex-col gap-1">
          <Label htmlFor="cli-buscar">Buscar</Label>
          <Input
            id="cli-buscar"
            placeholder="Nombre o DNI..."
            value={texto}
            onChange={(event) => setTexto(event.target.value)}
          />
        </div>
        <label className="flex cursor-pointer items-center gap-2 pb-2 text-sm text-muted-foreground">
          <input
            type="checkbox"
            checked={soloActivos}
            onChange={(event) => setSoloActivos(event.target.checked)}
            className="size-4 accent-primary"
          />
          Solo activos
        </label>
        <label className="flex cursor-pointer items-center gap-2 pb-2 text-sm text-muted-foreground">
          <input
            type="checkbox"
            checked={soloConDeuda}
            onChange={(event) => setSoloConDeuda(event.target.checked)}
            className="size-4 accent-primary"
          />
          Solo con deuda
        </label>
      </div>

      <DataTable
        data={clientes}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron clientes."
      />

      <ClienteModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        cliente={editing}
        limiteDefault={config?.limiteCreditoDefault ?? 0}
      />
      <HistorialCobrosModal
        cliente={cobrosTarget}
        onClose={() => setCobrosTarget(null)}
      />
    </section>
  );
};
