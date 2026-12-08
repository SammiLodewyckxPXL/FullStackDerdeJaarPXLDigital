import { Component, inject, OnInit } from '@angular/core';
import { AppShell } from '../../../shared/layout/app-shell';
import { DeliveryStore } from '../state/delivery.store';

@Component({
  selector: 'app-delivery-page',
  imports: [AppShell],
  templateUrl: './delivery-page.html',
  styleUrl: './delivery-page.css',
})
export class DeliveryPage implements OnInit {
  readonly deliveries = inject(DeliveryStore);

  ngOnInit(): void {
    this.deliveries.load();
  }

  setUnderway(stopId: string): void {
    this.deliveries.updateStatus(stopId, 'IN_DELIVERY');
  }

  setDelivered(stopId: string): void {
    this.deliveries.updateStatus(stopId, 'DELIVERED');
  }
}
