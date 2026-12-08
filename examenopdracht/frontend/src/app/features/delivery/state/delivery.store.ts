import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { toApiError } from '../../../shared/utils/api-error.utils';
import { DeliveryService } from '../data-access/delivery.service';
import { ApiError, DeliveryRun, DeliveryStopStatus } from '../../../shared/models/models';

interface DeliveryState {
  runs: DeliveryRun[];
  loading: boolean;
  error: ApiError | null;
  updatingIds: string[];
}

function initialState(): DeliveryState {
  return { runs: [], loading: false, error: null, updatingIds: [] };
}

export const DeliveryStore = signalStore(
  { providedIn: 'root' },
  withState<DeliveryState>(initialState()),
  withMethods((store, deliveryApi = inject(DeliveryService)) => ({
    load(): void {
      patchState(store, { loading: true, error: null });
      deliveryApi.getMyRuns().subscribe({
        next: (runs) => patchState(store, { runs, loading: false }),
        error: (error) =>
          patchState(store, {
            loading: false,
            error: toApiError(error, 'Je leveringen konden niet worden opgehaald.'),
          }),
      });
    },
    updateStatus(stopId: string, status: DeliveryStopStatus): void {
      if (store.updatingIds().includes(stopId)) return;

      patchState(store, {
        updatingIds: [...store.updatingIds(), stopId],
        error: null,
      });

      deliveryApi.updateStopStatus(stopId, { status: status as 'IN_DELIVERY' | 'DELIVERED' }).subscribe({
        next: (updated) =>
          patchState(store, {
            runs: store.runs().map((run) => ({
              ...run,
              stops: run.stops.map((stop) => (stop.id === stopId ? updated : stop)),
            })),
            updatingIds: store.updatingIds().filter((id) => id !== stopId),
          }),
        error: (error) =>
          patchState(store, {
            updatingIds: store.updatingIds().filter((id) => id !== stopId),
            error: toApiError(error, 'De leverstatus kon niet worden bijgewerkt.'),
          }),
      });
    },
  })),
);
