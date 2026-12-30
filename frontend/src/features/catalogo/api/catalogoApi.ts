import { httpClient } from "@/shared/api/httpClient";
import type {
  ActualizarProductoRequest,
  CambiarPreciosRequest,
  CategoriaRequest,
  CategoriaResponse,
  CrearProductoRequest,
  CrearPromocionRequest,
  HistorialPrecioResponse,
  ImportacionExcelResponse,
  ProductoCodigoRequest,
  ProductoCodigoResponse,
  ProductoFiltros,
  ProductoResponse,
  PromocionResponse,
  RubroRequest,
  RubroResponse,
} from "../types/catalogo.types";

const PRODUCTOS_URL = "/productos";
const CATEGORIAS_URL = "/categorias";
const RUBROS_URL = "/rubros";
const PROMOCIONES_URL = "/promociones";

// Categorías
const listarCategorias = async (
  soloActivas = false,
): Promise<CategoriaResponse[]> => {
  const { data } = await httpClient.get<CategoriaResponse[]>(CATEGORIAS_URL, {
    params: { soloActivas },
  });
  return data;
};

const crearCategoria = async (
  payload: CategoriaRequest,
): Promise<CategoriaResponse> => {
  const { data } = await httpClient.post<CategoriaResponse>(
    CATEGORIAS_URL,
    payload,
  );
  return data;
};

const editarCategoria = async (
  id: number,
  payload: CategoriaRequest,
): Promise<CategoriaResponse> => {
  const { data } = await httpClient.put<CategoriaResponse>(
    `${CATEGORIAS_URL}/${id}`,
    payload,
  );
  return data;
};

const activarCategoria = async (id: number): Promise<void> => {
  await httpClient.patch(`${CATEGORIAS_URL}/${id}/activar`);
};

const desactivarCategoria = async (id: number): Promise<void> => {
  await httpClient.patch(`${CATEGORIAS_URL}/${id}/desactivar`);
};

// Rubros
const listarRubros = async (soloActivos = false): Promise<RubroResponse[]> => {
  const { data } = await httpClient.get<RubroResponse[]>(RUBROS_URL, {
    params: { soloActivos },
  });
  return data;
};

const crearRubro = async (payload: RubroRequest): Promise<RubroResponse> => {
  const { data } = await httpClient.post<RubroResponse>(RUBROS_URL, payload);
  return data;
};

const editarRubro = async (
  id: number,
  payload: RubroRequest,
): Promise<RubroResponse> => {
  const { data } = await httpClient.put<RubroResponse>(
    `${RUBROS_URL}/${id}`,
    payload,
  );
  return data;
};

const activarRubro = async (id: number): Promise<void> => {
  await httpClient.patch(`${RUBROS_URL}/${id}/activar`);
};

const desactivarRubro = async (id: number): Promise<void> => {
  await httpClient.patch(`${RUBROS_URL}/${id}/desactivar`);
};

// Productos
const buscarProductos = async (
  filtros: ProductoFiltros = {},
): Promise<ProductoResponse[]> => {
  const { data } = await httpClient.get<ProductoResponse[]>(PRODUCTOS_URL, {
    params: filtros,
  });
  return data;
};

const listarReposicion = async (): Promise<ProductoResponse[]> => {
  const { data } = await httpClient.get<ProductoResponse[]>(
    `${PRODUCTOS_URL}/reposicion`,
  );
  return data;
};

const buscarPorCodigo = async (
  codigo: string,
): Promise<ProductoCodigoResponse> => {
  const { data } = await httpClient.get<ProductoCodigoResponse>(
    `${PRODUCTOS_URL}/codigo/${encodeURIComponent(codigo)}`,
  );
  return data;
};

const buscarPorPlu = async (plu: number): Promise<ProductoResponse> => {
  const { data } = await httpClient.get<ProductoResponse>(
    `${PRODUCTOS_URL}/plu/${plu}`,
  );
  return data;
};

const obtenerProducto = async (id: number): Promise<ProductoResponse> => {
  const { data } = await httpClient.get<ProductoResponse>(
    `${PRODUCTOS_URL}/${id}`,
  );
  return data;
};

const crearProducto = async (
  payload: CrearProductoRequest,
): Promise<ProductoResponse> => {
  const { data } = await httpClient.post<ProductoResponse>(
    PRODUCTOS_URL,
    payload,
  );
  return data;
};

const editarProducto = async (
  id: number,
  payload: ActualizarProductoRequest,
): Promise<ProductoResponse> => {
  const { data } = await httpClient.put<ProductoResponse>(
    `${PRODUCTOS_URL}/${id}`,
    payload,
  );
  return data;
};

const cambiarPrecios = async (
  id: number,
  payload: CambiarPreciosRequest,
): Promise<ProductoResponse> => {
  const { data } = await httpClient.patch<ProductoResponse>(
    `${PRODUCTOS_URL}/${id}/precios`,
    payload,
  );
  return data;
};

const listarHistorialPrecios = async (
  id: number,
): Promise<HistorialPrecioResponse[]> => {
  const { data } = await httpClient.get<HistorialPrecioResponse[]>(
    `${PRODUCTOS_URL}/${id}/historial-precios`,
  );
  return data;
};

const activarProducto = async (id: number): Promise<void> => {
  await httpClient.patch(`${PRODUCTOS_URL}/${id}/activar`);
};

const desactivarProducto = async (id: number): Promise<void> => {
  await httpClient.patch(`${PRODUCTOS_URL}/${id}/desactivar`);
};

const listarCodigos = async (id: number): Promise<ProductoCodigoResponse[]> => {
  const { data } = await httpClient.get<ProductoCodigoResponse[]>(
    `${PRODUCTOS_URL}/${id}/codigos`,
  );
  return data;
};

const agregarCodigo = async (
  id: number,
  payload: ProductoCodigoRequest,
): Promise<ProductoCodigoResponse> => {
  const { data } = await httpClient.post<ProductoCodigoResponse>(
    `${PRODUCTOS_URL}/${id}/codigos`,
    payload,
  );
  return data;
};

const eliminarCodigo = async (id: number, codigoId: number): Promise<void> => {
  await httpClient.delete(`${PRODUCTOS_URL}/${id}/codigos/${codigoId}`);
};

const exportarExcel = async (filtros: {
  categoriaId?: number;
  rubroId?: number;
  soloActivos?: boolean;
}): Promise<Blob> => {
  const { data } = await httpClient.get<Blob>(`${PRODUCTOS_URL}/excel`, {
    params: filtros,
    responseType: "blob",
  });
  return data;
};

const importarExcel = async (
  archivo: File,
  soloValidar: boolean,
): Promise<ImportacionExcelResponse> => {
  const formData = new FormData();
  formData.append("archivo", archivo);
  const { data } = await httpClient.post<ImportacionExcelResponse>(
    `${PRODUCTOS_URL}/excel/importar`,
    formData,
    {
      params: { soloValidar },
      headers: { "Content-Type": "multipart/form-data" },
      validateStatus: (status) => status === 200 || status === 422,
    },
  );
  return data;
};

// Promociones
const listarPromociones = async (
  soloVigentes = false,
): Promise<PromocionResponse[]> => {
  const { data } = await httpClient.get<PromocionResponse[]>(PROMOCIONES_URL, {
    params: { soloVigentes },
  });
  return data;
};

const crearPromocion = async (
  payload: CrearPromocionRequest,
): Promise<PromocionResponse> => {
  const { data } = await httpClient.post<PromocionResponse>(
    PROMOCIONES_URL,
    payload,
  );
  return data;
};

const editarPromocion = async (
  id: number,
  payload: CrearPromocionRequest,
): Promise<PromocionResponse> => {
  const { data } = await httpClient.put<PromocionResponse>(
    `${PROMOCIONES_URL}/${id}`,
    payload,
  );
  return data;
};

const activarPromocion = async (id: number): Promise<void> => {
  await httpClient.patch(`${PROMOCIONES_URL}/${id}/activar`);
};

const desactivarPromocion = async (id: number): Promise<void> => {
  await httpClient.patch(`${PROMOCIONES_URL}/${id}/desactivar`);
};

export const catalogoApi = {
  listarCategorias,
  crearCategoria,
  editarCategoria,
  activarCategoria,
  desactivarCategoria,
  listarRubros,
  crearRubro,
  editarRubro,
  activarRubro,
  desactivarRubro,
  buscarProductos,
  listarReposicion,
  buscarPorCodigo,
  buscarPorPlu,
  obtenerProducto,
  crearProducto,
  editarProducto,
  cambiarPrecios,
  listarHistorialPrecios,
  activarProducto,
  desactivarProducto,
  listarCodigos,
  agregarCodigo,
  eliminarCodigo,
  exportarExcel,
  importarExcel,
  listarPromociones,
  crearPromocion,
  editarPromocion,
  activarPromocion,
  desactivarPromocion,
};
