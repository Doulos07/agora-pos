import { useMeQuery } from "./useAuth";

export interface PermissionCheck {
  permission?: string;
  role?: string;
}

/**
 * Evalúa si el usuario autenticado (`/api/auth/me`) cumple el permiso y/o rol indicado.
 * Nota: el backend devuelve `roles` sin prefijo `ROLE_` (ej. `"SUPERADMIN"`).
 */
export const usePermission = ({
  permission,
  role,
}: PermissionCheck): boolean => {
  const { data: usuario } = useMeQuery();

  if (!usuario) {
    return false;
  }

  const hasRole = role ? usuario.roles.includes(role) : true;
  const hasPermission = permission
    ? usuario.permisos.includes(permission)
    : true;

  return hasRole && hasPermission;
};
