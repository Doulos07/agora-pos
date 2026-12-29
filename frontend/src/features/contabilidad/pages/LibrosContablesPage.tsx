import { useState } from "react";
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Button } from "@/shared/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { Input, Label, Select } from "@/shared/components/ui/input";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  useCuentasContableQuery,
  useLibroDiarioQuery,
  useLibroMayorQuery,
  useSumasSaldosQuery,
} from "../hooks/useContabilidad";
import type {
  LibroMayorMovimientoResponse,
  SumaSaldoItemResponse,
} from "../types/contabilidad.types";

type Tab = "diario" | "mayor" | "balance";

const getDefaultDates = () => {
  const today = new Date();
  const firstDay = new Date(today.getFullYear(), today.getMonth(), 1);
  return {
    desde: firstDay.toISOString().slice(0, 10),
    hasta: today.toISOString().slice(0, 10),
  };
};

export const LibrosContablesPage = () => {
  const defaults = getDefaultDates();
  const [tab, setTab] = useState<Tab>("diario");
  const [desde, setDesde] = useState(defaults.desde);
  const [hasta, setHasta] = useState(defaults.hasta);
  const [cuentaId, setCuentaId] = useState<number | null>(null);

  const { data: cuentas = [] } = useCuentasContableQuery({ imputable: true });
  const diarioQuery = useLibroDiarioQuery(desde, hasta);
  const mayorQuery = useLibroMayorQuery(cuentaId, desde, hasta);
  const balanceQuery = useSumasSaldosQuery(desde, hasta);

  const mayorColumns: readonly ColumnDef<LibroMayorMovimientoResponse>[] = [
    {
      key: "fecha",
      header: "Fecha",
      cell: (row) => (
        <span className="text-xs text-muted-foreground">
          {formatDateTime(row.fecha, mayorQuery.data?.zonaHoraria)}
        </span>
      ),
    },
    {
      key: "asiento",
      header: "Asiento",
      cell: (row) => <span className="font-mono text-xs">#{row.asientoId}</span>,
    },
    {
      key: "descripcion",
      header: "Descripción",
      cell: (row) => row.descripcion,
    },
    {
      key: "debe",
      header: "Debe",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => (row.debe > 0 ? formatCurrency(row.debe) : "—"),
    },
    {
      key: "haber",
      header: "Haber",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => (row.haber > 0 ? formatCurrency(row.haber) : "—"),
    },
    {
      key: "saldo",
      header: "Saldo acum.",
      headerClassName: "text-right",
      className: "text-right font-mono font-medium tabular-nums",
      cell: (row) => formatCurrency(row.saldoAcumulado),
    },
  ];

  const balanceColumns: readonly ColumnDef<SumaSaldoItemResponse>[] = [
    {
      key: "codigo",
      header: "Código",
      cell: (row) => <span className="font-mono text-xs">{row.codigo}</span>,
    },
    { key: "nombre", header: "Cuenta", cell: (row) => row.nombre },
    {
      key: "sumaDebe",
      header: "Suma Debe",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.sumaDebe),
    },
    {
      key: "sumaHaber",
      header: "Suma Haber",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.sumaHaber),
    },
    {
      key: "deudor",
      header: "Saldo Deudor",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.saldoDeudor),
    },
    {
      key: "acreedor",
      header: "Saldo Acreedor",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.saldoAcreedor),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Libros contables y balance"
        description="Libro Diario, Libro Mayor por cuenta y Balance de Sumas y Saldos."
      />

      <div className="flex flex-wrap items-end gap-3 rounded-xl border border-border bg-card p-4">
        <div className="flex gap-1 rounded-lg bg-muted p-1">
          {(
            [
              ["diario", "Libro Diario"],
              ["mayor", "Libro Mayor"],
              ["balance", "Sumas y Saldos"],
            ] as const
          ).map(([id, label]) => (
            <Button
              key={id}
              type="button"
              variant={tab === id ? "default" : "ghost"}
              size="sm"
              onClick={() => setTab(id)}
            >
              {label}
            </Button>
          ))}
        </div>

        <div className="flex flex-col gap-1">
          <Label htmlFor="libros-desde">Desde</Label>
          <Input
            id="libros-desde"
            type="date"
            value={desde}
            onChange={(event) => setDesde(event.target.value)}
          />
        </div>

        <div className="flex flex-col gap-1">
          <Label htmlFor="libros-hasta">Hasta</Label>
          <Input
            id="libros-hasta"
            type="date"
            value={hasta}
            onChange={(event) => setHasta(event.target.value)}
          />
        </div>

        {tab === "mayor" && (
          <div className="flex min-w-64 flex-col gap-1">
            <Label htmlFor="libros-cuenta">Cuenta contable</Label>
            <Select
              id="libros-cuenta"
              value={cuentaId ?? ""}
              onChange={(event) =>
                setCuentaId(
                  event.target.value ? Number(event.target.value) : null,
                )
              }
            >
              <option value="">Seleccionar cuenta...</option>
              {cuentas.map((cuenta) => (
                <option key={cuenta.id} value={cuenta.id}>
                  {cuenta.codigo} — {cuenta.nombre}
                </option>
              ))}
            </Select>
          </div>
        )}
      </div>

      {tab === "diario" && (
        <div className="flex flex-col gap-4">
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
            <Card>
              <CardContent className="p-4">
                <div className="text-xs text-muted-foreground">Total Debe</div>
                <div className="font-mono text-xl font-semibold tabular-nums">
                  {formatCurrency(diarioQuery.data?.totalDebe ?? 0)}
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <div className="text-xs text-muted-foreground">Total Haber</div>
                <div className="font-mono text-xl font-semibold tabular-nums">
                  {formatCurrency(diarioQuery.data?.totalHaber ?? 0)}
                </div>
              </CardContent>
            </Card>
          </div>

          {diarioQuery.isLoading ? (
            <p className="text-sm text-muted-foreground">
              Cargando Libro Diario...
            </p>
          ) : (diarioQuery.data?.asientos.length ?? 0) === 0 ? (
            <p className="rounded-xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
              No hay asientos en el período seleccionado.
            </p>
          ) : (
            diarioQuery.data?.asientos.map((asiento) => (
              <Card key={asiento.id}>
                <CardHeader className="pb-2">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <CardTitle>
                      Asiento #{asiento.id} — {asiento.descripcion}
                    </CardTitle>
                    <span className="text-xs text-muted-foreground">
                      {formatDateTime(
                        asiento.fecha,
                        diarioQuery.data?.zonaHoraria,
                      )}{" "}
                      · {asiento.usuarioNombre}
                    </span>
                  </div>
                </CardHeader>
                <CardContent>
                  <table className="w-full text-left text-sm">
                    <thead>
                      <tr className="border-b border-border text-xs text-muted-foreground uppercase">
                        <th className="py-1.5">Cuenta</th>
                        <th className="py-1.5 text-right">Debe</th>
                        <th className="py-1.5 text-right">Haber</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-border">
                      {asiento.lineas.map((linea) => (
                        <tr key={linea.id}>
                          <td className="py-1.5">
                            <span className="mr-2 font-mono text-xs text-muted-foreground">
                              {linea.cuentaCodigo}
                            </span>
                            {linea.cuentaNombre}
                          </td>
                          <td className="py-1.5 text-right font-mono tabular-nums">
                            {linea.debe > 0 ? formatCurrency(linea.debe) : "—"}
                          </td>
                          <td className="py-1.5 text-right font-mono tabular-nums">
                            {linea.haber > 0 ? formatCurrency(linea.haber) : "—"}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </CardContent>
              </Card>
            ))
          )}
        </div>
      )}

      {tab === "mayor" && (
        <div className="flex flex-col gap-4">
          {!cuentaId ? (
            <p className="rounded-xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
              Seleccioná una cuenta contable para consultar el Libro Mayor.
            </p>
          ) : (
            <>
              <div className="grid grid-cols-1 gap-3 sm:grid-cols-4">
                <Card>
                  <CardContent className="p-4">
                    <div className="text-xs text-muted-foreground">
                      Saldo anterior
                    </div>
                    <div className="font-mono text-lg font-semibold tabular-nums">
                      {formatCurrency(mayorQuery.data?.saldoAnterior ?? 0)}
                    </div>
                  </CardContent>
                </Card>
                <Card>
                  <CardContent className="p-4">
                    <div className="text-xs text-muted-foreground">Debe</div>
                    <div className="font-mono text-lg font-semibold tabular-nums">
                      {formatCurrency(mayorQuery.data?.totalDebe ?? 0)}
                    </div>
                  </CardContent>
                </Card>
                <Card>
                  <CardContent className="p-4">
                    <div className="text-xs text-muted-foreground">Haber</div>
                    <div className="font-mono text-lg font-semibold tabular-nums">
                      {formatCurrency(mayorQuery.data?.totalHaber ?? 0)}
                    </div>
                  </CardContent>
                </Card>
                <Card>
                  <CardContent className="p-4">
                    <div className="text-xs text-muted-foreground">
                      Saldo final
                    </div>
                    <div className="font-mono text-lg font-semibold tabular-nums">
                      {formatCurrency(mayorQuery.data?.saldoFinal ?? 0)}
                    </div>
                  </CardContent>
                </Card>
              </div>

              <DataTable
                data={mayorQuery.data?.movimientos ?? []}
                columns={mayorColumns}
                getRowKey={(row) => `${row.asientoId}-${row.fecha}-${row.saldoAcumulado}`}
                loading={mayorQuery.isLoading}
                emptyMessage="Sin movimientos en el período."
              />
            </>
          )}
        </div>
      )}

      {tab === "balance" && (
        <div className="flex flex-col gap-4">
          <DataTable
            data={balanceQuery.data?.cuentas ?? []}
            columns={balanceColumns}
            getRowKey={(row) => row.cuentaContableId}
            loading={balanceQuery.isLoading}
            emptyMessage="Sin movimientos en el período."
          />

          {(balanceQuery.data?.cuentas.length ?? 0) > 0 && (
            <Card>
              <CardHeader>
                <CardTitle>Sumas Debe vs. Haber por cuenta</CardTitle>
              </CardHeader>
              <CardContent className="h-72">
                <ResponsiveContainer width="100%" height="100%">
                  <BarChart data={balanceQuery.data?.cuentas ?? []}>
                    <CartesianGrid strokeDasharray="3 3" />
                    <XAxis dataKey="codigo" fontSize={12} />
                    <YAxis fontSize={12} />
                    <Tooltip
                      formatter={(value) =>
                        formatCurrency(typeof value === "number" ? value : 0)
                      }
                    />
                    <Bar dataKey="sumaDebe" name="Debe" fill="var(--color-chart-2)" />
                    <Bar dataKey="sumaHaber" name="Haber" fill="var(--color-chart-4)" />
                  </BarChart>
                </ResponsiveContainer>
              </CardContent>
            </Card>
          )}
        </div>
      )}
    </section>
  );
};
