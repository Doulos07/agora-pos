import { StatCard } from "@/shared/components/StatCard";
import { Card, CardContent, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import type { LibroDiarioResponse } from "../types/contabilidad.types";

interface LibroDiarioTabProps {
  data?: LibroDiarioResponse;
  loading: boolean;
}

export const LibroDiarioTab = ({ data, loading }: LibroDiarioTabProps) => (
  <div className="flex flex-col gap-4">
    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
      <StatCard label="Total Debe" value={formatCurrency(data?.totalDebe ?? 0)} />
      <StatCard label="Total Haber" value={formatCurrency(data?.totalHaber ?? 0)} />
    </div>

    {loading ? (
      <p className="text-sm text-muted-foreground">Cargando Libro Diario...</p>
    ) : (data?.asientos.length ?? 0) === 0 ? (
      <p className="rounded-xl border border-border bg-card p-6 text-center text-sm text-muted-foreground">
        No hay asientos en el período seleccionado.
      </p>
    ) : (
      data?.asientos.map((asiento) => (
        <Card key={asiento.id}>
          <CardHeader className="pb-2">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <CardTitle>
                Asiento #{asiento.id} — {asiento.descripcion}
              </CardTitle>
              <span className="text-xs text-muted-foreground">
                {formatDateTime(asiento.fecha, data.zonaHoraria)} ·{" "}
                {asiento.usuarioNombre}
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
);
