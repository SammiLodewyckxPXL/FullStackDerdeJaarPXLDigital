import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { InventoryItem, RestockRequest } from '../../../shared/models/models';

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
