import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { createMockOrders } from '../../../testing/mock-data';
import { Order } from '../../../shared/models/models';
import { canCancelOrder, isActiveStatus, OrdersStore } from './orders.store';

describe('OrdersStore', () => {
  let controller: HttpTestingController;
  let store: InstanceType<typeof OrdersStore>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    controller = TestBed.inject(HttpTestingController);
    store = TestBed.inject(OrdersStore);
  });

  afterEach(() => controller.verify());

  function load(orders: Order[]): void {
    store.load();
    const request = controller.expectOne(`${environment.apiUrl}/orders`);
    request.flush(orders);
  }

  it('loads the current customer orders', () => {
    const orders = createMockOrders();
    load(orders);

    expect(store.orders()).toEqual(orders);
    expect(store.loading()).toBe(false);
  });

  it('loads a single order for the detail page', () => {
    const order = createMockOrders()[0];
    store.loadOne(order.id);
    controller.expectOne(`${environment.apiUrl}/orders/${order.id}`).flush(order);

    expect(store.selectedOrder()).toEqual(order);
    expect(store.loading()).toBe(false);
  });

  it('optimistically cancels an order and confirms it', () => {
    const order = createMockOrders()[0];
    load([order]);

    store.cancel(order.id);
    expect(store.orders()[0].status).toBe('CANCELLED');
    expect(store.cancellingIds()).toContain(order.id);

    controller
      .expectOne(`${environment.apiUrl}/orders/${order.id}/cancel`)
      .flush({ ...order, status: 'CANCELLED' });

    expect(store.cancellingIds()).toEqual([]);
    expect(store.error()).toBeNull();
  });

  it('cancels a selected order that is not in the loaded list', () => {
    const order = createMockOrders()[0];
    store.loadOne(order.id);
    controller.expectOne(`${environment.apiUrl}/orders/${order.id}`).flush(order);

    store.cancel(order.id);
    expect(store.selectedOrder()?.status).toBe('CANCELLED');

    controller
      .expectOne(`${environment.apiUrl}/orders/${order.id}/cancel`)
      .flush({ ...order, status: 'CANCELLED' });

    expect(store.selectedOrder()?.status).toBe('CANCELLED');
    expect(store.error()).toBeNull();
  });

  it('rolls back a failed cancellation and stores the ApiError', () => {
    const order = createMockOrders()[0];
    load([order]);

    store.cancel(order.id);
    controller
      .expectOne(`${environment.apiUrl}/orders/${order.id}/cancel`)
      .flush(
        { code: 'CANCELLATION_NOT_ALLOWED', message: 'Te laat' },
        { status: 409, statusText: 'Conflict' },
      );

    expect(store.orders()[0].status).toBe('CONFIRMED');
    expect(store.cancellingIds()).toEqual([]);
    expect(store.error()?.code).toBe('CANCELLATION_NOT_ALLOWED');
  });

  it('exposes status helpers', () => {
    const orders = createMockOrders();

    expect(canCancelOrder(orders[0])).toBe(true);
    expect(canCancelOrder(orders[1])).toBe(false);
    expect(isActiveStatus('IN_DELIVERY')).toBe(true);
    expect(isActiveStatus('DELIVERED')).toBe(true);
    expect(isActiveStatus('CANCELLED')).toBe(false);
  });
});
