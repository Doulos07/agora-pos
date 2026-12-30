import {
  createColumnHelper,
  createPaginatedRowModel,
  createSortedRowModel,
  rowPaginationFeature,
  rowSortingFeature,
  sortFn_alphanumeric,
  sortFn_basic,
  sortFn_datetime,
  sortFn_text,
  tableFeatures,
  useTable,
  type RowData,
  type SortingState,
} from "@tanstack/react-table";
import {
  ArrowDown,
  ArrowUp,
  ArrowUpDown,
  ChevronLeft,
  ChevronRight,
  Search,
} from "lucide-react";
import { useMemo, useState, type ReactNode } from "react";
import { cn } from "cn";
import { Button } from "@/shared/components/ui/button";
import { Input } from "@/shared/components/ui/input";
import type { PageResponse } from "@/shared/types/api.types";

const dataTableFeatures = tableFeatures({
  rowSortingFeature,
  rowPaginationFeature,
  sortedRowModel: createSortedRowModel(),
  paginatedRowModel: createPaginatedRowModel(),
  sortFns: {
    alphanumeric: sortFn_alphanumeric,
    text: sortFn_text,
    basic: sortFn_basic,
    datetime: sortFn_datetime,
  },
});

export interface ColumnDef<T extends RowData> {
  key: string;
  header: string;
  className?: string;
  headerClassName?: string;
  /** Habilita ordenamiento por clic en el encabezado usando este valor. */
  sortValue?: (row: T) => string | number | boolean | null | undefined;
  cell: (row: T) => ReactNode;
}

interface DataTableProps<T extends RowData> {
  data: readonly T[];
  columns: readonly ColumnDef<T>[];
  getRowKey: (row: T) => string | number;
  loading?: boolean;
  emptyMessage?: string;
  /** Paginación controlada por el servidor (desactiva paginación local). */
  pagination?: Pick<
    PageResponse<T>,
    "number" | "totalPages" | "totalElements" | "first" | "last"
  >;
  onPageChange?: (nextPage: number) => void;
  /** Tamaño de página local cuando no hay paginación del servidor (0 desactiva). */
  pageSize?: number;
  /** Muestra buscador local sobre el texto provisto por `searchText`. */
  searchPlaceholder?: string;
  searchText?: (row: T) => string;
  rowClassName?: (row: T) => string | undefined;
}

interface ColumnMeta {
  className?: string;
  headerClassName?: string;
  sortable: boolean;
}

export const DataTable = <T extends RowData>({
  data,
  columns,
  getRowKey,
  loading = false,
  emptyMessage = "No hay registros para mostrar.",
  pagination,
  onPageChange,
  pageSize = 15,
  searchPlaceholder,
  searchText,
  rowClassName,
}: DataTableProps<T>) => {
  const isServerPaginated = Boolean(pagination && onPageChange);
  const useClientPagination = !isServerPaginated && pageSize > 0;

  const [sorting, setSorting] = useState<SortingState>([]);
  const [searchTerm, setSearchTerm] = useState("");
  const [pageIndex, setPageIndex] = useState(0);

  // Filtrado local controlado antes de pasar al modelo de TanStack Table
  const visibleData = useMemo(() => {
    const mutable = [...data];
    if (!searchText) return mutable;
    const term = searchTerm.trim().toLowerCase();
    if (!term) return mutable;
    return mutable.filter((row) => searchText(row).toLowerCase().includes(term));
  }, [data, searchTerm, searchText]);

  const tanStackColumns = useMemo(() => {
    const helper = createColumnHelper<typeof dataTableFeatures, T>();
    return helper.columns(
      columns.map((col) => {
        const meta: ColumnMeta = {
          className: col.className,
          headerClassName: col.headerClassName,
          sortable: Boolean(col.sortValue),
        };
        if (col.sortValue) {
          const getSortValue = col.sortValue;
          return helper.accessor((row) => getSortValue(row) ?? "", {
            id: col.key,
            header: col.header,
            enableSorting: true,
            meta,
            cell: (info) => col.cell(info.row.original),
          });
        }
        return helper.display({
          id: col.key,
          header: col.header,
          enableSorting: false,
          meta,
          cell: (info) => col.cell(info.row.original),
        });
      }),
    );
  }, [columns]);

  const effectivePageSize = useClientPagination
    ? pageSize
    : Math.max(visibleData.length, 1);
  const totalClientPages = useClientPagination
    ? Math.max(1, Math.ceil(visibleData.length / effectivePageSize))
    : 1;
  const safeClientPage = Math.min(pageIndex, totalClientPages - 1);

  const table = useTable({
    features: dataTableFeatures,
    data: visibleData,
    columns: tanStackColumns,
    getRowId: (row) => String(getRowKey(row)),
    manualPagination: !useClientPagination,
    state: {
      sorting,
      pagination: {
        pageIndex: useClientPagination ? safeClientPage : 0,
        pageSize: effectivePageSize,
      },
    },
    onSortingChange: setSorting,
    onPaginationChange: (updater) => {
      if (!useClientPagination) return;
      const current = {
        pageIndex: safeClientPage,
        pageSize: effectivePageSize,
      };
      const next = typeof updater === "function" ? updater(current) : updater;
      setPageIndex(next.pageIndex);
    },
  });

  const rows = table.getRowModel().rows;

  return (
    <div className="flex flex-col overflow-hidden rounded-xl border border-border bg-card shadow-sm">
      {searchText && (
        <div className="border-b border-border bg-muted/20 px-4 py-2.5">
          <div className="relative max-w-sm">
            <Search className="pointer-events-none absolute top-2.5 left-3 size-4 text-muted-foreground" />
            <Input
              value={searchTerm}
              onChange={(event) => {
                setSearchTerm(event.target.value);
                setPageIndex(0);
              }}
              placeholder={searchPlaceholder ?? "Filtrar registros..."}
              className="pl-9"
              aria-label={searchPlaceholder ?? "Filtrar registros"}
            />
          </div>
        </div>
      )}

      <div className="overflow-x-auto">
        <table className="w-full border-collapse text-left text-sm">
          <thead>
            {table.getHeaderGroups().map((group) => (
              <tr key={group.id} className="border-b border-border bg-muted/50">
                {group.headers.map((header) => {
                  const meta = header.column.columnDef.meta as
                    | ColumnMeta
                    | undefined;
                  const sortDir = header.column.getIsSorted();
                  return (
                    <th
                      key={header.id}
                      aria-sort={
                        meta?.sortable
                          ? sortDir === "asc"
                            ? "ascending"
                            : sortDir === "desc"
                              ? "descending"
                              : "none"
                          : undefined
                      }
                      className={cn(
                        "px-4 py-2.5 text-xs font-medium tracking-wide text-muted-foreground uppercase",
                        meta?.headerClassName,
                      )}
                    >
                      {header.isPlaceholder ? null : meta?.sortable ? (
                        <button
                          type="button"
                          onClick={header.column.getToggleSortingHandler()}
                          className="inline-flex items-center gap-1 hover:text-foreground"
                        >
                          <table.FlexRender header={header} />
                          {sortDir === "asc" ? (
                            <ArrowUp className="size-3.5" />
                          ) : sortDir === "desc" ? (
                            <ArrowDown className="size-3.5" />
                          ) : (
                            <ArrowUpDown className="size-3.5 opacity-40" />
                          )}
                        </button>
                      ) : (
                        <table.FlexRender header={header} />
                      )}
                    </th>
                  );
                })}
              </tr>
            ))}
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
            ) : rows.length === 0 ? (
              <tr>
                <td
                  colSpan={columns.length}
                  className="px-4 py-8 text-center text-muted-foreground"
                >
                  {emptyMessage}
                </td>
              </tr>
            ) : (
              rows.map((row) => (
                <tr
                  key={row.id}
                  className={cn(
                    "transition-colors hover:bg-muted/30",
                    rowClassName?.(row.original),
                  )}
                >
                  {row.getAllCells().map((cell) => {
                    const meta = cell.column.columnDef.meta as
                      | ColumnMeta
                      | undefined;
                    return (
                      <td
                        key={cell.id}
                        className={cn("px-4 py-2.5 align-middle", meta?.className)}
                      >
                        <table.FlexRender cell={cell} />
                      </td>
                    );
                  })}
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

      {useClientPagination && totalClientPages > 1 && (
        <div className="flex items-center justify-between border-t border-border bg-muted/20 px-4 py-2.5 text-xs text-muted-foreground">
          <span>
            Página {safeClientPage + 1} de {totalClientPages} (
            {visibleData.length} registros)
          </span>
          <div className="flex items-center gap-1.5">
            <Button
              type="button"
              variant="outline"
              size="xs"
              disabled={!table.getCanPreviousPage() || loading}
              onClick={() => table.previousPage()}
            >
              <ChevronLeft />
              Anterior
            </Button>
            <Button
              type="button"
              variant="outline"
              size="xs"
              disabled={!table.getCanNextPage() || loading}
              onClick={() => table.nextPage()}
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
