import { HttpClient, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { DeliveryService } from '../features/delivery/data-access/delivery.service';
import { InventoryService } from '../features/inventory/data-access/inventory.service';
import { OrderService } from '../features/orders/data-access/order.service';
import { RecipeService } from '../features/menu/data-access/recipe.service';
import { DeliveryAddress, RecipeWrite } from '../shared/models/models';

const RECIPE: RecipeWrite = {
  name: 'Pasta pesto',
  description: 'Basilicum en pijnboompitten.',
  image: 'herb',
  category: 'Vegetarisch',
  prepTimeMinutes: 25,
  servings: 2,
  allergens: ['Noten'],
  tags: ['Snel'],
  weekStartDate: '2026-12-01',
  ingredients: [{ name: 'Pasta', quantity: 200, unit: 'g' }],
};

const ADDRESS: DeliveryAddress = {
  recipientName: 'Jamie Vermeulen',
  street: 'Stationsstraat',
  houseNumber: '10',
  postalCode: '3500',
  city: 'Hasselt',
};

describe('API services', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let recipes: RecipeService;
  let orders: OrderService;
  let deliveries: DeliveryService;
  let inventory: InventoryService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    recipes = TestBed.inject(RecipeService);
    orders = TestBed.inject(OrderService);
    deliveries = TestBed.inject(DeliveryService);
    inventory = TestBed.inject(InventoryService);
  });

  afterEach(() => controller.verify());

  it('requests the weekly menu with and without a week date', () => {
    recipes.getWeeklyRecipes('2026-12-01').subscribe();
    const withDate = controller.expectOne(`${environment.apiUrl}/recipes?weekStartDate=2026-12-01`);
    expect(withDate.request.method).toBe('GET');
    withDate.flush([]);

    recipes.getWeeklyRecipes().subscribe();
    const withoutDate = controller.expectOne(`${environment.apiUrl}/recipes`);
    expect(withoutDate.request.params.keys()).toEqual([]);
    withoutDate.flush([]);
  });

  it('calls recipe detail, create and replace endpoints', () => {
    recipes.getRecipe('recipe-1').subscribe();
    const detail = controller.expectOne(`${environment.apiUrl}/recipes/recipe-1`);
    expect(detail.request.method).toBe('GET');
    detail.flush({});

    recipes.createRecipe(RECIPE).subscribe();
    const create = controller.expectOne(`${environment.apiUrl}/recipes`);
    expect(create.request.method).toBe('POST');
    expect(create.request.body).toEqual(RECIPE);
    create.flush({});

    recipes.replaceRecipe('recipe-1', RECIPE).subscribe();
    const replace = controller.expectOne(`${environment.apiUrl}/recipes/recipe-1`);
    expect(replace.request.method).toBe('PUT');
    replace.flush({});
  });

  it('calls order list, detail, create and cancel endpoints', () => {
    orders.getMyOrders().subscribe();
    const list = controller.expectOne(`${environment.apiUrl}/orders`);
    expect(list.request.method).toBe('GET');
    list.flush([]);

    orders.getMyOrder('order-1').subscribe();
    const detail = controller.expectOne(`${environment.apiUrl}/orders/order-1`);
    expect(detail.request.method).toBe('GET');
    detail.flush({});

    const body = {
      recipeIds: ['recipe-1'],
      personCount: 2,
      deliverySlotId: 'slot-1',
      deliveryAddress: ADDRESS,
    };
    orders.createOrder(body).subscribe();
    const create = controller.expectOne(`${environment.apiUrl}/orders`);
    expect(create.request.method).toBe('POST');
    expect(create.request.body).toEqual(body);
    create.flush({});

    orders.cancelOrder('order-1').subscribe();
    const cancel = controller.expectOne(`${environment.apiUrl}/orders/order-1/cancel`);
    expect(cancel.request.method).toBe('PATCH');
    expect(cancel.request.body).toEqual({});
    cancel.flush({});
  });

  it('calls delivery slot, run and status endpoints', () => {
    deliveries.getAvailableSlots('3500', '2026-12-03').subscribe();
    const slots = controller.expectOne(
      (request) => request.url === `${environment.apiUrl}/deliveries/slots`,
    );
    expect(slots.request.params.get('postalCode')).toBe('3500');
    expect(slots.request.params.get('date')).toBe('2026-12-03');
    slots.flush([]);

    deliveries.getMyRuns().subscribe();
    const runs = controller.expectOne(`${environment.apiUrl}/deliveries`);
    expect(runs.request.method).toBe('GET');
    runs.flush([]);

    deliveries.updateStopStatus('stop-1', { status: 'DELIVERED' }).subscribe();
    const status = controller.expectOne(`${environment.apiUrl}/deliveries/stop-1/status`);
    expect(status.request.method).toBe('PATCH');
    expect(status.request.body).toEqual({ status: 'DELIVERED' });
    status.flush({});
  });

  it('calls inventory list and restock endpoints', () => {
    inventory.getInventory(true).subscribe();
    const list = controller.expectOne(
      (request) => request.url === `${environment.apiUrl}/inventory`,
    );
    expect(list.request.params.get('lowStockOnly')).toBe('true');
    list.flush([]);

    inventory.restock('ingredient-1', { quantityToAdd: 100 }).subscribe();
    const restock = controller.expectOne(`${environment.apiUrl}/inventory/ingredient-1`);
    expect(restock.request.method).toBe('PATCH');
    expect(restock.request.body).toEqual({ quantityToAdd: 100 });
    restock.flush({});
  });
});
