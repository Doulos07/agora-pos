import { Download, FileCheck2, Upload } from "lucide-react";
import { useState } from "react";
import { toast } from "sonner";
import { toastApiError } from "@/shared/api/apiError";
import { PageHeader } from "@/shared/components/PageHeader";
import { Badge } from "@/shared/components/ui/badge";
import { Button } from "@/shared/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/shared/components/ui/card";
import { Input, Label } from "@/shared/components/ui/input";
import { catalogoApi } from "../api/catalogoApi";
import { useImportarExcelMutation } from "../hooks/useCatalogo";
import type { ImportacionExcelResponse } from "../types/catalogo.types";

export const ProductosExcelPage = () => {
  const [archivo, setArchivo] = useState<File | null>(null);
  const [resultado, setResultado] = useState<ImportacionExcelResponse | null>(
    null,
  );
  const [exportando, setExportando] = useState(false);

  const importarMutation = useImportarExcelMutation();

  const handleExportar = async () => {
    setExportando(true);
    try {
      const blob = await catalogoApi.exportarExcel({});
      const url = URL.createObjectURL(blob);
      const anchor = document.createElement("a");
      anchor.href = url;
      anchor.download = "productos.xlsx";
      anchor.click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
      toast.success("Planilla productos.xlsx descargada");
    } catch (error) {
      toastApiError(error, "No se pudo exportar el archivo Excel.");
    } finally {
      setExportando(false);
    }
  };

  const handleImportar = (soloValidar: boolean) => {
    if (!archivo) {
      toast.error("Seleccioná un archivo .xlsx primero.");
      return;
    }

    importarMutation.mutate(
      { archivo, soloValidar },
      {
        onSuccess: (res) => {
          setResultado(res);
          if (!res.valido) {
            toast.error(
              `El archivo tiene ${res.errores.length} error(es). No se aplicaron cambios.`,
            );
          } else if (soloValidar) {
            toast.success("Validación exitosa: el archivo está listo para importar.");
          } else {
            toast.success("Importación aplicada correctamente.");
          }
        },
        onError: (error) => toastApiError(error),
      },
    );
  };

  return (
    <section className="mx-auto flex w-full max-w-4xl flex-col gap-5">
      <PageHeader
        title="Importación y exportación Excel"
        description="Validá o importá masivamente el catálogo de productos desde un archivo .xlsx."
        actions={
          <Button
            variant="outline"
            disabled={exportando}
            onClick={handleExportar}
          >
            <Download />
            {exportando ? "Exportando..." : "Descargar productos.xlsx"}
          </Button>
        }
      />

      <Card>
        <CardHeader>
          <CardTitle>Subir planilla (.xlsx)</CardTitle>
          <CardDescription>
            Usá primero &quot;Solo validar&quot; para revisar altas, cambios de precio y ajustes de stock sin modificar la base de datos.
          </CardDescription>
        </CardHeader>
        <CardContent className="flex flex-col gap-4">
          <div className="flex flex-col gap-1.5">
            <Label htmlFor="excel-file">Archivo Excel</Label>
            <Input
              id="excel-file"
              type="file"
              accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
              onChange={(event) => {
                setArchivo(event.target.files?.[0] ?? null);
                setResultado(null);
              }}
            />
          </div>

          <div className="flex flex-wrap gap-2">
            <Button
              type="button"
              variant="outline"
              disabled={!archivo || importarMutation.isPending}
              onClick={() => handleImportar(true)}
            >
              <FileCheck2 />
              Solo validar
            </Button>
            <Button
              type="button"
              disabled={!archivo || importarMutation.isPending}
              onClick={() => handleImportar(false)}
            >
              <Upload />
              Importar y aplicar
            </Button>
          </div>
        </CardContent>
      </Card>

      {resultado && (
        <Card>
          <CardHeader>
            <div className="flex items-center gap-2">
              <CardTitle>Resultado de {resultado.soloValidar ? "validación" : "importación"}</CardTitle>
              <Badge variant={resultado.valido ? "success" : "destructive"}>
                {resultado.valido ? "Válido" : "Con errores"}
              </Badge>
            </div>
          </CardHeader>
          <CardContent className="flex flex-col gap-4">
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              <div className="rounded-lg border border-border p-3">
                <div className="text-xs text-muted-foreground">A crear</div>
                <div className="font-mono text-lg font-semibold">
                  {resultado.productosACrear}
                </div>
              </div>
              <div className="rounded-lg border border-border p-3">
                <div className="text-xs text-muted-foreground">A actualizar</div>
                <div className="font-mono text-lg font-semibold">
                  {resultado.productosAActualizar}
                </div>
              </div>
              <div className="rounded-lg border border-border p-3">
                <div className="text-xs text-muted-foreground">Cambios precio</div>
                <div className="font-mono text-lg font-semibold">
                  {resultado.cambiosPrecio}
                </div>
              </div>
              <div className="rounded-lg border border-border p-3">
                <div className="text-xs text-muted-foreground">Ajustes stock</div>
                <div className="font-mono text-lg font-semibold">
                  {resultado.ajustesStock}
                </div>
              </div>
            </div>

            {resultado.errores.length > 0 && (
              <div className="overflow-x-auto rounded-lg border border-destructive/40">
                <table className="w-full text-left text-xs">
                  <thead>
                    <tr className="border-b border-destructive/30 bg-destructive/10 text-destructive uppercase">
                      <th className="px-3 py-2">Fila</th>
                      <th className="px-3 py-2">Columna</th>
                      <th className="px-3 py-2">Motivo</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-border">
                    {resultado.errores.map((err, index) => (
                      <tr key={`${err.fila}-${err.columna}-${index}`}>
                        <td className="px-3 py-2 font-mono">{err.fila}</td>
                        <td className="px-3 py-2 font-mono">{err.columna}</td>
                        <td className="px-3 py-2">{err.mensaje}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </CardContent>
        </Card>
      )}
    </section>
  );
};
