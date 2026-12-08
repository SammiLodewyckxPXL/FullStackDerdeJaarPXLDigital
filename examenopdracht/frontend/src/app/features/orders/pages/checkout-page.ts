import { Component, inject, OnInit } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AppShell } from '../../../shared/layout/app-shell';
import { AddressField, CheckoutStore } from '../state/checkout.store';
import { MenuStore } from '../../menu/state/menu.store';

@Component({
  selector: 'app-checkout-page',
  imports: [AppShell, RouterLink],
  templateUrl: './checkout-page.html',
  styleUrl: './checkout-page.css',
})
export class CheckoutPage implements OnInit {
  readonly menu = inject(MenuStore);
  readonly checkout = inject(CheckoutStore);
  private readonly router = inject(Router);

  ngOnInit(): void {
    if (this.menu.selectedCount() > 0) this.checkout.loadSlots();
  }

  setPostalCode(value: string): void {
    this.checkout.setPostalCode(value);
  }

  setDeliveryDate(value: string): void {
    this.checkout.setDeliveryDate(value);
  }

  setPersonCount(value: string): void {
    this.checkout.setPersonCount(Number(value));
  }

  setAddress(field: AddressField, value: string): void {
    this.checkout.setAddressField(field, value);
  }

  refreshSlots(): void {
    this.checkout.loadSlots();
  }

  submit(): void {
    this.checkout.submitOrder(this.menu.selectedRecipeIds(), (order) => {
      this.menu.clearSelection();
      void this.router.navigate(['/orders', order.id]);
    });
  }
}
