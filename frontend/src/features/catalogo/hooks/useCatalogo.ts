import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { catalogoApi } from "../api/catalogoApi";
import type {
  ActualizarProductoRequest,
  CambiarPreciosRequest,
  CategoriaRequest,
  CrearProductoRequest,
  CrearPromocionRequest,
  ProductoCodigoRequest,
  ProductoFiltros,
  RubroRequest,
} from "../types/catalogo.types";

export const catalogoKeys = {
  categorias: (soloActivas = false) => ["categorias", { soloActivas }] as const,
  rubros: (soloActivos = false) => ["rubros", { soloActivos }] as const,
  productos: ["productos"] as const,
  productosList: (filtros: ProductoFiltros = {}) =>
    ["productos", "list", filtros] as const,
  reposicion: () => ["productos", "reposicion"] as const,
  codigos: (productoId: number) => ["productos", productoId, "codigos"] as const,
  historialPrecios: (productoId: number) =>
    ["productos", productoId, "historial-precios"] as const,
  promociones: (soloVigentes = false) =>
    ["promociones", { soloVigentes }] as const,
};

export const useCategoriasQuery = (soloActivas = false) =>
  useQuery({
    queryKey: catalogoKeys.categorias(soloActivas),
    queryFn: () => catalogoApi.listarCategorias(soloActivas),
  });

export const useRubrosQuery = (soloActivos = false) =>
  useQuery({
    queryKey: catalogoKeys.rubros(soloActivos),
    queryFn: () => catalogoApi.listarRubros(soloActivos),
  });

export const useProductosQuery = (filtros: ProductoFiltros = {}) =>
  useQuery({
    queryKey: catalogoKeys.productosList(filtros),
    queryFn: () => catalogoApi.buscarProductos(filtros),
  });

export const useReposicionQuery = (options?: { enabled?: boolean }) =>
  useQuery({
    queryKey: catalogoKeys.reposicion(),
    queryFn: catalogoApi.listarReposicion,
    enabled: options?.enabled ?? true,
  });

export const useCodigosProductoQuery = (productoId: number | null) =>
  useQuery({
    queryKey: catalogoKeys.codigos(productoId ?? 0),
    queryFn: () => catalogoApi.listarCodigos(productoId ?? 0),
    enabled: Boolean(productoId),
  });

export const useHistorialPreciosQuery = (productoId: number | null) =>
  useQuery({
    queryKey: catalogoKeys.historialPrecios(productoId ?? 0),
    queryFn: () => catalogoApi.listarHistorialPrecios(productoId ?? 0),
    enabled: Boolean(productoId),
  });

export const usePromocionesQuery = (
  soloVigentes = false,
  options?: { enabled?: boolean },
) =>
  useQuery({
    queryKey: catalogoKeys.promociones(soloVigentes),
    queryFn: () => catalogoApi.listarPromociones(soloVigentes),
    enabled: options?.enabled ?? true,
  });

export const useCrearCategoriaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CategoriaRequest) =>
      catalogoApi.crearCategoria(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["categorias"] }),
  });
};

export const useEditarCategoriaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: number; payload: CategoriaRequest }) =>
      catalogoApi.editarCategoria(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["categorias"] }),
  });
};

export const useToggleCategoriaMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar
        ? catalogoApi.activarCategoria(id)
        : catalogoApi.desactivarCategoria(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["categorias"] }),
  });
};

export const useCrearRubroMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: RubroRequest) => catalogoApi.crearRubro(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["rubros"] }),
  });
};

export const useEditarRubroMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, payload }: { id: number; payload: RubroRequest }) =>
      catalogoApi.editarRubro(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["rubros"] }),
  });
};

export const useToggleRubroMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar ? catalogoApi.activarRubro(id) : catalogoApi.desactivarRubro(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["rubros"] }),
  });
};

export const useCrearProductoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearProductoRequest) =>
      catalogoApi.crearProducto(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: catalogoKeys.productos }),
  });
};

export const useEditarProductoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: ActualizarProductoRequest;
    }) => catalogoApi.editarProducto(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: catalogoKeys.productos }),
  });
};

export const useCambiarPreciosMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: CambiarPreciosRequest;
    }) => catalogoApi.cambiarPrecios(id, payload),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: catalogoKeys.productos });
      qc.invalidateQueries({
        queryKey: catalogoKeys.historialPrecios(variables.id),
      });
    },
  });
};

export const useToggleProductoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar
        ? catalogoApi.activarProducto(id)
        : catalogoApi.desactivarProducto(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: catalogoKeys.productos }),
  });
};

export const useAgregarCodigoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: ProductoCodigoRequest;
    }) => catalogoApi.agregarCodigo(id, payload),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: catalogoKeys.codigos(variables.id) });
    },
  });
};

export const useEliminarCodigoMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, codigoId }: { id: number; codigoId: number }) =>
      catalogoApi.eliminarCodigo(id, codigoId),
    onSuccess: (_data, variables) => {
      qc.invalidateQueries({ queryKey: catalogoKeys.codigos(variables.id) });
    },
  });
};

export const useImportarExcelMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      archivo,
      soloValidar,
    }: {
      archivo: File;
      soloValidar: boolean;
    }) => catalogoApi.importarExcel(archivo, soloValidar),
    onSuccess: (res) => {
      if (res.valido && !res.soloValidar) {
        qc.invalidateQueries({ queryKey: catalogoKeys.productos });
      }
    },
  });
};

export const useCrearPromocionMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: (payload: CrearPromocionRequest) =>
      catalogoApi.crearPromocion(payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["promociones"] }),
  });
};

export const useEditarPromocionMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({
      id,
      payload,
    }: {
      id: number;
      payload: CrearPromocionRequest;
    }) => catalogoApi.editarPromocion(id, payload),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["promociones"] }),
  });
};

export const useTogglePromocionMutation = () => {
  const qc = useQueryClient();
  return useMutation({
    mutationFn: ({ id, activar }: { id: number; activar: boolean }) =>
      activar
        ? catalogoApi.activarPromocion(id)
        : catalogoApi.desactivarPromocion(id),
    onSuccess: () => qc.invalidateQueries({ queryKey: ["promociones"] }),
  });
};
