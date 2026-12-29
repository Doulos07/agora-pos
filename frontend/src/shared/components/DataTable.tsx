import { ChevronLeft, ChevronRight } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "cn";
import { Button } from "@/shared/components/ui/button";
import type { PageResponse } from "@/shared/types/api.types";

export interface ColumnDef<T> {
  key: string;
  header: string;
  className?: string;
  headerClassName?: string;
  cell: (row: T) => ReactNode;
}

interface DataTableProps<T> {
  data: readonly T[];
  columns: readonly ColumnDef<T>[];
  getRowKey: (row: T) => string | number;
  loading?: boolean;
  emptyMessage?: string;
  pagination?: Pick<
    PageResponse<T>,
    "number" | "totalPages" | "totalElements" | "first" | "last"
  >;
  onPageChange?: (nextPage: number) => void;
  rowClassName?: (row: T) => string | undefined;
}

export const DataTable = <T,>({
  data,
  columns,
  getRowKey,
  loading = false,
  emptyMessage = "No hay registros para mostrar.",
  pagination,
  onPageChange,
  rowClassName,
}: DataTableProps<T>) => {
  return (
    <div className="flex flex-col overflow-hidden rounded-xl border border-border bg-card shadow-sm">
      <div className="overflow-x-auto">
        <table className="w-full border-collapse text-left text-sm">
          <thead>
            <tr className="border-b border-border bg-muted/50">
              {columns.map((column) => (
                <th
                  key={column.key}
                  className={cn(
                    "px-4 py-2.5 text-xs font-medium tracking-wide text-muted-foreground uppercase",
                    column.headerClassName,
                  )}
                >
                  {column.header}
                </th>
              ))}
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {loading ? (
              <tr>
                <td
                  colSpan={columns.length}
                  className="px-4 py-8 text-center text-muted-foreground"
                >
                  Cargando datos...
                </td>
              </tr>
            ) : data.length === 0 ? (
              <tr>
                <td
                  colSpan={columns.length}
                  className="px-4 py-8 text-center text-muted-foreground"
                >
                  {emptyMessage}
                </td>
              </tr>
            ) : (
              data.map((row) => (
                <tr
                  key={getRowKey(row)}
                  className={cn(
                    "transition-colors hover:bg-muted/30",
                    rowClassName?.(row),
                  )}
                >
                  {columns.map((column) => (
                    <td
                      key={column.key}
                      className={cn("px-4 py-2.5 align-middle", column.className)}
                    >
                      {column.cell(row)}
                    </td>
                  ))}
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {pagination && onPageChange && pagination.totalPages > 0 && (
        <div className="flex items-center justify-between border-t border-border bg-muted/20 px-4 py-2.5 text-xs text-muted-foreground">
          <span>
            Página {pagination.number + 1} de {pagination.totalPages} (
            {pagination.totalElements} registros)
          </span>
          <div className="flex items-center gap-1.5">
            <Button
              type="button"
              variant="outline"
              size="xs"
              disabled={pagination.first || loading}
              onClick={() => onPageChange(pagination.number - 1)}
            >
              <ChevronLeft />
              Anterior
            </Button>
            <Button
              type="button"
              variant="outline"
              size="xs"
              disabled={pagination.last || loading}
              onClick={() => onPageChange(pagination.number + 1)}
            >
              Siguiente
              <ChevronRight />
            </Button>
          </div>
        </div>
      )}
    </div>
  );
};
