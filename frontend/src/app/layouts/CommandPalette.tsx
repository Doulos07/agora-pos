import { Search } from "lucide-react";
import { cn } from "cn";
import { useMemo, useState, type KeyboardEvent } from "react";
import { useNavigate } from "react-router";
import { Input } from "@/shared/components/ui/input";
import { Modal } from "@/shared/components/ui/modal";
import type { AdminNavGroup, AdminNavItem } from "./adminNavConfig";

interface VisibleNavGroup extends AdminNavGroup {
  visibleItems: readonly AdminNavItem[];
}

interface CommandPaletteProps {
  open: boolean;
  onOpenChange: (open: boolean) => void;
  groups: readonly VisibleNavGroup[];
}

const normalize = (value: string): string =>
  value
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase();

export const CommandPalette = ({
  open,
  onOpenChange,
  groups,
}: CommandPaletteProps) => {
  const navigate = useNavigate();
  const [query, setQuery] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);

  const flatItems = useMemo(
    () =>
      groups.flatMap((group) =>
        group.visibleItems.map((item) => ({
          ...item,
          groupLabel: group.label,
        })),
      ),
    [groups],
  );

  const filtered = useMemo(() => {
    const term = normalize(query.trim());
    if (!term) return flatItems;
    return flatItems.filter(
      (item) =>
        normalize(item.label).includes(term) ||
        normalize(item.groupLabel).includes(term),
    );
  }, [flatItems, query]);

  const safeIndex =
    filtered.length === 0 ? 0 : Math.min(activeIndex, filtered.length - 1);

  const handleClose = (nextOpen: boolean) => {
    if (!nextOpen) {
      setQuery("");
      setActiveIndex(0);
    }
    onOpenChange(nextOpen);
  };

  const handleSelect = (to: string) => {
    handleClose(false);
    navigate(to);
  };

  const handleKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (filtered.length === 0) return;

    if (event.key === "ArrowDown") {
      event.preventDefault();
      setActiveIndex((prev) => (prev + 1) % filtered.length);
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      setActiveIndex((prev) => (prev - 1 + filtered.length) % filtered.length);
    } else if (event.key === "Enter") {
      event.preventDefault();
      const target = filtered[safeIndex];
      if (target) handleSelect(target.to);
    }
  };

  return (
    <Modal
      open={open}
      onOpenChange={handleClose}
      title="Ir a sección"
      size="sm"
      className="p-4"
    >
      <div className="flex flex-col gap-3">
        <div className="relative">
          <Search className="pointer-events-none absolute top-2.5 left-3 size-4 text-muted-foreground" />
          <Input
            autoFocus
            placeholder="Buscar pantalla o módulo..."
            value={query}
            onChange={(event) => {
              setQuery(event.target.value);
              setActiveIndex(0);
            }}
            onKeyDown={handleKeyDown}
            className="pl-9"
          />
        </div>

        <ul
          role="listbox"
          aria-label="Secciones disponibles"
          className="max-h-72 overflow-y-auto"
        >
          {filtered.length === 0 ? (
            <li className="py-6 text-center text-sm text-muted-foreground">
              Sin resultados para &ldquo;{query}&rdquo;.
            </li>
          ) : (
            filtered.map((item, idx) => {
              const Icon = item.icon;
              const isSelected = idx === safeIndex;
              return (
                <li key={item.to} role="option" aria-selected={isSelected}>
                  <button
                    type="button"
                    onMouseEnter={() => setActiveIndex(idx)}
                    onClick={() => handleSelect(item.to)}
                    className={cn(
                      "flex w-full items-center justify-between gap-3 rounded-lg px-3 py-2 text-left text-sm transition-colors",
                      isSelected
                        ? "bg-primary/10 text-primary"
                        : "text-foreground hover:bg-muted",
                    )}
                  >
                    <span className="flex items-center gap-2.5 truncate">
                      <Icon className="size-4 shrink-0" />
                      <span className="truncate font-medium">{item.label}</span>
                    </span>
                    <span className="shrink-0 text-xs text-muted-foreground">
                      {item.groupLabel}
                    </span>
                  </button>
                </li>
              );
            })
          )}
        </ul>
      </div>
    </Modal>
  );
};
