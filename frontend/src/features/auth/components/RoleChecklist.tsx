import type { RolResponse } from "../types/auth.types";

interface RoleChecklistProps {
  roles: readonly RolResponse[];
  selectedIds: readonly number[];
  onToggle: (roleId: number) => void;
  error?: string;
}

export const RoleChecklist = ({
  roles,
  selectedIds,
  onToggle,
  error,
}: RoleChecklistProps) => (
  <div className="flex flex-col gap-2">
    <span className="text-sm font-medium text-foreground">Roles asignados</span>
    <div className="grid grid-cols-1 gap-2 rounded-lg border border-input p-3 sm:grid-cols-2">
      {roles.map((rol) => (
        <label
          key={rol.id}
          className="flex cursor-pointer items-center gap-2 text-sm text-foreground"
        >
          <input
            type="checkbox"
            checked={selectedIds.includes(rol.id)}
            onChange={() => onToggle(rol.id)}
            className="size-4 rounded border-input accent-primary"
          />
          <span>{rol.nombre}</span>
        </label>
      ))}
    </div>
    {error && <p className="text-xs text-destructive">{error}</p>}
  </div>
);
