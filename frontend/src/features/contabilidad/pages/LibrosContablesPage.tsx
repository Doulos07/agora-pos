import { useState } from "react";
import { FilterBar } from "@/shared/components/FilterBar";
import { FormField } from "@/shared/components/FormField";
import { PageHeader } from "@/shared/components/PageHeader";
import { Button } from "@/shared/components/ui/button";
import { Input, Select } from "@/shared/components/ui/input";
import { BalanceSumasSaldosTab } from "../components/BalanceSumasSaldosTab";
import { LibroDiarioTab } from "../components/LibroDiarioTab";
import { LibroMayorTab } from "../components/LibroMayorTab";
import {
  useCuentasContableQuery,
  useLibroDiarioQuery,
  useLibroMayorQuery,
  useSumasSaldosQuery,
} from "../hooks/useContabilidad";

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

  return (
    <section className="flex flex-col gap-5">
      <PageHeader
        title="Libros contables y balance"
        description="Libro Diario, Libro Mayor por cuenta y Balance de Sumas y Saldos."
      />

      <FilterBar>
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

        <FormField htmlFor="libros-desde" label="Desde">
          <Input
            id="libros-desde"
            type="date"
            value={desde}
            onChange={(event) => setDesde(event.target.value)}
          />
        </FormField>

        <FormField htmlFor="libros-hasta" label="Hasta">
          <Input
            id="libros-hasta"
            type="date"
            value={hasta}
            onChange={(event) => setHasta(event.target.value)}
          />
        </FormField>

        {tab === "mayor" && (
          <FormField
            htmlFor="libros-cuenta"
            label="Cuenta contable"
            className="min-w-64"
          >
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
          </FormField>
        )}
      </FilterBar>

      {tab === "diario" && (
        <LibroDiarioTab
          data={diarioQuery.data}
          loading={diarioQuery.isLoading}
        />
      )}
      {tab === "mayor" && (
        <LibroMayorTab
          cuentaId={cuentaId}
          data={mayorQuery.data}
          loading={mayorQuery.isLoading}
        />
      )}
      {tab === "balance" && (
        <BalanceSumasSaldosTab
          data={balanceQuery.data}
          loading={balanceQuery.isLoading}
        />
      )}
    </section>
  );
};
