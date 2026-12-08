import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { MOCK_INVENTORY } from '../../../testing/mock-data';
import { InventoryStore } from './inventory.store';

describe('InventoryStore', () => {
  let controller: HttpTestingController;
  let store: InstanceType<typeof InventoryStore>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    controller = TestBed.inject(HttpTestingController);
    store = TestBed.inject(InventoryStore);
  });

  afterEach(() => controller.verify());

  it('loads inventory with the low stock filter', () => {
    store.load(true);
    const request = controller.expectOne(
      (req) => req.url === `${environment.apiUrl}/inventory`,
    );
    expect(request.request.params.get('lowStockOnly')).toBe('true');
    request.flush(MOCK_INVENTORY);

    expect(store.items()).toEqual(MOCK_INVENTORY);
    expect(store.loading()).toBe(false);
  });

  it('restocks an ingredient and replaces it in state', () => {
    store.load();
    controller.expectOne((req) => req.url === `${environment.apiUrl}/inventory`).flush(MOCK_INVENTORY);

    const item = MOCK_INVENTORY[0];
    const updated = { ...item, availableQuantity: 2200, lowStock: false };
    store.restock(item.ingredientId, 1000);
    expect(store.restockingIds()).toContain(item.ingredientId);

    controller
      .expectOne(`${environment.apiUrl}/inventory/${item.ingredientId}`)
      .flush(updated);

    expect(store.items()[0]).toEqual(updated);
    expect(store.restockingIds()).toEqual([]);
  });
});
