import type { UsuarioActualResponse } from "../types/auth.types";
import { useMeQuery } from "./useAuth";

export interface PermissionCheck {
  permission?: string;
  anyPermission?: readonly string[];
  role?: string;
  anyRole?: readonly string[];
}

export const hasPermission = (
  usuario: UsuarioActualResponse | undefined,
  { permission, anyPermission, role, anyRole }: PermissionCheck,
): boolean => {
  if (!usuario) {
    return false;
  }

  const hasRole = role ? usuario.roles.includes(role) : true;
  const hasAnyRole =
    anyRole && anyRole.length > 0
      ? anyRole.some((item) => usuario.roles.includes(item))
      : true;

  const hasPerm = permission ? usuario.permisos.includes(permission) : true;
  const hasAnyPerm =
    anyPermission && anyPermission.length > 0
      ? anyPermission.some((item) => usuario.permisos.includes(item))
      : true;

  return hasRole && hasAnyRole && hasPerm && hasAnyPerm;
};

/**
 * Evalúa si el usuario autenticado (`/api/auth/me`) cumple el permiso y/o rol indicado.
 * Nota: el backend devuelve `roles` sin prefijo `ROLE_` (ej. `"SUPERADMIN"`).
 */
export const usePermission = (check: PermissionCheck): boolean => {
  const { data: usuario } = useMeQuery();
  return hasPermission(usuario, check);
};
