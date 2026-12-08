import { inject } from '@angular/core';
import { patchState, signalStore, withMethods, withState } from '@ngrx/signals';
import { toApiError } from '../../../shared/utils/api-error.utils';
import { addDays, currentWeekStart } from '../../../shared/utils/date.utils';
import { environment } from '../../../../environments/environment';
import { ApiError, DeliveryAddress, DeliverySlot, Order } from '../../../shared/models/models';
import { DeliveryService } from '../../delivery/data-access/delivery.service';
import { OrderService } from '../data-access/order.service';

interface CheckoutState {
  postalCode: string;
  deliveryDate: string;
  personCount: number;
  selectedSlotId: string | null;
  address: DeliveryAddress;
  slots: DeliverySlot[];
  loadingSlots: boolean;
  submitting: boolean;
  error: ApiError | null;
  createdOrder: Order | null;
}

export type AddressField = keyof DeliveryAddress;

function initialState(): CheckoutState {
  return {
    postalCode: environment.defaultPostalCode,
    deliveryDate: addDays(currentWeekStart(), 2),
    personCount: 2,
    selectedSlotId: null,
    address: {
      recipientName: '',
      street: '',
      houseNumber: '',
      postalCode: environment.defaultPostalCode,
      city: '',
    },
    slots: [],
    loadingSlots: false,
    submitting: false,
    error: null,
    createdOrder: null,
  };
}

export const CheckoutStore = signalStore(
  { providedIn: 'root' },
  withState<CheckoutState>(initialState()),
  withMethods(
    (
      store,
      deliveryApi = inject(DeliveryService),
      orderApi = inject(OrderService),
    ) => ({
      setPostalCode(postalCode: string): void {
        patchState(store, {
          postalCode,
          address: { ...store.address(), postalCode },
          error: null,
        });
      },
      setDeliveryDate(deliveryDate: string): void {
        patchState(store, { deliveryDate, selectedSlotId: null, error: null });
      },
      setPersonCount(personCount: number): void {
        patchState(store, { personCount, error: null });
      },
      setAddressField(field: AddressField, value: string): void {
        patchState(store, { address: { ...store.address(), [field]: value }, error: null });
      },
      selectSlot(id: string): void {
        patchState(store, { selectedSlotId: id, error: null });
      },
      loadSlots(): void {
        const postalCode = store.postalCode().trim();
        const date = store.deliveryDate();
        if (postalCode.length < 4 || !date) {
          patchState(store, {
            error: {
              code: 'VALIDATION_ERROR',
              message: 'Vul een geldige postcode en datum in.',
              status: 400,
              path: '/api/deliveries/slots',
              timestamp: new Date().toISOString(),
            },
          });
          return;
        }

        patchState(store, { loadingSlots: true, error: null });
        deliveryApi.getAvailableSlots(postalCode, date).subscribe({
          next: (slots) =>
            patchState(store, {
              slots,
              loadingSlots: false,
              selectedSlotId: slots.some((slot) => slot.id === store.selectedSlotId())
                ? store.selectedSlotId()
                : (slots[0]?.id ?? null),
            }),
          error: (error) =>
            patchState(store, {
              slots: [],
              loadingSlots: false,
              error: toApiError(error, 'Leverslots konden niet worden opgehaald.'),
            }),
        });
      },
      submitOrder(recipeIds: string[], onSuccess: (order: Order) => void): void {
        const selectedSlotId = store.selectedSlotId();
        if (!recipeIds.length || !selectedSlotId) {
          patchState(store, {
            error: {
              code: 'VALIDATION_ERROR',
              message: 'Kies minstens één recept en een leverslot.',
              status: 400,
              path: '/api/orders',
              timestamp: new Date().toISOString(),
            },
          });
          return;
        }

        patchState(store, { submitting: true, error: null, createdOrder: null });
        orderApi
          .createOrder({
            recipeIds,
            personCount: store.personCount(),
            deliverySlotId: selectedSlotId,
            deliveryAddress: store.address(),
          })
          .subscribe({
            next: (order) => {
              patchState(store, { submitting: false, createdOrder: order });
              onSuccess(order);
            },
            error: (error) =>
              patchState(store, {
                submitting: false,
                error: toApiError(error, 'De bestelling kon niet worden geplaatst.'),
              }),
          });
      },
      reset(): void {
        patchState(store, initialState());
      },
    }),
  ),
);
