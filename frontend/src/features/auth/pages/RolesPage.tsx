import { Pencil, Plus } from "lucide-react";
import { useState } from "react";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { RolModal } from "../components/RolModal";
import { usePermisosQuery, useRolesQuery } from "../hooks/useRoles";
import type { RolResponse } from "../types/auth.types";

export const RolesPage = () => {
  const [modalOpen, setModalOpen] = useState(false);
  const [editingRol, setEditingRol] = useState<RolResponse | null>(null);
  const { data: roles = [], isLoading } = useRolesQuery();
  const { data: permisos = [] } = usePermisosQuery();

  const columns: readonly ColumnDef<RolResponse>[] = [
    {
      key: "nombre",
      header: "Rol",
      cell: (row) => (
        <div className="flex flex-col">
          <span className="font-medium text-foreground">{row.nombre}</span>
          {row.descripcion && (
            <span className="text-xs text-muted-foreground">
              {row.descripcion}
            </span>
          )}
        </div>
      ),
    },
    {
      key: "permisos",
      header: "Permisos",
      cell: (row) => (
        <div className="flex flex-wrap gap-1">
          {row.permisos.slice(0, 6).map((permiso) => (
            <Badge key={permiso.id} variant="outline" className="font-mono">
              {permiso.codigo}
            </Badge>
          ))}
          {row.permisos.length > 6 && (
            <Badge variant="secondary">+{row.permisos.length - 6} más</Badge>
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
        <Button
          variant="ghost"
          size="icon-sm"
          aria-label={`Editar rol ${row.nombre}`}
          onClick={() => {
            setEditingRol(row);
            setModalOpen(true);
          }}
        >
          <Pencil />
        </Button>
      ),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Roles y permisos"
        description="Configurá los permisos granulares asignados a cada rol."
        actions={
          <Button
            onClick={() => {
              setEditingRol(null);
              setModalOpen(true);
            }}
          >
            <Plus />
            Nuevo rol
          </Button>
        }
      />

      <DataTable
        data={roles}
        columns={columns}
        getRowKey={(row) => row.id}
        loading={isLoading}
        emptyMessage="No hay roles configurados."
      />

      <RolModal
        open={modalOpen}
        onOpenChange={setModalOpen}
        rol={editingRol}
        permisos={permisos}
      />
    </section>
  );
};
