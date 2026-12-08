import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../../../environments/environment';
import { MOCK_RECIPES } from '../../../testing/mock-data';
import { MenuStore } from './menu.store';

describe('MenuStore', () => {
  let controller: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    controller = TestBed.inject(HttpTestingController);
  });

  afterEach(() => controller.verify());

  function loadRecipes(): InstanceType<typeof MenuStore> {
    const store = TestBed.inject(MenuStore);
    const request = controller.expectOne((req) => req.url === `${environment.apiUrl}/recipes`);
    request.flush(MOCK_RECIPES);
    return store;
  }

  it('loads the weekly menu and derives categories', () => {
    const store = loadRecipes();

    expect(store.recipes().length).toBe(MOCK_RECIPES.length);
    expect(store.loading()).toBe(false);
    expect(store.error()).toBeNull();
    expect(store.categories()).toContain('Vegetarisch');
    expect(store.categories()).toContain('Vis');
  });

  it('filters recipes by search and category', () => {
    const store = loadRecipes();

    store.setSearch('zalm');
    expect(store.visibleRecipes().map((recipe) => recipe.name)).toEqual(['Gebakken zalm']);

    store.setSearch('');
    store.setCategory('Vlees');
    expect(store.visibleRecipes().map((recipe) => recipe.name)).toEqual(['Kip met rozemarijn']);
  });

  it('tracks and clears the selected recipes', () => {
    const store = loadRecipes();
    const id = MOCK_RECIPES[0].id;

    store.toggleRecipe(id);
    expect(store.selectedRecipeIds()).toEqual([id]);
    expect(store.selectedRecipes()[0].name).toBe(MOCK_RECIPES[0].name);
    expect(store.selectedCount()).toBe(1);

    store.toggleRecipe(id);
    expect(store.selectedCount()).toBe(0);

    store.toggleRecipe(id);
    store.clearSelection();
    expect(store.selectedRecipeIds()).toEqual([]);
  });

  it('stores an ApiError when loading fails', () => {
    const store = TestBed.inject(MenuStore);
    const request = controller.expectOne((req) => req.url === `${environment.apiUrl}/recipes`);
    request.flush({ code: 'DEPENDENCY_UNAVAILABLE', message: 'Niet bereikbaar' }, { status: 503, statusText: 'Unavailable' });

    expect(store.loading()).toBe(false);
    expect(store.error()?.code).toBe('DEPENDENCY_UNAVAILABLE');
  });
});
