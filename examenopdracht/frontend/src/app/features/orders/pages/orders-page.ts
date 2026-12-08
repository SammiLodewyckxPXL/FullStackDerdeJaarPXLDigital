import { Component, inject, OnInit } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AppShell } from '../../../shared/layout/app-shell';
import { formatDateTime } from '../../../shared/utils/date.utils';
import { OrderStatus } from '../../../shared/models/models';
import { canCancelOrder, OrdersStore } from '../state/orders.store';

@Component({
  selector: 'app-orders-page',
  imports: [AppShell, RouterLink],
  templateUrl: './orders-page.html',
  styleUrl: './orders-page.css',
})
export class OrdersPage implements OnInit {
  readonly orders = inject(OrdersStore);
  readonly formatDateTime = formatDateTime;
  readonly canCancel = canCancelOrder;

  ngOnInit(): void {
    this.orders.load();
  }

  statusClass(status: OrderStatus): string {
    if (status === 'CANCELLED') return 'danger';
    if (status === 'IN_DELIVERY') return 'warn';
    if (status === 'DELIVERED') return 'neutral';
    return '';
  }

  cancel(id: string): void {
    this.orders.cancel(id);
  }
}
