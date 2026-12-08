import { Component, inject, OnInit } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AppShell } from '../../../shared/layout/app-shell';
import { formatDateTime } from '../../../shared/utils/date.utils';
import { OrderStatus } from '../../../shared/models/models';
import { canCancelOrder, OrdersStore } from '../state/orders.store';

@Component({
  selector: 'app-order-detail-page',
  imports: [AppShell, RouterLink],
  templateUrl: './order-detail-page.html',
  styleUrl: './order-detail-page.css',
})
export class OrderDetailPage implements OnInit {
  readonly orders = inject(OrdersStore);
  readonly formatDateTime = formatDateTime;
  readonly canCancel = canCancelOrder;
  readonly orderId = inject(ActivatedRoute).snapshot.paramMap.get('id') ?? '';

  ngOnInit(): void {
    if (this.orderId) this.orders.loadOne(this.orderId);
  }

  statusClass(status: OrderStatus): string {
    if (status === 'CANCELLED') return 'danger';
    if (status === 'IN_DELIVERY') return 'warn';
    if (status === 'DELIVERED') return 'neutral';
    return '';
  }

  cancel(): void {
    if (this.orderId) this.orders.cancel(this.orderId);
  }
}
