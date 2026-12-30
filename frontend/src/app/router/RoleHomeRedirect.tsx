import { Navigate } from "react-router";
import { hasPermission, useMeQuery } from "@/features/auth";

export const RoleHomeRedirect = () => {
  const { data: usuario, isLoading } = useMeQuery();

  if (isLoading) {
    return null;
  }

  const canSell = hasPermission(usuario, { permission: "ventas:crear" });
  const canManageAdmin = hasPermission(usuario, {
    anyPermission: [
      "productos:gestionar",
      "cajas:gestionar",
      "cajas:auditar",
      "contabilidad:gestionar",
      "usuarios:gestionar",
      "auditoria:ver",
      "compras:gestionar",
      "proveedores:gestionar",
      "configuracion:gestionar",
    ],
  });

  if (canManageAdmin) {
    return <Navigate to="/admin" replace />;
  }

  if (canSell) {
    return <Navigate to="/pos" replace />;
  }

  return <Navigate to="/admin" replace />;
};
