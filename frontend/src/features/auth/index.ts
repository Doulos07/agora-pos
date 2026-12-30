export { Can } from "./components/Can";
export { CambiarUsuarioPinModal } from "./components/CambiarUsuarioPinModal";

export {
  authKeys,
  useActualizarMiPinMutation,
  useLoginMutation,
  useLoginPinMutation,
  useLogoutMutation,
  useMeQuery,
  useOperadoresPinQuery,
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
  useEstablecerPinMutation,
  useToggleUsuarioEstadoMutation,
  useUsuariosQuery,
} from "./hooks/useUsuarios";

export { LoginPage } from "./pages/LoginPage";

export { loginSchema, type LoginFormValues } from "./schemas/login.schema";

export type {
  ActualizarUsuarioRequest,
  AuthResponse,
  CambiarPasswordRequest,
  CrearUsuarioRequest,
  EstablecerPinRequest,
  LoginPinRequest,
  LoginRequest,
  OperadorPinResponse,
  PermisoResponse,
  RefreshTokenRequest,
  RolRequest,
  RolResponse,
  UsuarioActualResponse,
  UsuarioResponse,
} from "./types/auth.types";
