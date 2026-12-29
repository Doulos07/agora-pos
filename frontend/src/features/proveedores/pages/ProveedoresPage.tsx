import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { useForm } from "react-hook-form";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Label } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import { useDebouncedValue } from "@/shared/hooks/useDebouncedValue";
import { formatCurrency } from "@/shared/utils/formatters";
import {
  useCrearProveedorMutation,
  useEditarProveedorMutation,
  useProveedoresQuery,
  useToggleProveedorMutation,
} from "../hooks/useProveedores";
import {
  proveedorSchema,
  type ProveedorFormValues,
} from "../schemas/proveedores.schema";
import type { ProveedorResponse } from "../types/proveedores.types";

const ProveedorModal = ({
  open,
  onOpenChange,
  proveedor,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  proveedor: ProveedorResponse | null;
}) => {
  const crearMutation = useCrearProveedorMutation();
  const editarMutation = useEditarProveedorMutation();
  const isEditing = Boolean(proveedor);

  const form = useForm<ProveedorFormValues>({
    resolver: zodResolver(proveedorSchema),
    values: proveedor
      ? {
          razonSocial: proveedor.razonSocial,
          nombreFantasia: proveedor.nombreFantasia ?? "",
          cuit: proveedor.cuit ?? "",
          telefono: proveedor.telefono,
          telefonoOpcional: proveedor.telefonoOpcional ?? "",
        }
      : {
          razonSocial: "",
          nombreFantasia: "",
          cuit: "",
          telefono: "",
          telefonoOpcional: "",
        },
  });

  const onSubmit = (values: ProveedorFormValues) => {
    const payload = {
      razonSocial: values.razonSocial,
      nombreFantasia: values.nombreFantasia || null,
      cuit: values.cuit || null,
      telefono: values.telefono,
      telefonoOpcional: values.telefonoOpcional || null,
    };

    const opts = {
      onSuccess: () => {
        toast.success(
          isEditing ? "Proveedor actualizado" : "Proveedor creado",
        );
        onOpenChange(false);
      },
      onError: (error: unknown) => {
        handleFormApiError(error, form, {
          fields: Object.keys(proveedorSchema.shape),
        });
      },
    };

    if (proveedor) {
      editarMutation.mutate({ id: proveedor.id, payload }, opts);
    } else {
      crearMutation.mutate(payload, opts);
    }
  };

  const pending = crearMutation.isPending || editarMutation.isPending;

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? "Editar proveedor" : "Nuevo proveedor"}
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={proveedorSchema} form={form} />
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
                : "Crear proveedor"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const ProveedoresPage = () => {
  const canManage = usePermission({ permission: "proveedores:gestionar" });
  const [texto, setTexto] = useState("");
  const [soloActivos, setSoloActivos] = useState(false);
  const [soloConDeuda, setSoloConDeuda] = useState(false);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<ProveedorResponse | null>(null);

  const debouncedTexto = useDebouncedValue(texto, 250);
  const { data: proveedores = [], isLoading } = useProveedoresQuery({
    texto: debouncedTexto || undefined,
    soloActivos,
    soloConDeuda,
  });
  const toggleMutation = useToggleProveedorMutation();

  const columns: readonly ColumnDef<ProveedorResponse>[] = [
    {
      key: "razon",
      header: "Proveedor",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.razonSocial}</span>
          <span className="text-xs text-muted-foreground">
            {row.nombreFantasia ? `${row.nombreFantasia} · ` : ""}
            {row.cuit ? `CUIT ${row.cuit} · ` : ""}
            {row.telefono}
          </span>
        </div>
      ),
    },
    {
      key: "saldo",
      header: "Saldo adeudado",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => (
        <Badge variant={row.saldo > 0 ? "warning" : "secondary"}>
          {formatCurrency(row.saldo)}
        </Badge>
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
    ...(canManage
      ? [
          {
            key: "acciones",
            header: "Acciones",
            headerClassName: "text-right",
            className: "text-right",
            cell: (row: ProveedorResponse) => (
              <div className="flex justify-end gap-1">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Editar ${row.razonSocial}`}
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
                      ? `Desactivar ${row.razonSocial}`
                      : `Activar ${row.razonSocial}`
                  }
                  onClick={() => {
                    toggleMutation.mutate(
                      { id: row.id, activar: !row.activo },
                      {
                        onSuccess: () =>
                          toast.success(
                            row.activo
                              ? "Proveedor desactivado"
                              : "Proveedor activado",
                          ),
                        onError: (error) => toastApiError(error),
                      },
                    );
                  }}
                >
                  {row.activo ? <PowerOff /> : <Power />}
                </Button>
              </div>
            ),
          },
        ]
      : []),
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Proveedores"
        description="Padrón de proveedores y control de saldos pendientes (RN-COM-07)."
        actions={
          <Can permission="proveedores:gestionar">
            <Button
              onClick={() => {
                setEditing(null);
                setModalOpen(true);
              }}
            >
              <Plus />
              Nuevo proveedor
            </Button>
          </Can>
        }
      />

      <div className="flex flex-wrap items-end gap-4 rounded-xl border border-border bg-card p-4">
        <div className="flex min-w-64 flex-1 flex-col gap-1">
          <Label htmlFor="prov-buscar">Buscar</Label>
          <Input
            id="prov-buscar"
            placeholder="Razón social, fantasía o CUIT..."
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
        data={proveedores}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No se encontraron proveedores."
      />

      <ProveedorModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        proveedor={editing}
      />
    </section>
  );
};
