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
export { CategoriasRubrosPage } from "./pages/CategoriasRubrosPage";
export { ProductosExcelPage } from "./pages/ProductosExcelPage";
export { ProductosPage } from "./pages/ProductosPage";
export { PromocionesPage } from "./pages/PromocionesPage";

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
