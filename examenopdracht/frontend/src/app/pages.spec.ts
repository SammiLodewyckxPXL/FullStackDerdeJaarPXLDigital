import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { environment } from '../environments/environment';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';
import { CheckoutPage } from './checkout-page';
import { DeliveryPage } from './delivery-page';
import { InventoryPage } from './inventory-page';
import { LoginPage } from './login-page';
import { MenuPage } from './menu-page';
import { MOCK_RECIPES, resetMockData } from './mock-data';
import { mockApiInterceptor } from './mock-api.interceptor';
import { OrderDetailPage } from './order-detail-page';
import { OrdersPage } from './orders-page';
import { routes } from './app.routes';
import { vi } from 'vitest';
import { MenuStore } from './stores/menu.store';
import { WelcomePage } from './welcome-page';

function configure(roleIndex = 0): void {
  TestBed.configureTestingModule({
    providers: [
      provideRouter(routes),
      provideHttpClient(withInterceptors([authInterceptor, mockApiInterceptor])),
      provideHttpClientTesting(),
    ],
  });
  TestBed.inject(AuthService).signIn(environment.demoUsers[roleIndex]);
}

function text(fixture: ComponentFixture<unknown>): string {
  return (fixture.nativeElement as HTMLElement).textContent ?? '';
}

describe('customer pages', () => {
  beforeEach(() => resetMockData());

  it('logs in with the selected demo user', () => {
    sessionStorage.clear();
    configure();
    const router = TestBed.inject(Router);
    const navigate = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    const fixture = TestBed.createComponent(LoginPage);
    fixture.detectChanges();
    fixture.componentInstance.enter(environment.demoUsers[0]);

    expect(TestBed.inject(AuthService).role()).toBe('KLANT');
    expect(navigate).toHaveBeenCalledWith(['/welcome']);
    expect(text(fixture)).toContain('Jamie Vermeulen');
  });

  it('shows role-specific navigation on the welcome page', () => {
    configure();
    const fixture = TestBed.createComponent(WelcomePage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Welkom terug');
    expect(text(fixture)).toContain('Weekmenu');
    expect(text(fixture)).toContain('Mijn bestellingen');
    expect(text(fixture)).toContain('Terug naar welkom');
  });

  it('renders the weekly menu and recipe details', () => {
    configure();
    const fixture = TestBed.createComponent(MenuPage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Wat eten we');
    expect(text(fixture)).toContain(MOCK_RECIPES[0].name);
    expect(text(fixture)).toContain('ALLERGENEN');
    expect((fixture.nativeElement as HTMLElement).querySelectorAll('.recipe-card').length).toBe(
      MOCK_RECIPES.length,
    );
  });

  it('renders checkout with slots for a selected recipe', () => {
    configure();
    TestBed.inject(MenuStore).toggleRecipe(MOCK_RECIPES[0].id);

    const fixture = TestBed.createComponent(CheckoutPage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Stel je box samen');
    expect(text(fixture)).toContain('Beschikbare leverslots');
    expect((fixture.nativeElement as HTMLElement).querySelectorAll('.slot').length).toBeGreaterThan(0);
  });

  it('renders orders and their statuses', () => {
    configure();
    const fixture = TestBed.createComponent(OrdersPage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Mijn bestellingen');
    expect(text(fixture)).toContain('CONFIRMED');
    expect(text(fixture)).toContain('Annuleer bestelling');
  });

  it('renders an empty order detail state for a missing id', () => {
    configure();
    const fixture = TestBed.createComponent(OrderDetailPage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Bestellingsdetails');
    expect(text(fixture)).toContain('Geen bestelling gevonden');
  });

  it('renders inventory for a medewerker', () => {
    configure(1);
    const fixture = TestBed.createComponent(InventoryPage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Voorraad');
    expect(text(fixture)).toContain('Pasta');
    expect(text(fixture)).toContain('Aanvullen');
  });

  it('renders delivery runs for a chauffeur', () => {
    configure(2);
    const fixture = TestBed.createComponent(DeliveryPage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Leveringen');
    expect(text(fixture)).toContain('Jamie Vermeulen');
    expect(text(fixture)).toContain('Onderweg');
  });
});
