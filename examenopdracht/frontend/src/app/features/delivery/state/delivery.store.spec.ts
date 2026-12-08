import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { createMockRuns } from '../../../testing/mock-data';
import { DeliveryStore } from './delivery.store';

describe('DeliveryStore', () => {
  let controller: HttpTestingController;
  let store: InstanceType<typeof DeliveryStore>;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    controller = TestBed.inject(HttpTestingController);
    store = TestBed.inject(DeliveryStore);
  });

  afterEach(() => controller.verify());

  it('loads the driver runs', () => {
    const runs = createMockRuns();

    store.load();
    controller.expectOne(`${environment.apiUrl}/deliveries`).flush(runs);

    expect(store.runs()).toEqual(runs);
    expect(store.loading()).toBe(false);
  });

  it('updates a stop status in the loaded run', () => {
    const runs = createMockRuns();
    store.load();
    controller.expectOne(`${environment.apiUrl}/deliveries`).flush(runs);

    const stop = runs[0].stops[0];
    const updated = { ...stop, status: 'IN_DELIVERY' as const };
    store.updateStatus(stop.id, 'IN_DELIVERY');
    expect(store.updatingIds()).toContain(stop.id);

    controller.expectOne(`${environment.apiUrl}/deliveries/${stop.id}/status`).flush(updated);

    expect(store.runs()[0].stops[0].status).toBe('IN_DELIVERY');
    expect(store.updatingIds()).toEqual([]);
  });
});
