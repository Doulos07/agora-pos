import { Pencil, Plus, Power, PowerOff } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { Can, usePermission } from "@/features/auth";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { StatusBadge } from "@/shared/components/StatusBadge";
import { Button } from "@/shared/components/ui/button";
import { NombreSimpleModal } from "../components/NombreSimpleModal";
import {
  useCategoriasQuery,
  useCrearCategoriaMutation,
  useCrearRubroMutation,
  useEditarCategoriaMutation,
  useEditarRubroMutation,
  useRubrosQuery,
  useToggleCategoriaMutation,
  useToggleRubroMutation,
} from "../hooks/useCatalogo";
import type { CategoriaResponse, RubroResponse } from "../types/catalogo.types";

type SimpleEntity = CategoriaResponse | RubroResponse;

export const CategoriasRubrosPage = () => {
  const canManage = usePermission({ permission: "productos:gestionar" });
  const [catModalOpen, setCatModalOpen] = useState(false);
  const [editingCat, setEditingCat] = useState<CategoriaResponse | null>(null);
  const [rubroModalOpen, setRubroModalOpen] = useState(false);
  const [editingRubro, setEditingRubro] = useState<RubroResponse | null>(null);

  const { data: categorias = [], isLoading: loadingCats } = useCategoriasQuery(false);
  const { data: rubros = [], isLoading: loadingRubros } = useRubrosQuery(false);

  const crearCat = useCrearCategoriaMutation();
  const editarCat = useEditarCategoriaMutation();
  const toggleCat = useToggleCategoriaMutation();
  const crearRubro = useCrearRubroMutation();
  const editarRubro = useEditarRubroMutation();
  const toggleRubro = useToggleRubroMutation();

  const buildColumns = <T extends SimpleEntity>(
    onEdit: (row: T) => void,
    onToggle: (row: T) => void,
  ): readonly ColumnDef<T>[] => [
    {
      key: "nombre",
      header: "Nombre",
      cell: (row) => <span className="font-medium">{row.nombre}</span>,
    },
    {
      key: "activo",
      header: "Estado",
      cell: (row) => <StatusBadge active={row.activo} />,
    },
    ...(canManage
      ? [
          {
            key: "acciones",
            header: "Acciones",
            headerClassName: "text-right",
            className: "text-right",
            cell: (row: T) => (
              <div className="flex justify-end gap-1">
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={`Editar ${row.nombre}`}
                  onClick={() => onEdit(row)}
                >
                  <Pencil />
                </Button>
                <Button
                  variant="ghost"
                  size="icon-sm"
                  aria-label={row.activo ? `Desactivar ${row.nombre}` : `Activar ${row.nombre}`}
                  onClick={() => onToggle(row)}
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
    <section className="flex flex-col gap-6">
      <PageHeader
        title="Categorías y rubros"
        description="Agrupaciones comerciales de productos y clasificación contable de liquidación por rubro."
      />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold">Categorías</h2>
            <Can permission="productos:gestionar">
              <Button
                size="sm"
                onClick={() => {
                  setEditingCat(null);
                  setCatModalOpen(true);
                }}
              >
                <Plus />
                Nueva categoría
              </Button>
            </Can>
          </div>
          <DataTable
            data={categorias}
            columns={buildColumns<CategoriaResponse>(
              (row) => {
                setEditingCat(row);
                setCatModalOpen(true);
              },
              (row) => {
                toggleCat.mutate(
                  { id: row.id, activar: !row.activo },
                  {
                    onSuccess: () =>
                      toast.success(
                        row.activo ? "Categoría desactivada" : "Categoría activada",
                      ),
                    onError: (error) => toastApiError(error),
                  },
                );
              },
            )}
            getRowKey={(row) => row.id}
            loading={loadingCats}
            emptyMessage="No hay categorías cargadas."
          />
        </div>

        <div className="flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-lg font-semibold">Rubros</h2>
            <Can permission="productos:gestionar">
              <Button
                size="sm"
                onClick={() => {
                  setEditingRubro(null);
                  setRubroModalOpen(true);
                }}
              >
                <Plus />
                Nuevo rubro
              </Button>
            </Can>
          </div>
          <DataTable
            data={rubros}
            columns={buildColumns<RubroResponse>(
              (row) => {
                setEditingRubro(row);
                setRubroModalOpen(true);
              },
              (row) => {
                toggleRubro.mutate(
                  { id: row.id, activar: !row.activo },
                  {
                    onSuccess: () =>
                      toast.success(
                        row.activo ? "Rubro desactivado" : "Rubro activado",
                      ),
                    onError: (error) => toastApiError(error),
                  },
                );
              },
            )}
            getRowKey={(row) => row.id}
            loading={loadingRubros}
            emptyMessage="No hay rubros cargados."
          />
        </div>
      </div>

      <NombreSimpleModal
        open={catModalOpen}
        onOpenChange={setCatModalOpen}
        title={editingCat ? "Editar categoría" : "Nueva categoría"}
        entity={editingCat}
        loading={crearCat.isPending || editarCat.isPending}
        onSave={(nombre, onError) => {
          const opts = {
            onSuccess: () => {
              toast.success(editingCat ? "Categoría actualizada" : "Categoría creada");
              setCatModalOpen(false);
            },
            onError,
          };
          if (editingCat) {
            editarCat.mutate({ id: editingCat.id, payload: { nombre } }, opts);
          } else {
            crearCat.mutate({ nombre }, opts);
          }
        }}
      />

      <NombreSimpleModal
        open={rubroModalOpen}
        onOpenChange={setRubroModalOpen}
        title={editingRubro ? "Editar rubro" : "Nuevo rubro"}
        entity={editingRubro}
        loading={crearRubro.isPending || editarRubro.isPending}
        onSave={(nombre, onError) => {
          const opts = {
            onSuccess: () => {
              toast.success(editingRubro ? "Rubro actualizado" : "Rubro creado");
              setRubroModalOpen(false);
            },
            onError,
          };
          if (editingRubro) {
            editarRubro.mutate({ id: editingRubro.id, payload: { nombre } }, opts);
          } else {
            crearRubro.mutate({ nombre }, opts);
          }
        }}
      />
    </section>
  );
};
