import {
  AlertTriangle,
  ArrowRight,
  Landmark,
  Package,
  ShoppingCart,
  TrendingUp,
} from "lucide-react";
import { Link } from "react-router";
import { Can, useMeQuery, usePermission } from "@/features/auth";
import { useReposicionQuery } from "@/features/catalogo";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { useLiquidacionRubrosQuery } from "@/features/ventas";
import { PageHeader } from "@/shared/components/PageHeader";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import { formatCurrency } from "@/shared/utils/formatters";

const ReposicionWidget = () => {
  const { data: reposicion = [] } = useReposicionQuery();
  return (
    <Card>
      <CardHeader className="pb-2">
        <CardDescription className="flex items-center gap-1.5">
          <AlertTriangle className="size-4 text-amber-600" />
          Productos en reposición
        </CardDescription>
        <CardTitle className="font-mono text-2xl">{reposicion.length}</CardTitle>
      </CardHeader>
      <CardContent>
        <Button render={<Link to="/admin/stock" />} variant="link" size="xs" className="px-0">
          Ver stock y kardex
          <ArrowRight />
        </Button>
      </CardContent>
    </Card>
  );
};

const FondosWidget = () => {
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const total = fondos.reduce((sum, f) => sum + f.saldoActual, 0);
  return (
    <Card>
      <CardHeader className="pb-2">
        <CardDescription className="flex items-center gap-1.5">
          <Landmark className="size-4 text-primary" />
          Total en fondos activos
        </CardDescription>
        <CardTitle className="font-mono text-2xl">
          {formatCurrency(total)}
        </CardTitle>
      </CardHeader>
      <CardContent>
        <Button
          render={<Link to="/admin/contabilidad/fondos" />}
          variant="link"
          size="xs"
          className="px-0"
        >
          Ver cuentas de fondo
          <ArrowRight />
        </Button>
      </CardContent>
    </Card>
  );
};

const VentasMesWidget = () => {
  const today = new Date();
  const desde = new Date(today.getFullYear(), today.getMonth(), 1)
    .toISOString()
    .slice(0, 10);
  const hasta = today.toISOString().slice(0, 10);
  const { data } = useLiquidacionRubrosQuery(desde, hasta);

  return (
    <Card>
      <CardHeader className="pb-2">
        <CardDescription className="flex items-center gap-1.5">
          <TrendingUp className="size-4 text-emerald-600" />
          Ventas netas del mes
        </CardDescription>
        <CardTitle className="font-mono text-2xl">
          {formatCurrency(data?.totalVentasNetas ?? 0)}
        </CardTitle>
      </CardHeader>
      <CardContent>
        <Button
          render={<Link to="/admin/reportes/liquidacion-rubros" />}
          variant="link"
          size="xs"
          className="px-0"
        >
          Ver liquidación por rubros
          <ArrowRight />
        </Button>
      </CardContent>
    </Card>
  );
};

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
            <Button render={<Link to="/pos" />}>
              <ShoppingCart />
              Abrir Mostrador POS
            </Button>
          </Can>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {canSeeVentasMes(canSeeLiquidacion)}
        {canSeeReposicion && <ReposicionWidget />}
        {canSeeFondos && <FondosWidget />}
      </div>

      <Card>
        <CardHeader>
          <CardTitle>Accesos rápidos</CardTitle>
          <CardDescription>
            Operaciones frecuentes del comercio.
          </CardDescription>
        </CardHeader>
        <CardContent className="flex flex-wrap gap-2">
          <Can permission="ventas:crear">
            <Button render={<Link to="/pos" />} variant="outline" size="sm">
              <ShoppingCart />
              Mostrador POS
            </Button>
          </Can>
          <Can permission="cajas:operar">
            <Button render={<Link to="/pos/turno" />} variant="outline" size="sm">
              Turno de caja
            </Button>
          </Can>
          <Can permission="productos:ver">
            <Button render={<Link to="/admin/productos" />} variant="outline" size="sm">
              <Package />
              Productos
            </Button>
          </Can>
          <Can anyPermission={["clientes:cobrar", "clientes:gestionar"]}>
            <Button render={<Link to="/pos/cobros" />} variant="outline" size="sm">
              Cobros cuenta corriente
            </Button>
          </Can>
          <Can permission="compras:gestionar">
            <Button render={<Link to="/admin/compras/nueva" />} variant="outline" size="sm">
              Nueva compra
            </Button>
          </Can>
          <Can permission="contabilidad:gestionar">
            <Button render={<Link to="/admin/contabilidad/libros" />} variant="outline" size="sm">
              Libros contables
            </Button>
          </Can>
        </CardContent>
      </Card>
    </section>
  );
};

const canSeeVentasMes = (allowed: boolean) => (allowed ? <VentasMesWidget /> : null);
