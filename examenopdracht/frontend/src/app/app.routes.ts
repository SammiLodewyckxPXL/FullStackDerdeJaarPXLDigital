import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { CheckoutPage } from './features/orders/pages/checkout-page';
import { DeliveryPage } from './features/delivery/pages/delivery-page';
import { InventoryPage } from './features/inventory/pages/inventory-page';
import { LoginPage } from './features/auth/pages/login-page';
import { MenuPage } from './features/menu/pages/menu-page';
import { OrderDetailPage } from './features/orders/pages/order-detail-page';
import { OrdersPage } from './features/orders/pages/orders-page';
import { RecipeEditorPage } from './features/menu/pages/recipe-editor-page';
import { RecipeManagementPage } from './features/menu/pages/recipe-management-page';
import { WelcomePage } from './features/welcome/welcome-page';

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
    path: 'recipes/manage',
    component: RecipeManagementPage,
    canActivate: [authGuard],
    data: { roles: ['MEDEWERKER'] },
  },
  {
    path: 'recipes/manage/new',
    component: RecipeEditorPage,
    canActivate: [authGuard],
    data: { roles: ['MEDEWERKER'] },
  },
  {
    path: 'recipes/manage/:id/edit',
    component: RecipeEditorPage,
    canActivate: [authGuard],
    data: { roles: ['MEDEWERKER'] },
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
