export type UnidadMedida = "UNIDAD" | "KG" | "LITRO";

export type TipoPromocion =
  | "PORCENTAJE"
  | "LLEVA_PAGA"
  | "PRECIO_CANTIDAD"
  | "COMBO";

export interface CategoriaResponse {
  id: number;
  nombre: string;
  activo: boolean;
}

export interface CategoriaRequest {
  nombre: string;
}

export interface RubroResponse {
  id: number;
  nombre: string;
  activo: boolean;
}

export interface RubroRequest {
  nombre: string;
}

export interface ProductoResponse {
  id: number;
  sku: string | null;
  nombre: string;
  categoriaId: number;
  categoriaNombre: string;
  rubroId: number;
  rubroNombre: string;
  plu: number | null;
  unidadMedida: UnidadMedida;
  precioCompra: number | null;
  precioVenta: number;
  controlaStock: boolean;
  stockActual: number;
  stockMinimo: number;
  imagenUrl: string | null;
  activo: boolean;
}

export interface ProductoFiltros {
  texto?: string;
  categoriaId?: number;
  rubroId?: number;
  soloActivos?: boolean;
}

export interface CrearProductoRequest {
  sku: string | null;
  nombre: string;
  categoriaId: number;
  rubroId: number;
  plu: number | null;
  unidadMedida: UnidadMedida;
  precioCompra: number;
  precioVenta: number;
  controlaStock: boolean;
  stockMinimo: number;
  imagenUrl: string | null;
}

export interface ActualizarProductoRequest {
  sku: string | null;
  nombre: string;
  categoriaId: number;
  rubroId: number;
  plu: number | null;
  unidadMedida: UnidadMedida;
  controlaStock: boolean;
  stockMinimo: number;
  imagenUrl: string | null;
}

export interface CambiarPreciosRequest {
  precioCompra: number;
  precioVenta: number;
}

export interface ProductoCodigoRequest {
  codigo: string;
  unidadesPorBulto: number;
  precioEspecial: number | null;
}

export interface ProductoCodigoResponse {
  id: number;
  productoId: number;
  productoNombre: string;
  rubroId: number;
  categoriaNombre: string;
  imagenUrl: string | null;
  unidadMedida: UnidadMedida;
  codigo: string;
  unidadesPorBulto: number;
  precioEspecial: number | null;
  precioPresentacion: number;
}

export interface HistorialPrecioResponse {
  id: number;
  productoId: number;
  usuarioNombre: string;
  precioCompraAnterior: number | null;
  precioCompraNuevo: number | null;
  precioVentaAnterior: number;
  precioVentaNuevo: number;
  fecha: string;
}

export interface ErrorFilaExcel {
  fila: number;
  columna: string;
  mensaje: string;
}

export interface ImportacionExcelResponse {
  valido: boolean;
  soloValidar: boolean;
  productosACrear: number;
  productosAActualizar: number;
  cambiosPrecio: number;
  ajustesStock: number;
  errores: ErrorFilaExcel[];
}

export interface PromocionProductoItemRequest {
  productoId: number;
  cantidadRequerida: number;
}

export interface PromocionProductoResponse {
  productoId: number;
  productoNombre: string;
  cantidadRequerida: number;
}

export interface CrearPromocionRequest {
  nombre: string;
  tipo: TipoPromocion;
  porcentajeDescuento: number | null;
  cantidadRequerida: number | null;
  cantidadPaga: number | null;
  precioPromocional: number | null;
  categoriaId: number | null;
  rubroId: number | null;
  fechaInicio: string | null;
  fechaFin: string | null;
  productos: PromocionProductoItemRequest[];
}

export interface PromocionResponse {
  id: number;
  nombre: string;
  tipo: TipoPromocion;
  porcentajeDescuento: number | null;
  cantidadRequerida: number | null;
  cantidadPaga: number | null;
  precioPromocional: number | null;
  categoriaId: number | null;
  categoriaNombre: string | null;
  rubroId: number | null;
  rubroNombre: string | null;
  fechaInicio: string | null;
  fechaFin: string | null;
  activo: boolean;
  productos: PromocionProductoResponse[];
}
