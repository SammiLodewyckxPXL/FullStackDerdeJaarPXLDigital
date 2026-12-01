import { Routes } from '@angular/router';
import { authGuard } from './auth.guard';
import { CheckoutPage } from './checkout-page';
import { DeliveryPage } from './delivery-page';
import { InventoryPage } from './inventory-page';
import { LoginPage } from './login-page';
import { MenuPage } from './menu-page';
import { OrderDetailPage } from './order-detail-page';
import { OrdersPage } from './orders-page';
import { WelcomePage } from './welcome-page';

export const routes: Routes = [
  { path: 'login', component: LoginPage },
  { path: 'welcome', component: WelcomePage, canActivate: [authGuard] },
  {
    path: 'menu',
    component: MenuPage,
    canActivate: [authGuard],
    data: { roles: ['KLANT', 'MEDEWERKER'] },
  },
  {
    path: 'checkout',
    component: CheckoutPage,
    canActivate: [authGuard],
    data: { roles: ['KLANT'] },
  },
  {
    path: 'orders',
    component: OrdersPage,
    canActivate: [authGuard],
    data: { roles: ['KLANT'] },
  },
  {
    path: 'orders/:id',
    component: OrderDetailPage,
    canActivate: [authGuard],
    data: { roles: ['KLANT'] },
  },
  {
    path: 'inventory',
    component: InventoryPage,
    canActivate: [authGuard],
    data: { roles: ['MEDEWERKER'] },
  },
  {
    path: 'deliveries',
    component: DeliveryPage,
    canActivate: [authGuard],
    data: { roles: ['CHAUFFEUR'] },
  },
  { path: '', pathMatch: 'full', redirectTo: 'welcome' },
  { path: '**', redirectTo: 'welcome' },
];
