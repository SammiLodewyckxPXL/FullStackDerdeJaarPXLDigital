import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import {
  DeliveryRun,
  DeliverySlot,
  DeliveryStatusUpdate,
  DeliveryStop,
} from '../../../shared/models/models';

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
