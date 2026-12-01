import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../environments/environment';
import {
  DeliveryRun,
  DeliverySlot,
  DeliveryStatusUpdate,
  DeliveryStop,
  InventoryItem,
  RestockRequest,
} from './models';

@Injectable({ providedIn: 'root' })
export class DeliveryService {
  private readonly http = inject(HttpClient);

  getAvailableSlots(postalCode: string, date: string): Observable<DeliverySlot[]> {
    const params = new HttpParams().set('postalCode', postalCode).set('date', date);
    return this.http.get<DeliverySlot[]>(`${environment.apiUrl}/deliveries/slots`, { params });
  }

  getMyRuns(): Observable<DeliveryRun[]> {
    return this.http.get<DeliveryRun[]>(`${environment.apiUrl}/deliveries`);
  }

  updateStopStatus(id: string, status: DeliveryStatusUpdate): Observable<DeliveryStop> {
    return this.http.patch<DeliveryStop>(
      `${environment.apiUrl}/deliveries/${id}/status`,
      status,
    );
  }
}

@Injectable({ providedIn: 'root' })
export class InventoryService {
  private readonly http = inject(HttpClient);

  getInventory(lowStockOnly = false): Observable<InventoryItem[]> {
    const params = new HttpParams().set('lowStockOnly', lowStockOnly);
    return this.http.get<InventoryItem[]>(`${environment.apiUrl}/inventory`, { params });
  }

  restock(ingredientId: string, request: RestockRequest): Observable<InventoryItem> {
    return this.http.patch<InventoryItem>(
      `${environment.apiUrl}/inventory/${ingredientId}`,
      request,
    );
  }
}
