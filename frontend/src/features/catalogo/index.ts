export { catalogoApi } from "./api/catalogoApi";

export {
  catalogoKeys,
  useAgregarCodigoMutation,
  useCambiarPreciosMutation,
  useCategoriasQuery,
  useCodigosProductoQuery,
  useCrearCategoriaMutation,
  useCrearProductoMutation,
  useCrearPromocionMutation,
  useCrearRubroMutation,
  useEditarCategoriaMutation,
  useEditarProductoMutation,
  useEditarPromocionMutation,
  useEditarRubroMutation,
  useEliminarCodigoMutation,
  useHistorialPreciosQuery,
  useImportarExcelMutation,
  useProductosQuery,
  usePromocionesQuery,
  useReposicionQuery,
  useRubrosQuery,
  useToggleCategoriaMutation,
  useToggleProductoMutation,
  useTogglePromocionMutation,
  useToggleRubroMutation,
} from "./hooks/useCatalogo";

export { ProductoThumb } from "./components/ProductoThumb";

export type {
  CategoriaResponse,
  ErrorFilaExcel,
  HistorialPrecioResponse,
  ImportacionExcelResponse,
  ProductoCodigoResponse,
  ProductoFiltros,
  ProductoResponse,
  PromocionResponse,
  RubroResponse,
  TipoPromocion,
  UnidadMedida,
} from "./types/catalogo.types";
