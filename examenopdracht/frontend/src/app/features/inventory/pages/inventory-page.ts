import { Component, inject, OnInit } from '@angular/core';
import { AppShell } from '../../../shared/layout/app-shell';
import { InventoryStore } from '../state/inventory.store';

@Component({
  selector: 'app-inventory-page',
  imports: [AppShell],
  templateUrl: './inventory-page.html',
  styleUrl: './inventory-page.css',
})
export class InventoryPage implements OnInit {
  readonly inventory = inject(InventoryStore);

  ngOnInit(): void {
    this.inventory.load();
  }

  loadAll(): void {
    this.inventory.load(false);
  }

  restock(ingredientId: string, quantity: string): void {
    this.inventory.restock(ingredientId, Number(quantity));
  }
}
