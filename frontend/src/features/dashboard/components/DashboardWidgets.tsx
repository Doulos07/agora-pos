import {
  AlertTriangle,
  ArrowRight,
  Clock,
  Landmark,
  Receipt,
  TrendingUp,
} from "lucide-react";
import { Link } from "react-router";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { useSesionesAdminQuery } from "@/features/cajas";
import { useReposicionQuery } from "@/features/catalogo";
import { useConfiguracionQuery } from "@/features/configuracion";
import { useCuentasFondoQuery } from "@/features/contabilidad";
import {
  useLiquidacionRubrosQuery,
  useVentasRangoQuery,
} from "@/features/ventas";
import { StatCard } from "@/shared/components/StatCard";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from "@/shared/components/ui/card";
import {
  formatCompactCurrency,
  formatCurrency,
  formatDateTime,
} from "@/shared/utils/formatters";

const getMonthRange = () => {
  const today = new Date();
  return {
    desde: new Date(today.getFullYear(), today.getMonth(), 1)
      .toISOString()
      .slice(0, 10),
    hasta: today.toISOString().slice(0, 10),
  };
};

const getTodayIsoRange = () => {
  const today = new Date().toISOString().slice(0, 10);
  return {
    desde: new Date(`${today}T00:00:00`).toISOString(),
    hasta: new Date(`${today}T23:59:59.999`).toISOString(),
  };
};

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
  const { desde, hasta } = getMonthRange();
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

export const MiniRubrosChartWidget = () => {
  const { desde, hasta } = getMonthRange();
  const { data } = useLiquidacionRubrosQuery(desde, hasta);
  const topRubros = [...(data?.rubros ?? [])]
    .sort((a, b) => b.ventasNetas - a.ventasNetas)
    .slice(0, 5);

  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between gap-2">
        <div>
          <CardTitle className="text-base">Top rubros del mes</CardTitle>
          <CardDescription>Ingreso real vs. ganancia estimada.</CardDescription>
        </div>
        <Button
          render={<Link to="/admin/reportes/liquidacion-rubros" />}
          nativeButton={false}
          variant="ghost"
          size="xs"
        >
          Ver detalle
          <ArrowRight />
        </Button>
      </CardHeader>
      <CardContent className="h-56">
        {topRubros.length === 0 ? (
          <p className="flex h-full items-center justify-center text-sm text-muted-foreground">
            Sin ventas registradas este mes.
          </p>
        ) : (
          <ResponsiveContainer width="100%" height="100%">
            <BarChart
              data={topRubros}
              margin={{ top: 4, right: 8, left: 0, bottom: 0 }}
            >
              <CartesianGrid
                vertical={false}
                strokeDasharray="3 3"
                stroke="var(--color-border)"
              />
              <XAxis
                dataKey="rubroNombre"
                fontSize={11}
                tickLine={false}
                axisLine={false}
                tick={{ fill: "var(--color-muted-foreground)" }}
              />
              <YAxis
                fontSize={11}
                width={68}
                tickLine={false}
                axisLine={false}
                tick={{ fill: "var(--color-muted-foreground)" }}
                tickFormatter={formatCompactCurrency}
              />
              <Tooltip
                formatter={(value) =>
                  formatCurrency(typeof value === "number" ? value : 0)
                }
              />
              <Bar
                dataKey="ventasNetas"
                name="Ingreso real"
                fill="var(--color-chart-1)"
                radius={[5, 5, 0, 0]}
                maxBarSize={36}
              />
              <Bar
                dataKey="margenBruto"
                name="Ganancia"
                fill="var(--color-chart-2)"
                radius={[5, 5, 0, 0]}
                maxBarSize={36}
              />
            </BarChart>
          </ResponsiveContainer>
        )}
      </CardContent>
    </Card>
  );
};

export const UltimasVentasWidget = () => {
  const { desde, hasta } = getTodayIsoRange();
  const { data: config } = useConfiguracionQuery();
  const { data: ventas = [], isLoading } = useVentasRangoQuery(desde, hasta);
  const recientes = ventas.slice(0, 5);

  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between gap-2">
        <div>
          <CardTitle className="flex items-center gap-1.5 text-base">
            <Receipt className="size-4 text-primary" />
            Últimas ventas de hoy
          </CardTitle>
          <CardDescription>
            {ventas.length} ticket(s) registrado(s) hoy.
          </CardDescription>
        </div>
        <Button
          render={<Link to="/admin/ventas" />}
          nativeButton={false}
          variant="ghost"
          size="xs"
        >
          Ver todas
          <ArrowRight />
        </Button>
      </CardHeader>
      <CardContent>
        {isLoading ? (
          <p className="text-sm text-muted-foreground">Cargando ventas...</p>
        ) : recientes.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            Todavía no hay ventas hoy.
          </p>
        ) : (
          <ul className="divide-y divide-border text-sm">
            {recientes.map((v) => (
              <li
                key={v.id}
                className="flex items-center justify-between gap-3 py-2"
              >
                <div className="min-w-0">
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-medium">
                      #{v.id}
                    </span>
                    <span className="truncate">
                      {v.clienteNombre ?? "Consumidor final"}
                    </span>
                    {v.estado === "ANULADA" && (
                      <Badge variant="destructive">Anulada</Badge>
                    )}
                  </div>
                  <p className="text-xs text-muted-foreground">
                    {formatDateTime(v.fecha, config?.zonaHoraria)}
                  </p>
                </div>
                <span className="shrink-0 font-mono font-medium tabular-nums">
                  {formatCurrency(v.total)}
                </span>
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  );
};

export const AlertasReposicionWidget = ({
  canCompra,
}: {
  canCompra: boolean;
}) => {
  const { data: reposicion = [], isLoading } = useReposicionQuery();
  const top = reposicion.slice(0, 5);

  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between gap-2">
        <div>
          <CardTitle className="flex items-center gap-1.5 text-base">
            <AlertTriangle className="size-4 text-amber-600" />
            Alertas de reposición
          </CardTitle>
          <CardDescription>
            Productos en o por debajo del stock mínimo.
          </CardDescription>
        </div>
        <Button
          render={
            <Link to={canCompra ? "/admin/compras/nueva" : "/admin/stock"} />
          }
          nativeButton={false}
          variant="ghost"
          size="xs"
        >
          {canCompra ? "Nueva compra" : "Ver stock"}
          <ArrowRight />
        </Button>
      </CardHeader>
      <CardContent>
        {isLoading ? (
          <p className="text-sm text-muted-foreground">Cargando stock...</p>
        ) : top.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            Todos los productos tienen stock suficiente.
          </p>
        ) : (
          <ul className="divide-y divide-border text-sm">
            {top.map((p) => (
              <li
                key={p.id}
                className="flex items-center justify-between gap-3 py-2"
              >
                <div className="min-w-0">
                  <p className="truncate font-medium">{p.nombre}</p>
                  <p className="text-xs text-muted-foreground">
                    Mínimo: {p.stockMinimo} {p.unidadMedida}
                  </p>
                </div>
                <Badge variant="warning" className="shrink-0 font-mono">
                  {p.stockActual} {p.unidadMedida}
                </Badge>
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  );
};

export const TurnosAbiertosWidget = () => {
  const { data: config } = useConfiguracionQuery();
  const { data: sesiones = [], isLoading } = useSesionesAdminQuery({
    estado: "ABIERTA",
  });

  return (
    <Card>
      <CardHeader className="flex flex-row items-start justify-between gap-2">
        <div>
          <CardTitle className="flex items-center gap-1.5 text-base">
            <Clock className="size-4 text-emerald-600" />
            Turnos de caja abiertos
          </CardTitle>
          <CardDescription>
            {sesiones.length} caja(s) operando ahora mismo.
          </CardDescription>
        </div>
        <Button
          render={<Link to="/admin/sesiones" />}
          nativeButton={false}
          variant="ghost"
          size="xs"
        >
          Ver sesiones
          <ArrowRight />
        </Button>
      </CardHeader>
      <CardContent>
        {isLoading ? (
          <p className="text-sm text-muted-foreground">Cargando turnos...</p>
        ) : sesiones.length === 0 ? (
          <p className="text-sm text-muted-foreground">
            No hay cajas abiertas en este momento.
          </p>
        ) : (
          <ul className="divide-y divide-border text-sm">
            {sesiones.map((s) => (
              <li
                key={s.id}
                className="flex items-center justify-between gap-3 py-2"
              >
                <div className="min-w-0">
                  <p className="truncate font-medium">{s.cajaNombre}</p>
                  <p className="text-xs text-muted-foreground">
                    {s.usuarioApertura} ·{" "}
                    {formatDateTime(s.fechaApertura, config?.zonaHoraria)}
                  </p>
                </div>
                <Badge variant="success" className="shrink-0">
                  ABIERTA
                </Badge>
              </li>
            ))}
          </ul>
        )}
      </CardContent>
    </Card>
  );
};
