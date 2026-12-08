import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { environment } from '../../environments/environment';
import { AuthService } from '../core/auth/auth.service';
import { authInterceptor } from '../core/auth/auth.interceptor';
import { MOCK_ORDERS, MOCK_SLOTS, resetMockData } from './mock-data';
import { mockApiInterceptor } from './mock-api.interceptor';
import { ApiError, OrderCreate } from '../shared/models/models';

describe('mockApiInterceptor', () => {
  let http: HttpClient;
  let auth: AuthService;

  beforeEach(() => {
    resetMockData();
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor, mockApiInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    auth = TestBed.inject(AuthService);
  });

  it('returns the weekly menu for a customer', async () => {
    auth.signIn(environment.demoUsers[0]);

    const recipes = await firstValueFrom(http.get<unknown[]>(`${environment.apiUrl}/recipes`));

    expect(recipes.length).toBeGreaterThan(0);
  });

  it('filters orders by X-USER', async () => {
    auth.signIn(environment.demoUsers[0]);

    const orders = await firstValueFrom(http.get<unknown[]>(`${environment.apiUrl}/orders`));

    expect(orders.length).toBe(MOCK_ORDERS.length);
    expect(orders.every((order) => (order as { customerId: string }).customerId === environment.demoUsers[0].id)).toBe(true);
  });

  it('creates an order and releases the slot when cancelled', async () => {
    auth.signIn(environment.demoUsers[0]);
    const capacityBefore = MOCK_SLOTS[0].availableCapacity;
    const body: OrderCreate = {
      recipeIds: [MOCK_ORDERS[0].orderLines[0].recipeId],
      personCount: 2,
      deliverySlotId: MOCK_SLOTS[0].id,
      deliveryAddress: MOCK_ORDERS[0].deliveryAddress,
    };

    const created = await firstValueFrom(http.post<{ id: string }>(`${environment.apiUrl}/orders`, body));

    expect(created.id).toBeTruthy();
    expect(MOCK_SLOTS[0].availableCapacity).toBe(capacityBefore - 1);

    await firstValueFrom(http.patch(`${environment.apiUrl}/orders/${created.id}/cancel`, {}));
    expect(MOCK_SLOTS[0].availableCapacity).toBe(capacityBefore);
  });

  it('rejects an order when the slot is full', async () => {
    auth.signIn(environment.demoUsers[0]);
    MOCK_SLOTS[0].availableCapacity = 0;

    await expect(
      firstValueFrom(
        http.post(`${environment.apiUrl}/orders`, {
          recipeIds: [MOCK_ORDERS[0].orderLines[0].recipeId],
          personCount: 2,
          deliverySlotId: MOCK_SLOTS[0].id,
          deliveryAddress: MOCK_ORDERS[0].deliveryAddress,
        }),
      ),
    ).rejects.toMatchObject({ status: 409, error: { code: 'DELIVERY_SLOT_FULL' } });
  });

  it('does not allow cancellation once the order is delivered', async () => {
    auth.signIn(environment.demoUsers[0]);
    const delivered = MOCK_ORDERS.find((order) => order.status === 'DELIVERED')!;

    await expect(
      firstValueFrom(http.patch(`${environment.apiUrl}/orders/${delivered.id}/cancel`, {})),
    ).rejects.toMatchObject({ status: 409, error: { code: 'CANCELLATION_NOT_ALLOWED' } });
  });

  it('enforces roles on recipes and slots', async () => {
    auth.signIn(environment.demoUsers[2]);

    await expect(
      firstValueFrom(http.get(`${environment.apiUrl}/recipes`)),
    ).rejects.toMatchObject({ status: 403 });

    await expect(
      firstValueFrom(http.get(`${environment.apiUrl}/deliveries/slots?postalCode=3500&date=2026-12-03`)),
    ).rejects.toMatchObject({ status: 403 });
  });

  it('validates slot queries and unknown endpoints', async () => {
    auth.signIn(environment.demoUsers[0]);

    await expect(
      firstValueFrom(http.get(`${environment.apiUrl}/deliveries/slots?postalCode=3500`)),
    ).rejects.toMatchObject({ status: 400 });

    await expect(
      firstValueFrom(http.get(`${environment.apiUrl}/nope`)),
    ).rejects.toMatchObject({ status: 404 });
  });

  it('returns an ApiError body', async () => {
    auth.signIn(environment.demoUsers[1]);

    try {
      await firstValueFrom(http.get(`${environment.apiUrl}/orders`));
      throw new Error('Expected a 403 response');
    } catch (error) {
      const body = (error as { error: ApiError }).error;
      expect(body.code).toBe('FORBIDDEN');
      expect(body.status).toBe(403);
      expect(body.path).toBe('/api/orders');
      expect(body.traceId).toBe('mock-trace-id');
    }
  });
});
