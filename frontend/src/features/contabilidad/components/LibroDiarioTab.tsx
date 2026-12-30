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
  type SortingState,
} from "@tanstack/react-table";
import {
  ArrowDown,
  ArrowUp,
  ArrowUpDown,
  ChevronDown,
  ChevronLeft,
  ChevronRight,
  Search,
} from "lucide-react";
import { Fragment, useMemo, useState } from "react";
import { StatCard } from "@/shared/components/StatCard";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Input, Select } from "@/shared/components/ui/input";
import { formatCurrency, formatDateTime } from "@/shared/utils/formatters";
import type {
  AsientoContableDetailResponse,
  LibroDiarioResponse,
} from "../types/contabilidad.types";

const diarioFeatures = tableFeatures({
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

interface AsientoRow extends AsientoContableDetailResponse {
  totalDebe: number;
  totalHaber: number;
}

const helper = createColumnHelper<typeof diarioFeatures, AsientoRow>();

const columns = helper.columns([
  helper.display({ id: "expand", header: "" }),
  helper.accessor("id", { header: "Asiento" }),
  helper.accessor("fecha", { header: "Fecha" }),
  helper.accessor("descripcion", { header: "Descripción" }),
  helper.accessor("usuarioNombre", { header: "Usuario" }),
  helper.accessor((row) => row.lineas.length, { id: "lineas", header: "Líneas" }),
  helper.accessor("totalDebe", { header: "Debe" }),
  helper.accessor("totalHaber", { header: "Haber" }),
]);

interface LibroDiarioTabProps {
  data?: LibroDiarioResponse;
  loading: boolean;
}

export const LibroDiarioTab = ({ data, loading }: LibroDiarioTabProps) => {
  const [search, setSearch] = useState("");
  const [sorting, setSorting] = useState<SortingState>([
    { id: "id", desc: true },
  ]);
  const [pageIndex, setPageIndex] = useState(0);
  const [pageSize, setPageSize] = useState(15);
  const [expandedIds, setExpandedIds] = useState<ReadonlySet<number>>(
    new Set(),
  );

  const filteredRows = useMemo<AsientoRow[]>(() => {
    const asientos = data?.asientos ?? [];
    const term = search.trim().toLowerCase();
    return asientos
      .filter((a) => {
        if (!term) return true;
        return (
          String(a.id).includes(term) ||
          a.descripcion.toLowerCase().includes(term) ||
          a.usuarioNombre.toLowerCase().includes(term) ||
          a.lineas.some(
            (l) =>
              l.cuentaCodigo.toLowerCase().includes(term) ||
              l.cuentaNombre.toLowerCase().includes(term),
          )
        );
      })
      .map((a) => ({
        ...a,
        totalDebe: a.lineas.reduce((sum, l) => sum + l.debe, 0),
        totalHaber: a.lineas.reduce((sum, l) => sum + l.haber, 0),
      }));
  }, [data, search]);

  const table = useTable({
    features: diarioFeatures,
    data: filteredRows,
    columns,
    getRowId: (row) => String(row.id),
    state: {
      sorting,
      pagination: { pageIndex, pageSize },
    },
    onSortingChange: setSorting,
    onPaginationChange: (updater) => {
      const current = { pageIndex, pageSize };
      const next = typeof updater === "function" ? updater(current) : updater;
      setPageIndex(next.pageIndex);
      setPageSize(next.pageSize);
    },
  });

  const rows = table.getRowModel().rows;
  const totalPages = Math.max(1, Math.ceil(filteredRows.length / pageSize));
  const safePage = Math.min(pageIndex, totalPages - 1);
  const totalDebe = data?.totalDebe ?? 0;
  const totalHaber = data?.totalHaber ?? 0;
  const balanceado = Math.abs(totalDebe - totalHaber) < 0.01;
  const allPageExpanded =
    rows.length > 0 && rows.every((r) => expandedIds.has(r.original.id));

  const toggleExpand = (id: number) => {
    setExpandedIds((prev) => {
      const next = new Set(prev);
      if (next.has(id)) {
        next.delete(id);
      } else {
        next.add(id);
      }
      return next;
    });
  };

  const toggleExpandPage = () => {
    setExpandedIds((prev) => {
      const next = new Set(prev);
      if (allPageExpanded) {
        for (const r of rows) next.delete(r.original.id);
      } else {
        for (const r of rows) next.add(r.original.id);
      }
      return next;
    });
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
        <StatCard label="Total Debe" value={formatCurrency(totalDebe)} />
        <StatCard label="Total Haber" value={formatCurrency(totalHaber)} />
        <StatCard
          label="Asientos en el período"
          value={
            <span className="flex items-center gap-2">
              {data?.asientos.length ?? 0}
              {(data?.asientos.length ?? 0) > 0 && (
                <Badge variant={balanceado ? "success" : "destructive"}>
                  {balanceado ? "Balanceado" : "Desbalanceado"}
                </Badge>
              )}
            </span>
          }
        />
      </div>

      <div className="flex flex-col overflow-hidden rounded-xl border border-border bg-card shadow-sm">
        <div className="flex flex-wrap items-center justify-between gap-2 border-b border-border bg-muted/20 px-4 py-2.5">
          <div className="relative min-w-60 flex-1 max-w-sm">
            <Search className="pointer-events-none absolute top-2.5 left-3 size-4 text-muted-foreground" />
            <Input
              value={search}
              onChange={(event) => {
                setSearch(event.target.value);
                setPageIndex(0);
              }}
              placeholder="Buscar por #asiento, descripción, usuario o cuenta..."
              className="pl-9"
              aria-label="Buscar asientos"
            />
          </div>
          <div className="flex items-center gap-2">
            {rows.length > 0 && (
              <Button
                type="button"
                variant="outline"
                size="xs"
                onClick={toggleExpandPage}
              >
                {allPageExpanded ? "Colapsar página" : "Expandir página"}
              </Button>
            )}
            <Select
              value={String(pageSize)}
              onChange={(event) => {
                setPageSize(Number(event.target.value));
                setPageIndex(0);
              }}
              className="h-8 w-24 text-xs"
              aria-label="Asientos por página"
            >
              {[10, 15, 30, 50].map((size) => (
                <option key={size} value={size}>
                  {size} / pág
                </option>
              ))}
            </Select>
          </div>
        </div>

        <div className="overflow-x-auto">
          <table className="w-full border-collapse text-left text-sm">
            <thead>
              {table.getHeaderGroups().map((group) => (
                <tr key={group.id} className="border-b border-border bg-muted/50">
                  {group.headers.map((header) => {
                    const isNumeric =
                      header.id === "lineas" ||
                      header.id === "totalDebe" ||
                      header.id === "totalHaber";
                    const canSort = header.id !== "expand";
                    const sortDir = header.column.getIsSorted();
                    return (
                      <th
                        key={header.id}
                        className={
                          header.id === "expand"
                            ? "w-10 px-3 py-2.5"
                            : `px-4 py-2.5 text-xs font-medium tracking-wide text-muted-foreground uppercase ${isNumeric ? "text-right" : ""}`
                        }
                      >
                        {canSort ? (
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
                        ) : null}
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
                    Cargando Libro Diario...
                  </td>
                </tr>
              ) : rows.length === 0 ? (
                <tr>
                  <td
                    colSpan={columns.length}
                    className="px-4 py-8 text-center text-muted-foreground"
                  >
                    No hay asientos en el período seleccionado.
                  </td>
                </tr>
              ) : (
                rows.map((row) => {
                  const asiento = row.original;
                  const isExpanded = expandedIds.has(asiento.id);
                  return (
                    <Fragment key={row.id}>
                      <tr
                        onClick={() => toggleExpand(asiento.id)}
                        className="cursor-pointer transition-colors hover:bg-muted/30"
                      >
                        <td className="px-3 py-2.5 text-muted-foreground">
                          <button
                            type="button"
                            aria-label={
                              isExpanded
                                ? `Colapsar asiento ${asiento.id}`
                                : `Expandir asiento ${asiento.id}`
                            }
                            aria-expanded={isExpanded}
                            onClick={(event) => {
                              event.stopPropagation();
                              toggleExpand(asiento.id);
                            }}
                            className="flex size-6 items-center justify-center rounded hover:bg-muted"
                          >
                            {isExpanded ? (
                              <ChevronDown className="size-4" />
                            ) : (
                              <ChevronRight className="size-4" />
                            )}
                          </button>
                        </td>
                        <td className="px-4 py-2.5 font-mono text-xs font-medium">
                          #{asiento.id}
                        </td>
                        <td className="px-4 py-2.5 text-xs whitespace-nowrap text-muted-foreground">
                          {formatDateTime(asiento.fecha, data?.zonaHoraria)}
                        </td>
                        <td className="max-w-md truncate px-4 py-2.5 font-medium">
                          {asiento.descripcion}
                        </td>
                        <td className="px-4 py-2.5 text-xs text-muted-foreground">
                          {asiento.usuarioNombre}
                        </td>
                        <td className="px-4 py-2.5 text-right font-mono text-xs text-muted-foreground">
                          {asiento.lineas.length}
                        </td>
                        <td className="px-4 py-2.5 text-right font-mono tabular-nums">
                          {formatCurrency(asiento.totalDebe)}
                        </td>
                        <td className="px-4 py-2.5 text-right font-mono tabular-nums">
                          {formatCurrency(asiento.totalHaber)}
                        </td>
                      </tr>
                      {isExpanded && (
                        <tr className="bg-muted/20">
                          <td colSpan={columns.length} className="px-8 py-3">
                            <table className="w-full text-left text-xs">
                              <thead>
                                <tr className="border-b border-border text-muted-foreground uppercase">
                                  <th className="py-1">Cuenta</th>
                                  <th className="py-1 text-right">Debe</th>
                                  <th className="py-1 text-right">Haber</th>
                                </tr>
                              </thead>
                              <tbody className="divide-y divide-border/60">
                                {asiento.lineas.map((linea) => (
                                  <tr key={linea.id}>
                                    <td className="py-1.5">
                                      <span className="mr-2 font-mono text-muted-foreground">
                                        {linea.cuentaCodigo}
                                      </span>
                                      {linea.cuentaNombre}
                                    </td>
                                    <td className="py-1.5 text-right font-mono tabular-nums">
                                      {linea.debe > 0
                                        ? formatCurrency(linea.debe)
                                        : "—"}
                                    </td>
                                    <td className="py-1.5 text-right font-mono tabular-nums">
                                      {linea.haber > 0
                                        ? formatCurrency(linea.haber)
                                        : "—"}
                                    </td>
                                  </tr>
                                ))}
                              </tbody>
                            </table>
                          </td>
                        </tr>
                      )}
                    </Fragment>
                  );
                })
              )}
            </tbody>
          </table>
        </div>

        {totalPages > 1 && (
          <div className="flex items-center justify-between border-t border-border bg-muted/20 px-4 py-2.5 text-xs text-muted-foreground">
            <span>
              Página {safePage + 1} de {totalPages} ({filteredRows.length}{" "}
              asientos)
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
    </div>
  );
};
