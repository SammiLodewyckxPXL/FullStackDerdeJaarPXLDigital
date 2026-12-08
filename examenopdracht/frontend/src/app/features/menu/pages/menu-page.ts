import { Component, inject } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { AppShell } from '../../../shared/layout/app-shell';
import { formatLongDate } from '../../../shared/utils/date.utils';
import { MenuStore } from '../state/menu.store';

@Component({
  selector: 'app-menu-page',
  imports: [AppShell, RouterLink],
  templateUrl: './menu-page.html',
  styleUrl: './menu-page.css',
})
export class MenuPage {
  readonly menu = inject(MenuStore);
  private readonly router = inject(Router);

  readonly weekLabel = formatLongDate(this.menu.weekStartDate());

  setSearch(value: string): void {
    this.menu.setSearch(value);
  }

  setCategory(value: string): void {
    this.menu.setCategory(value);
  }

  toggleRecipe(id: string): void {
    this.menu.toggleRecipe(id);
  }

  goToCheckout(): void {
    void this.router.navigate(['/checkout']);
  }
}
