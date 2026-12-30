import { AlertTriangle, ArrowRight, Landmark, TrendingUp } from "lucide-react";
import { Link } from "react-router";
import { useReposicionQuery } from "@/features/catalogo";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import { useLiquidacionRubrosQuery } from "@/features/ventas";
import { StatCard } from "@/shared/components/StatCard";
import { Button } from "@/shared/components/ui/button";
import { formatCurrency } from "@/shared/utils/formatters";

export const ReposicionWidget = () => {
  const { data: reposicion = [] } = useReposicionQuery();
  return (
    <StatCard
      label={
        <span className="flex items-center gap-1.5">
          <AlertTriangle className="size-4 text-amber-600" />
          Productos en reposición
        </span>
      }
      value={reposicion.length}
      footer={
        <Button render={<Link to="/admin/stock" />} nativeButton={false} variant="link" size="xs" className="px-0">
          Ver stock y kardex
          <ArrowRight />
        </Button>
      }
    />
  );
};

export const FondosWidget = () => {
  const { data: fondos = [] } = useCuentasFondoQuery(true);
  const total = fondos.reduce((sum, f) => sum + (f.saldoActual ?? 0), 0);
  return (
    <StatCard
      label={
        <span className="flex items-center gap-1.5">
          <Landmark className="size-4 text-primary" />
          Total en fondos activos
        </span>
      }
      value={formatCurrency(total)}
      footer={
        <Button
          render={<Link to="/admin/contabilidad/fondos" />}
          nativeButton={false}
          variant="link"
          size="xs"
          className="px-0"
        >
          Ver cuentas de fondo
          <ArrowRight />
        </Button>
      }
    />
  );
};

export const VentasMesWidget = () => {
  const today = new Date();
  const desde = new Date(today.getFullYear(), today.getMonth(), 1)
    .toISOString()
    .slice(0, 10);
  const hasta = today.toISOString().slice(0, 10);
  const { data } = useLiquidacionRubrosQuery(desde, hasta);

  return (
    <StatCard
      label={
        <span className="flex items-center gap-1.5">
          <TrendingUp className="size-4 text-emerald-600" />
          Ventas netas del mes
        </span>
      }
      value={formatCurrency(data?.totalVentasNetas ?? 0)}
      footer={
        <Button
          render={<Link to="/admin/reportes/liquidacion-rubros" />}
          nativeButton={false}
          variant="link"
          size="xs"
          className="px-0"
        >
          Ver liquidación por rubros
          <ArrowRight />
        </Button>
      }
    />
  );
};
