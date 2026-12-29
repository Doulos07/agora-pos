import { Package, ShoppingCart } from "lucide-react";
import { Link } from "react-router";
import { Can, useMeQuery, usePermission } from "@/features/auth";
import { PageHeader } from "@/shared/components/PageHeader";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import {
  FondosWidget,
  ReposicionWidget,
  VentasMesWidget,
} from "../components/DashboardWidgets";

export const DashboardPage = () => {
  const { data: usuario } = useMeQuery();
  const canSeeReposicion = usePermission({ permission: "productos:ver" });
  const canSeeFondos = usePermission({
    anyPermission: [
      "contabilidad:gestionar",
      "cajas:operar",
      "cajas:gestionar",
      "compras:gestionar",
      "clientes:cobrar",
    ],
  });
  const canSeeLiquidacion = usePermission({
    anyPermission: ["contabilidad:gestionar", "cajas:auditar"],
  });

  return (
    <section className="flex flex-col gap-6">
      <PageHeader
        title={`Hola, ${usuario?.nombreCompleto ?? "usuario"}`}
        description="Resumen operativo de Ágora POS según tus permisos asignados."
        actions={
          <Can permission="ventas:crear">
            <Button render={<Link to="/pos" />} nativeButton={false}>
              <ShoppingCart />
              Abrir Mostrador POS
            </Button>
          </Can>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {canSeeLiquidacion && <VentasMesWidget />}
        {canSeeReposicion && <ReposicionWidget />}
        {canSeeFondos && <FondosWidget />}
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Accesos rápidos</CardTitle>
          <CardDescription>Operaciones frecuentes del comercio.</CardDescription>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-2">
          <Can permission="ventas:crear">
            <Button render={<Link to="/pos" />} nativeButton={false} variant="outline" size="sm">
              <ShoppingCart />
              Mostrador POS
            </Button>
          </Can>
          <Can permission="cajas:operar">
            <Button render={<Link to="/pos/turno" />} nativeButton={false} variant="outline" size="sm">
              Turno de caja
            </Button>
          </Can>
          <Can permission="productos:ver">
            <Button render={<Link to="/admin/productos" />} nativeButton={false} variant="outline" size="sm">
              <Package />
              Productos
            </Button>
          </Can>
          <Can anyPermission={["clientes:cobrar", "clientes:gestionar"]}>
            <Button render={<Link to="/pos/cobros" />} nativeButton={false} variant="outline" size="sm">
              Cobros cuenta corriente
            </Button>
          </Can>
          <Can permission="compras:gestionar">
            <Button render={<Link to="/admin/compras/nueva" />} nativeButton={false} variant="outline" size="sm">
              Nueva compra
            </Button>
          </Can>
          <Can permission="contabilidad:gestionar">
            <Button render={<Link to="/admin/contabilidad/libros" />} nativeButton={false} variant="outline" size="sm">
              Libros contables
            </Button>
          </Can>
        </CardContent>
      </Card>
    </section>
  );
};
