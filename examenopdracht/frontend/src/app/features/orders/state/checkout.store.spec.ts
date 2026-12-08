import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { createMockOrders, createMockSlots } from '../../../testing/mock-data';
import { Order } from '../../../shared/models/models';
import { CheckoutStore } from './checkout.store';

describe('CheckoutStore', () => {
  let controller: HttpTestingController;
  let store: InstanceType<typeof CheckoutStore>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    controller = TestBed.inject(HttpTestingController);
    store = TestBed.inject(CheckoutStore);
  });

  afterEach(() => controller.verify());

  it('updates postal code, date, person count and address', () => {
    store.setPostalCode('3000');
    store.setDeliveryDate('2026-12-10');
    store.setPersonCount(4);
    store.setAddressField('street', 'Grote Markt');

    expect(store.postalCode()).toBe('3000');
    expect(store.address().postalCode).toBe('3000');
    expect(store.deliveryDate()).toBe('2026-12-10');
    expect(store.personCount()).toBe(4);
    expect(store.address().street).toBe('Grote Markt');
  });

  it('validates postal code before requesting slots', () => {
    store.setPostalCode('3');

    store.loadSlots();

    expect(store.error()?.code).toBe('VALIDATION_ERROR');
    expect(store.slots()).toEqual([]);
  });

  it('loads slots and selects the first one', () => {
    const slots = createMockSlots();

    store.loadSlots();
    const request = controller.expectOne(
      (req) => req.url === `${environment.apiUrl}/deliveries/slots`,
    );
    expect(request.request.params.get('postalCode')).toBe('3500');
    request.flush(slots);

    expect(store.slots()).toEqual(slots);
    expect(store.loadingSlots()).toBe(false);
    expect(store.selectedSlotId()).toBe(slots[0].id);

    store.selectSlot(slots[1].id);
    expect(store.selectedSlotId()).toBe(slots[1].id);
  });

  it('validates before submitting an order', () => {
    store.submitOrder([], () => undefined);

    expect(store.error()?.code).toBe('VALIDATION_ERROR');
  });

  it('submits an order and calls the success callback', () => {
    const slots = createMockSlots();
    const order = createMockOrders()[0];
    let receivedId = '';

    store.loadSlots();
    controller.expectOne((req) => req.url === `${environment.apiUrl}/deliveries/slots`).flush(slots);

    store.submitOrder([order.orderLines[0].recipeId], (created: Order) => (receivedId = created.id));
    const request = controller.expectOne(`${environment.apiUrl}/orders`);
    expect(request.request.method).toBe('POST');
    expect((request.request.body as { deliverySlotId: string }).deliverySlotId).toBe(
      store.selectedSlotId(),
    );
    request.flush(order);

    expect(receivedId).toBe(order.id);
    expect(store.createdOrder()).toEqual(order);
    expect(store.submitting()).toBe(false);
  });
});
