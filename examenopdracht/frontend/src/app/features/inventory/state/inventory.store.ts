import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { toApiError } from '../../../shared/utils/api-error.utils';
import { ApiError, InventoryItem } from '../../../shared/models/models';
import { InventoryService } from '../data-access/inventory.service';

interface InventoryState {
  items: InventoryItem[];
  loading: boolean;
  error: ApiError | null;
  restockingIds: string[];
}

function initialState(): InventoryState {
  return { items: [], loading: false, error: null, restockingIds: [] };
}

export const InventoryStore = signalStore(
  { providedIn: 'root' },
  withState<InventoryState>(initialState()),
  withMethods((store, inventoryApi = inject(InventoryService)) => ({
    load(lowStockOnly = false): void {
      patchState(store, { loading: true, error: null });
      inventoryApi.getInventory(lowStockOnly).subscribe({
        next: (items) => patchState(store, { items, loading: false }),
        error: (error) =>
          patchState(store, {
            loading: false,
            error: toApiError(error, 'De voorraad kon niet worden opgehaald.'),
          }),
      });
    },
    restock(ingredientId: string, quantityToAdd: number): void {
      if (!quantityToAdd || quantityToAdd <= 0 || store.restockingIds().includes(ingredientId)) return;

      patchState(store, {
        restockingIds: [...store.restockingIds(), ingredientId],
        error: null,
      });

      inventoryApi.restock(ingredientId, { quantityToAdd }).subscribe({
        next: (updated) =>
          patchState(store, {
            items: store.items().map((item) =>
              item.ingredientId === ingredientId ? updated : item,
            ),
            restockingIds: store.restockingIds().filter((id) => id !== ingredientId),
          }),
        error: (error) =>
          patchState(store, {
            restockingIds: store.restockingIds().filter((id) => id !== ingredientId),
            error: toApiError(error, 'De voorraad kon niet worden aangevuld.'),
          }),
      });
    },
  })),
);
