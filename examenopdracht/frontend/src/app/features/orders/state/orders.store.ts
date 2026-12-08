import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { toApiError } from '../../../shared/utils/api-error.utils';
import { ApiError, Order, OrderStatus } from '../../../shared/models/models';
import { OrderService } from '../data-access/order.service';

interface OrdersState {
  orders: Order[];
  selectedOrder: Order | null;
  loading: boolean;
  error: ApiError | null;
  cancellingIds: string[];
}

function initialState(): OrdersState {
  return {
    orders: [],
    selectedOrder: null,
    loading: false,
    error: null,
    cancellingIds: [],
  };
}

export function canCancelOrder(order: Order): boolean {
  return order.status === 'PLACED' || order.status === 'CONFIRMED';
}

export function isActiveStatus(status: OrderStatus): boolean {
  return status === 'IN_DELIVERY' || status === 'DELIVERED';
}

export const OrdersStore = signalStore(
  { providedIn: 'root' },
  withState<OrdersState>(initialState()),
  withMethods((store, orderApi = inject(OrderService)) => ({
    load(): void {
      patchState(store, { loading: true, error: null });
      orderApi.getMyOrders().subscribe({
        next: (orders) => patchState(store, { orders, loading: false }),
        error: (error) =>
          patchState(store, {
            loading: false,
            error: toApiError(error, 'Bestellingen konden niet worden opgehaald.'),
          }),
      });
    },
    loadOne(id: string): void {
      patchState(store, { loading: true, error: null, selectedOrder: null });
      orderApi.getMyOrder(id).subscribe({
        next: (order) => patchState(store, { selectedOrder: order, loading: false }),
        error: (error) =>
          patchState(store, {
            loading: false,
            error: toApiError(error, 'De bestelling kon niet worden gevonden.'),
          }),
      });
    },
    cancel(id: string): void {
      const previous =
        store.orders().find((order) => order.id === id) ??
        (store.selectedOrder()?.id === id ? store.selectedOrder() : null);
      if (!previous || !canCancelOrder(previous) || store.cancellingIds().includes(id)) return;

      const optimisticOrder: Order = {
        ...previous,
        status: 'CANCELLED',
        updatedAt: new Date().toISOString(),
      };

      patchState(store, {
        orders: store.orders().map((order) => (order.id === id ? optimisticOrder : order)),
        selectedOrder:
          store.selectedOrder()?.id === id ? optimisticOrder : store.selectedOrder(),
        cancellingIds: [...store.cancellingIds(), id],
        error: null,
      });

      orderApi.cancelOrder(id).subscribe({
        next: (confirmed) =>
          patchState(store, {
            orders: store.orders().map((order) => (order.id === id ? confirmed : order)),
            selectedOrder: store.selectedOrder()?.id === id ? confirmed : store.selectedOrder(),
            cancellingIds: store.cancellingIds().filter((item) => item !== id),
          }),
        error: (error) =>
          patchState(store, {
            orders: store.orders().map((order) => (order.id === id ? previous : order)),
            selectedOrder:
              store.selectedOrder()?.id === id ? previous : store.selectedOrder(),
            cancellingIds: store.cancellingIds().filter((item) => item !== id),
            error: toApiError(error, 'Annuleren is niet gelukt.'),
          }),
      });
    },
    reset(): void {
      patchState(store, initialState());
    },
  })),
);
