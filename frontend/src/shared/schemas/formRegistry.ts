import { z } from "zod";

export interface SelectOption {
  label: string;
  value: string;
}

interface BaseFieldMeta {
  id?: string;
  label: string;
  description?: string;
  placeholder?: string;
}

export type FieldMeta =
  | (BaseFieldMeta & {
      control: "input";
      inputType?: "text" | "email" | "password" | "number" | "tel" | "date";
      autoComplete?: string;
    })
  | (BaseFieldMeta & {
      control: "textarea";
      rows?: number;
      maxLength?: number;
    })
  | (BaseFieldMeta & {
      control: "select";
      /** Opciones estáticas. Si provienen del backend (TanStack Query), pasalas vía `dynamicOptions`. */
      options?: readonly SelectOption[];
    })
  | (BaseFieldMeta & {
      control: "multiselect" | "list";
      /** Opciones estáticas. Si provienen del backend (TanStack Query), pasalas vía `dynamicOptions`. */
      options?: readonly SelectOption[];
    })
  | (Omit<BaseFieldMeta, "placeholder"> & {
      control: "checkbox" | "switch";
    });

export const formFieldRegistry = z.registry<FieldMeta>();
