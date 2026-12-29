import { zodResolver } from "@hookform/resolvers/zod";
import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { useForm, useWatch } from "react-hook-form";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { handleFormApiError, toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { SchemaFields } from "@/shared/components/form/SchemaFields";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Label, Select } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import {
  useCrearMedioPagoMutation,
  useEditarMedioPagoMutation,
  useMediosPagoQuery,
  useToggleMedioPagoMutation,
} from "../hooks/useCajas";
import {
  crearMedioPagoSchema,
  editarMedioPagoSchema,
  FORMAS_PAGO_OPTIONS,
  type CrearMedioPagoFormValues,
  type EditarMedioPagoFormValues,
} from "../schemas/cajas.schema";
import type { FormaPago, MedioPagoResponse } from "../types/cajas.types";

const CrearMedioPagoModal = ({
  open,
  onOpenChange,
}: {
  open: boolean;
  onOpenChange: (open: boolean) => void;
}) => {
  const crearMutation = useCrearMedioPagoMutation();
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const form = useForm<CrearMedioPagoFormValues>({
    resolver: zodResolver(crearMedioPagoSchema),
    defaultValues: {
      nombre: "",
      formaPago: "EFECTIVO",
      cuentaFondoId: "",
      esCuentaCorriente: false,
      usaFondoCaja: true,
      recargoPorcentaje: 0,
      descuentoPorcentaje: 0,
    },
  });

  const esCuentaCorriente = useWatch({
    control: form.control,
    name: "esCuentaCorriente",
  });
  const usaFondoCaja = useWatch({
    control: form.control,
    name: "usaFondoCaja",
  });

  const onSubmit = (values: CrearMedioPagoFormValues) => {
    crearMutation.mutate(
      {
        nombre: values.nombre,
        formaPago: values.esCuentaCorriente
          ? null
          : ((values.formaPago || null) as FormaPago | null),
        cuentaFondoId:
          values.esCuentaCorriente || values.usaFondoCaja
            ? null
            : values.cuentaFondoId
              ? Number(values.cuentaFondoId)
              : null,
        esCuentaCorriente: values.esCuentaCorriente,
        usaFondoCaja: values.esCuentaCorriente ? false : values.usaFondoCaja,
        recargoPorcentaje: values.recargoPorcentaje,
        descuentoPorcentaje: values.descuentoPorcentaje,
      },
      {
        onSuccess: () => {
          toast.success("Medio de pago creado");
          form.reset();
          onOpenChange(false);
        },
        onError: (error) => {
          handleFormApiError(error, form);
        },
      },
    );
  };

  return (
    <Modal
      open={open}
      onOpenChange={onOpenChange}
      title="Nuevo medio de pago"
      description="Recargo y descuento son mutuamente excluyentes (RN-PRO-02)."
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <div className="flex flex-col gap-1">
          <Label htmlFor="mp-nombre">Nombre</Label>
          <Input id="mp-nombre" {...form.register("nombre")} />
          {form.formState.errors.nombre?.message && (
            <p className="text-xs text-destructive">
              {form.formState.errors.nombre.message}
            </p>
          )}
        </div>

        <label className="flex cursor-pointer items-center gap-2 text-sm">
          <input
            type="checkbox"
            className="size-4 accent-primary"
            {...form.register("esCuentaCorriente")}
          />
          <span>Es cuenta corriente (Fiado)</span>
        </label>

        {!esCuentaCorriente && (
          <>
            <div className="flex flex-col gap-1">
              <Label htmlFor="mp-forma">Forma de pago</Label>
              <Select id="mp-forma" {...form.register("formaPago")}>
                {FORMAS_PAGO_OPTIONS.map((opt) => (
                  <option key={opt.value} value={opt.value}>
                    {opt.label}
                  </option>
                ))}
              </Select>
            </div>

            <label className="flex cursor-pointer items-center gap-2 text-sm">
              <input
                type="checkbox"
                className="size-4 accent-primary"
                {...form.register("usaFondoCaja")}
              />
              <span>Usa el fondo de la caja de la sesión abierta</span>
            </label>

            {!usaFondoCaja && (
              <div className="flex flex-col gap-1">
                <Label htmlFor="mp-fondo">Cuenta de fondo destino</Label>
                <Select id="mp-fondo" {...form.register("cuentaFondoId")}>
                  <option value="">Seleccionar fondo...</option>
                  {fondos.map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.nombre} ({f.tipo})
                    </option>
                  ))}
                </Select>
              </div>
            )}
          </>
        )}

        <div className="grid grid-cols-2 gap-3">
          <div className="flex flex-col gap-1">
            <Label htmlFor="mp-recargo">Recargo (%)</Label>
            <Input
              id="mp-recargo"
              type="number"
              step="0.01"
              min="0"
              {...form.register("recargoPorcentaje", { valueAsNumber: true })}
            />
          </div>
          <div className="flex flex-col gap-1">
            <Label htmlFor="mp-descuento">Descuento (%)</Label>
            <Input
              id="mp-descuento"
              type="number"
              step="0.01"
              min="0"
              {...form.register("descuentoPorcentaje", { valueAsNumber: true })}
            />
            {form.formState.errors.descuentoPorcentaje?.message && (
              <p className="text-xs text-destructive">
                {form.formState.errors.descuentoPorcentaje.message}
              </p>
            )}
          </div>
        </div>

        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button
            type="button"
            variant="outline"
            onClick={() => onOpenChange(false)}
          >
            Cancelar
          </Button>
          <Button type="submit" disabled={crearMutation.isPending}>
            {crearMutation.isPending ? "Creando..." : "Crear"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

const EditarMedioPagoModal = ({
  medioPago,
  onClose,
}: {
  medioPago: MedioPagoResponse | null;
  onClose: () => void;
}) => {
  const editarMutation = useEditarMedioPagoMutation();
  const form = useForm<EditarMedioPagoFormValues>({
    resolver: zodResolver(editarMedioPagoSchema),
    values: medioPago
      ? {
          nombre: medioPago.nombre,
          recargoPorcentaje: medioPago.recargoPorcentaje,
          descuentoPorcentaje: medioPago.descuentoPorcentaje,
        }
      : undefined,
  });

  const onSubmit = (values: EditarMedioPagoFormValues) => {
    if (!medioPago) return;
    editarMutation.mutate(
      { id: medioPago.id, payload: values },
      {
        onSuccess: () => {
          toast.success("Medio de pago actualizado");
          onClose();
        },
        onError: (error) => {
          handleFormApiError(error, form, {
            fields: Object.keys(editarMedioPagoSchema.shape),
          });
        },
      },
    );
  };

  return (
    <Modal
      open={Boolean(medioPago)}
      onOpenChange={(open) => {
        if (!open) onClose();
      }}
      title="Editar medio de pago"
      size="sm"
    >
      <form
        onSubmit={form.handleSubmit(onSubmit)}
        noValidate
        autoComplete="off"
        className="flex flex-col gap-4"
      >
        <SchemaFields schema={editarMedioPagoSchema} form={form} />
        <div className="flex justify-end gap-2 border-t border-border pt-4">
          <Button type="button" variant="outline" onClick={onClose}>
            Cancelar
          </Button>
          <Button type="submit" disabled={editarMutation.isPending}>
            {editarMutation.isPending ? "Guardando..." : "Guardar"}
          </Button>
        </div>
      </form>
    </Modal>
  );
};

export const MediosPagoPage = () => {
  const canManage = usePermission({ permission: "cajas:gestionar" });
  const [crearOpen, setCrearOpen] = useState(false);
  const [editing, setEditing] = useState<MedioPagoResponse | null>(null);
  const { data: medios = [], isLoading } = useMediosPagoQuery(false);
  const toggleMutation = useToggleMedioPagoMutation();

  const columns: readonly ColumnDef<MedioPagoResponse>[] = [
    {
      key: "nombre",
      header: "Medio de pago",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium">{row.nombre}</span>
          <span className="text-xs text-muted-foreground">
            {row.esCuentaCorriente
              ? "Cuenta corriente (Fiado)"
              : `${row.formaPago ?? "—"} · ${row.usaFondoCaja ? "Usa fondo de caja" : (row.cuentaFondoNombre ?? "Sin fondo")}`}
          </span>
        </div>
      ),
    },
    {
      key: "ajuste",
      header: "Recargo / Descuento",
      cell: (row) =>
        row.recargoPorcentaje > 0 ? (
          <Badge variant="warning">+{row.recargoPorcentaje}% recargo</Badge>
        ) : row.descuentoPorcentaje > 0 ? (
          <Badge variant="success">-{row.descuentoPorcentaje}% desc.</Badge>
        ) : (
          <span className="text-xs text-muted-foreground">Sin ajuste</span>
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
            cell: (row: MedioPagoResponse) => (
              <div className="flex justify-end gap-1">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Editar ${row.nombre}`}
                  onClick={() => setEditing(row)}
                >
                  <Pencil />
                </Button>
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={
                    row.activo
                      ? `Desactivar ${row.nombre}`
                      : `Activar ${row.nombre}`
                  }
                  onClick={() => {
                    toggleMutation.mutate(
                      { id: row.id, activar: !row.activo },
                      {
                        onSuccess: () =>
                          toast.success(
                            row.activo
                              ? "Medio desactivado"
                              : "Medio activado",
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
        title="Medios de pago"
        description="Configurá formas de cobro, cuenta corriente y recargos/descuentos sugeridos."
        actions={
          <Can permission="cajas:gestionar">
            <Button onClick={() => setCrearOpen(true)}>
              <Plus />
              Nuevo medio de pago
            </Button>
          </Can>
        }
      />

      <DataTable
        data={medios}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay medios de pago configurados."
      />

      <CrearMedioPagoModal open={crearOpen} onOpenChange={setCrearOpen} />
      <EditarMedioPagoModal
        medioPago={editing}
        onClose={() => setEditing(null)}
      />
    </section>
  );
};
