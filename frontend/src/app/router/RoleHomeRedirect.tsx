import { Navigate } from "react-router";
import { usePermission } from "@/features/auth";

export const RoleHomeRedirect = () => {
  const canSell = usePermission({ permission: "ventas:crear" });
  const canManageAdmin = usePermission({
    anyPermission: [
      "productos:ver",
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
