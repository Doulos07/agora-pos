import {
  Beef,
  Candy,
  Croissant,
  CupSoda,
  Milk,
  Package,
  ShoppingBasket,
  Sparkles,
  type LucideIcon,
} from "lucide-react";
import { useState } from "react";
import { cn } from "@/lib/utils";

interface CategoryVisual {
  Icon: LucideIcon;
  className: string;
}

const DEFAULT_VISUAL: CategoryVisual = {
  Icon: Package,
  className: "bg-muted text-muted-foreground",
};

const resolveCategoryVisual = (categoriaNombre?: string | null): CategoryVisual => {
  const key = (categoriaNombre ?? "").toLowerCase();
  if (key.includes("bebida")) {
    return { Icon: CupSoda, className: "bg-sky-500/12 text-sky-700 dark:text-sky-300" };
  }
  if (key.includes("lácte") || key.includes("lacte")) {
    return { Icon: Milk, className: "bg-amber-500/12 text-amber-700 dark:text-amber-300" };
  }
  if (key.includes("pan")) {
    return { Icon: Croissant, className: "bg-orange-500/12 text-orange-700 dark:text-orange-300" };
  }
  if (key.includes("limpieza")) {
    return { Icon: Sparkles, className: "bg-teal-500/12 text-teal-700 dark:text-teal-300" };
  }
  if (key.includes("golosin")) {
    return { Icon: Candy, className: "bg-pink-500/12 text-pink-700 dark:text-pink-300" };
  }
  if (key.includes("carn")) {
    return { Icon: Beef, className: "bg-rose-500/12 text-rose-700 dark:text-rose-300" };
  }
  if (key.includes("almac")) {
    return { Icon: ShoppingBasket, className: "bg-emerald-500/12 text-emerald-700 dark:text-emerald-300" };
  }
  return DEFAULT_VISUAL;
};

const SIZE_CLASS = {
  sm: { box: "size-9 rounded-md", icon: "size-4" },
  md: { box: "size-11 rounded-lg", icon: "size-5" },
  lg: { box: "size-14 rounded-lg", icon: "size-6" },
} as const;

interface ProductoThumbProps {
  nombre: string;
  imagenUrl?: string | null;
  categoriaNombre?: string | null;
  size?: keyof typeof SIZE_CLASS;
  className?: string;
}

/**
 * Miniatura de producto con fallback automático al ícono/color de categoría
 * cuando `imagenUrl` está vacío o falla la carga.
 */
export const ProductoThumb = ({
  nombre,
  imagenUrl,
  categoriaNombre,
  size = "sm",
  className,
}: ProductoThumbProps) => {
  const [failedUrl, setFailedUrl] = useState<string | null>(null);
  const src = imagenUrl?.trim() || null;
  const showImage = src !== null && failedUrl !== src;
  const { Icon, className: toneClass } = resolveCategoryVisual(categoriaNombre);
  const dims = SIZE_CLASS[size];

  if (showImage) {
    return (
      <img
        src={src}
        alt={nombre}
        loading="lazy"
        onError={() => setFailedUrl(src)}
        className={cn(
          dims.box,
          "shrink-0 border border-border object-cover",
          className,
        )}
      />
    );
  }

  return (
    <div
      aria-hidden="true"
      className={cn(
        dims.box,
        toneClass,
        "flex shrink-0 items-center justify-center border border-border/60",
        className,
      )}
    >
      <Icon className={dims.icon} />
    </div>
  );
};
