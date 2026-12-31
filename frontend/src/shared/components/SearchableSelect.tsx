import { Popover as PopoverPrimitive } from "@base-ui/react/popover";
import { cn } from "cn";
import { Check, ChevronDown, Search } from "lucide-react";
import { useMemo, useState, type KeyboardEvent } from "react";

export interface SearchableSelectOption {
  value: string;
  label: string;
  description?: string;
  /** Texto adicional para filtrar (ej. DNI, SKU, PLU, CUIT, código contable). */
  keywords?: string;
}

interface SearchableSelectProps {
  id?: string;
  "aria-label"?: string;
  "aria-invalid"?: boolean;
  options: readonly SearchableSelectOption[];
  value: string;
  onValueChange: (value: string) => void;
  placeholder?: string;
  searchPlaceholder?: string;
  /** Si se indica, agrega una opción con `value=""` (ej. "Consumidor final" o "Todos"). */
  emptyOptionLabel?: string;
  emptyMessage?: string;
  disabled?: boolean;
  className?: string;
  maxVisible?: number;
}

const matchesTerm = (option: SearchableSelectOption, term: string): boolean => {
  if (!term) return true;
  if (option.label.toLowerCase().includes(term)) return true;
  if (option.description?.toLowerCase().includes(term)) return true;
  if (option.keywords?.toLowerCase().includes(term)) return true;
  return false;
};

/**
 * Selector desplegable con buscador integrado (portal sobre modales y tablas).
 * Reemplaza pares separados de `Input` + `Select` en listas grandes.
 */
export const SearchableSelect = ({
  id,
  "aria-label": ariaLabel,
  "aria-invalid": ariaInvalid,
  options,
  value,
  onValueChange,
  placeholder = "Seleccionar...",
  searchPlaceholder = "Buscar...",
  emptyOptionLabel,
  emptyMessage = "Sin coincidencias.",
  disabled = false,
  className,
  maxVisible = 80,
}: SearchableSelectProps) => {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [highlightedIndex, setHighlightedIndex] = useState(0);

  const selectedOption = useMemo(
    () => (value ? options.find((o) => o.value === value) : undefined),
    [options, value],
  );

  const filtered = useMemo(() => {
    const term = query.trim().toLowerCase();
    const matched = term
      ? options.filter((o) => matchesTerm(o, term))
      : options;
    const includeEmpty =
      emptyOptionLabel !== undefined &&
      (!term || emptyOptionLabel.toLowerCase().includes(term));
    const list: SearchableSelectOption[] = includeEmpty
      ? [{ value: "", label: emptyOptionLabel }]
      : [];
    const visibleItems = matched.slice(0, maxVisible);
    return {
      items: list.concat(visibleItems),
      truncated: matched.length > maxVisible,
    };
  }, [options, query, emptyOptionLabel, maxVisible]);

  const handleOpenChange = (nextOpen: boolean) => {
    setOpen(nextOpen);
    if (!nextOpen) {
      setQuery("");
    }
    setHighlightedIndex(0);
  };

  const selectValue = (nextValue: string) => {
    onValueChange(nextValue);
    setOpen(false);
    setQuery("");
    setHighlightedIndex(0);
  };

  const handleSearchKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === "ArrowDown") {
      event.preventDefault();
      setHighlightedIndex((prev) =>
        filtered.items.length === 0
          ? 0
          : Math.min(prev + 1, filtered.items.length - 1),
      );
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      setHighlightedIndex((prev) => Math.max(prev - 1, 0));
    } else if (event.key === "Enter") {
      event.preventDefault();
      const target = filtered.items[highlightedIndex];
      if (target) {
        selectValue(target.value);
      }
    }
  };

  const triggerText =
    selectedOption?.label ?? (emptyOptionLabel && !value ? emptyOptionLabel : placeholder);
  const isPlaceholder = !selectedOption && !emptyOptionLabel;

  return (
    <PopoverPrimitive.Root open={open} onOpenChange={handleOpenChange}>
      <PopoverPrimitive.Trigger
        id={id}
        type="button"
        role="combobox"
        aria-label={ariaLabel}
        aria-expanded={open}
        aria-invalid={ariaInvalid}
        disabled={disabled}
        className={cn(
          "flex h-9 w-full items-center justify-between gap-2 rounded-lg border border-input bg-background px-3 text-left text-sm text-foreground transition-colors outline-none focus-visible:border-ring focus-visible:ring-3 focus-visible:ring-ring/50 disabled:cursor-not-allowed disabled:opacity-50 aria-invalid:border-destructive aria-invalid:ring-3 aria-invalid:ring-destructive/20",
          className,
        )}
      >
        <span
          className={cn(
            "truncate",
            isPlaceholder && "text-muted-foreground",
          )}
        >
          {triggerText}
        </span>
        <ChevronDown className="size-4 shrink-0 text-muted-foreground" />
      </PopoverPrimitive.Trigger>

      <PopoverPrimitive.Portal>
        <PopoverPrimitive.Positioner
          sideOffset={4}
          align="start"
          className="z-[60]"
        >
          <PopoverPrimitive.Popup className="w-[var(--anchor-width)] min-w-60 overflow-hidden rounded-lg border border-border bg-background text-foreground shadow-lg outline-none">
            <div className="flex items-center gap-2 border-b border-border px-2.5">
              <Search className="size-4 shrink-0 text-muted-foreground" />
              <input
                type="search"
                autoFocus
                value={query}
                onChange={(event) => {
                  setQuery(event.target.value);
                  setHighlightedIndex(0);
                }}
                onKeyDown={handleSearchKeyDown}
                placeholder={searchPlaceholder}
                aria-label={searchPlaceholder}
                className="h-9 w-full bg-transparent text-sm text-foreground outline-none placeholder:text-muted-foreground"
              />
            </div>

            <div
              role="listbox"
              className="max-h-60 overflow-y-auto p-1"
            >
              {filtered.items.length === 0 ? (
                <p className="px-2.5 py-3 text-center text-xs text-muted-foreground">
                  {emptyMessage}
                </p>
              ) : (
                filtered.items.map((option, idx) => {
                  const selected = option.value === value;
                  const active = idx === highlightedIndex;
                  return (
                    <button
                      key={option.value || "__empty__"}
                      type="button"
                      role="option"
                      aria-selected={selected}
                      onMouseEnter={() => setHighlightedIndex(idx)}
                      onClick={() => selectValue(option.value)}
                      className={cn(
                        "flex w-full items-center justify-between gap-2 rounded-md px-2.5 py-1.5 text-left text-sm transition-colors",
                        active ? "bg-muted text-foreground" : "text-foreground",
                        selected && "font-medium",
                      )}
                    >
                      <div className="min-w-0 flex-1">
                        <div className="truncate">{option.label}</div>
                        {option.description && (
                          <div className="truncate text-xs text-muted-foreground">
                            {option.description}
                          </div>
                        )}
                      </div>
                      {selected && (
                        <Check className="size-4 shrink-0 text-primary" />
                      )}
                    </button>
                  );
                })
              )}
              {filtered.truncated && (
                <p className="border-t border-border px-2.5 py-1.5 text-center text-[11px] text-muted-foreground">
                  Mostrando las primeras {maxVisible} opciones. Refiná la
                  búsqueda.
                </p>
              )}
            </div>
          </PopoverPrimitive.Popup>
        </PopoverPrimitive.Positioner>
      </PopoverPrimitive.Portal>
    </PopoverPrimitive.Root>
  );
};
