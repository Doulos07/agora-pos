export interface ConfiguracionLocalActualizarRequest {
  nombreFantasia: string;
  razonSocial: string | null;
  cuit: string | null;
  direccion: string | null;
  telefono: string | null;
  zonaHoraria: string;
  limiteCreditoDefault: number;
  permiteStockNegativo: boolean;
}

export interface ConfiguracionLocalResponse {
  id: number;
  nombreFantasia: string;
  razonSocial: string | null;
  cuit: string | null;
  direccion: string | null;
  telefono: string | null;
  zonaHoraria: string;
  limiteCreditoDefault: number;
  permiteStockNegativo: boolean;
}
