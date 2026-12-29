import { RefreshCw } from "lucide-react";
import { toast } from "sonner";
import { toastApiError } from "@/shared/api/apiError";
import { DataTable, type ColumnDef } from "@/shared/components/DataTable";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Card, CardContent } from "@/shared/components/ui/card";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import {
  useEjecutarReconciliacionMutation,
  useUltimaReconciliacionQuery,
} from "../hooks/useContabilidad";
import type { DiscrepanciaCache } from "../types/contabilidad.types";

export const ReconciliacionPage = () => {
  const { data: reporte, isLoading } = useUltimaReconciliacionQuery();
  const ejecutarMutation = useEjecutarReconciliacionMutation();

  const handleEjecutar = () => {
    ejecutarMutation.mutate(undefined, {
      onSuccess: (next) => {
        if (next.consistente) {
          toast.success("Reconciliación completada sin discrepancias");
        } else {
          toast.warning(
            `Se detectaron ${next.totalDiscrepancias} discrepancia(s)`,
          );
        }
      },
      onError: (error) => toastApiError(error),
    });
  };

  const columns: readonly ColumnDef<DiscrepanciaCache>[] = [
    {
      key: "tipo",
      header: "Caché",
      cell: (row) => <Badge variant="outline">{row.tipo}</Badge>,
    },
    {
      key: "entidadId",
      header: "ID",
      cell: (row) => <span className="font-mono text-xs">#{row.entidadId}</span>,
    },
    {
      key: "descripcion",
      header: "Descripción",
      cell: (row) => row.descripcion,
    },
    {
      key: "cache",
      header: "Valor en caché",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.valorCache),
    },
    {
      key: "calculado",
      header: "Calculado",
      headerClassName: "text-right",
      className: "text-right font-mono tabular-nums",
      cell: (row) => formatCurrency(row.valorCalculado),
    },
    {
      key: "diferencia",
      header: "Diferencia",
      headerClassName: "text-right",
      className: "text-right font-mono font-semibold text-destructive tabular-nums",
      cell: (row) => formatCurrency(row.diferencia),
    },
  ];

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Reconciliación de cachés"
        description="Control de integridad (RN-CON-10) entre saldos cacheados y movimientos contables/stock (solo SUPERADMIN)."
        actions={
          <Button
            disabled={ejecutarMutation.isPending}
            onClick={handleEjecutar}
          >
            <RefreshCw />
            {ejecutarMutation.isPending
              ? "Ejecutando..."
              : "Ejecutar reconciliación"}
          </Button>
        }
      />

      {isLoading ? (
        <p className="text-sm text-muted-foreground">Cargando último reporte...</p>
      ) : !reporte ? (
        <Card>
          <CardContent className="p-6 text-center text-sm text-muted-foreground">
            Todavía no hay reportes de reconciliación registrados. Ejecutá uno
            para verificar los saldos.
          </CardContent>
        </Card>
      ) : (
        <>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            <Card>
              <CardContent className="p-4">
                <div className="text-xs text-muted-foreground">Estado</div>
                <div className="mt-1">
                  <Badge variant={reporte.consistente ? "success" : "destructive"}>
                    {reporte.consistente ? "Consistente" : "Con discrepancias"}
                  </Badge>
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <div className="text-xs text-muted-foreground">
                  Discrepancias
                </div>
                <div className="font-mono text-xl font-semibold tabular-nums">
                  {reporte.totalDiscrepancias}
                </div>
              </CardContent>
            </Card>
            <Card>
              <CardContent className="p-4">
                <div className="text-xs text-muted-foreground">
                  Última ejecución
                </div>
                <div className="text-sm font-medium">
                  {formatDateTime(reporte.ejecutadoEn)}
                </div>
              </CardContent>
            </Card>
          </div>

          <DataTable
            data={reporte.discrepancias}
            columns={columns}
            getRowKey={(row) => `${row.tipo}-${row.entidadId}`}
            emptyMessage="No se detectaron discrepancias entre los cachés y sus movimientos."
          />
        </>
      )}
    </section>
  );
};
