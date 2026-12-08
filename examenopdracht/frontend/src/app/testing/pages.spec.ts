import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { environment } from '../../environments/environment';
import { authInterceptor } from '../core/auth/auth.interceptor';
import { AuthService } from '../core/auth/auth.service';
import { CheckoutPage } from '../features/orders/pages/checkout-page';
import { DeliveryPage } from '../features/delivery/pages/delivery-page';
import { InventoryPage } from '../features/inventory/pages/inventory-page';
import { LoginPage } from '../features/auth/pages/login-page';
import { MenuPage } from '../features/menu/pages/menu-page';
import { MOCK_RECIPES, resetMockData } from './mock-data';
import { mockApiInterceptor } from './mock-api.interceptor';
import { OrderDetailPage } from '../features/orders/pages/order-detail-page';
import { OrdersPage } from '../features/orders/pages/orders-page';
import { routes } from '../app.routes';
import { vi } from 'vitest';
import { MenuStore } from '../features/menu/state/menu.store';
import { WelcomePage } from '../features/welcome/welcome-page';
import { RecipeEditorPage } from '../features/menu/pages/recipe-editor-page';
import { RecipeManagementPage } from '../features/menu/pages/recipe-management-page';
import { RecipeService } from '../features/menu/data-access/recipe.service';
import { currentWeekStart } from '../shared/utils/date.utils';
import { of } from 'rxjs';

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

  it('lets a medewerker browse recipes for a week and open recipe management', () => {
    configure(1);
    vi.spyOn(TestBed.inject(RecipeService), 'getWeeklyRecipes').mockReturnValue(of(MOCK_RECIPES));

    const fixture = TestBed.createComponent(RecipeManagementPage);
    fixture.detectChanges();

    expect(text(fixture)).toContain('Recepten beheren');
    expect(text(fixture)).toContain('Nieuw recept');
    expect(text(fixture)).toContain('Pas aan');
    expect((fixture.nativeElement as HTMLElement).querySelectorAll('.recipe-row').length).toBe(
      MOCK_RECIPES.length,
    );
  });

  it('submits a valid new recipe with ingredient and list values', () => {
    configure(1);
    const recipeService = TestBed.inject(RecipeService);
    vi.spyOn(recipeService, 'createRecipe').mockReturnValue(of(MOCK_RECIPES[0]));
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);

    const fixture = TestBed.createComponent(RecipeEditorPage);
    fixture.detectChanges();
    const editor = fixture.componentInstance;
    editor.form.patchValue({
      name: 'Nieuwe pasta',
      description: 'Met verse kruiden.',
      category: 'Vegetarisch',
      allergens: 'gluten, melk',
      tags: 'snel, favoriet',
      weekStartDate: currentWeekStart(),
    });
    editor.ingredients.at(0).setValue({ name: 'Pasta', quantity: 200, unit: 'g' });

    editor.submit();

    expect(recipeService.createRecipe).toHaveBeenCalledWith(
      expect.objectContaining({
        name: 'Nieuwe pasta',
        allergens: ['gluten', 'melk'],
        tags: ['snel', 'favoriet'],
        ingredients: [{ name: 'Pasta', quantity: 200, unit: 'g' }],
      }),
    );
    expect(navigate).toHaveBeenCalledWith(['/recipes/manage'], {
      queryParams: { weekStartDate: MOCK_RECIPES[0].weekStartDate },
    });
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
