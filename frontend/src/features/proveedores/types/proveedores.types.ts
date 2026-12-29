export interface ProveedorResponse {
  id: number;
  razonSocial: string;
  nombreFantasia: string | null;
  cuit: string | null;
  telefono: string;
  telefonoOpcional: string | null;
  saldo: number;
  activo: boolean;
}

export interface ProveedorRequest {
  razonSocial: string;
  nombreFantasia: string | null;
  cuit: string | null;
  telefono: string;
  telefonoOpcional: string | null;
}

export interface ProveedorFiltros {
  texto?: string;
  soloActivos?: boolean;
  soloConDeuda?: boolean;
}
