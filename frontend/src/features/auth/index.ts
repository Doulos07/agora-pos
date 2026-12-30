export { Can } from "./components/Can";

export {
  authKeys,
  useLoginMutation,
  useLogoutMutation,
  useMeQuery,
} from "./hooks/useAuth";

export {
  hasPermission,
  usePermission,
  type PermissionCheck,
} from "./hooks/usePermission";
export {
  rolKeys,
  useCrearRolMutation,
  useEditarRolMutation,
  usePermisosQuery,
  useRolesQuery,
} from "./hooks/useRoles";
export {
  usuarioKeys,
  useCambiarPasswordMutation,
  useCrearUsuarioMutation,
  useEditarUsuarioMutation,
  useToggleUsuarioEstadoMutation,
  useUsuariosQuery,
} from "./hooks/useUsuarios";

export { LoginPage } from "./pages/LoginPage";
export { RolesPage } from "./pages/RolesPage";
export { UsuariosPage } from "./pages/UsuariosPage";

export { loginSchema, type LoginFormValues } from "./schemas/login.schema";

export type {
  ActualizarUsuarioRequest,
  AuthResponse,
  CambiarPasswordRequest,
  CrearUsuarioRequest,
  LoginRequest,
  PermisoResponse,
  RefreshTokenRequest,
  RolRequest,
  RolResponse,
  UsuarioActualResponse,
  UsuarioResponse,
} from "./types/auth.types";
