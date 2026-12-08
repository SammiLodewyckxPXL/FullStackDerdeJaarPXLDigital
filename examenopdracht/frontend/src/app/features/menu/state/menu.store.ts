import { computed, inject } from '@angular/core';
import { patchState, signalStore, withComputed, withHooks, withMethods, withState } from '@ngrx/signals';
import { toApiError } from '../../../shared/utils/api-error.utils';
import { currentWeekStart } from '../../../shared/utils/date.utils';
import { ApiError, Recipe } from '../../../shared/models/models';
import { RecipeService } from '../data-access/recipe.service';

interface MenuState {
  recipes: Recipe[];
  loading: boolean;
  error: ApiError | null;
  search: string;
  category: string;
  selectedRecipeIds: string[];
  weekStartDate: string;
}

function initialState(): MenuState {
  return {
    recipes: [],
    loading: false,
    error: null,
    search: '',
    category: 'Alles',
    selectedRecipeIds: [],
    weekStartDate: currentWeekStart(),
  };
}

export const MenuStore = signalStore(
  { providedIn: 'root' },
  withState<MenuState>(initialState()),
  withComputed(({ recipes, search, category, selectedRecipeIds }) => ({
    categories: computed(() => ['Alles', ...new Set(recipes().map((recipe) => recipe.category))]),
    visibleRecipes: computed(() =>
      recipes().filter((recipe) => {
        const categoryMatch = category() === 'Alles' || recipe.category === category();
        const needle = search().trim().toLowerCase();
        const searchMatch =
          !needle ||
          `${recipe.name} ${recipe.description} ${recipe.category} ${recipe.tags.join(' ')} ${recipe.allergens.join(' ')}`
            .toLowerCase()
            .includes(needle);
        return categoryMatch && searchMatch;
      }),
    ),
    selectedRecipes: computed(() =>
      recipes().filter((recipe) => selectedRecipeIds().includes(recipe.id)),
    ),
    selectedCount: computed(() => selectedRecipeIds().length),
  })),
  withMethods((store, recipesApi = inject(RecipeService)) => ({
    load(weekStartDate = store.weekStartDate()): void {
      patchState(store, { loading: true, error: null });
      recipesApi.getWeeklyRecipes(weekStartDate).subscribe({
        next: (recipes) => patchState(store, { recipes, loading: false }),
        error: (error) =>
          patchState(store, {
            loading: false,
            error: toApiError(error, 'Het weekmenu kon niet worden opgehaald.'),
          }),
      });
    },
    setSearch(search: string): void {
      patchState(store, { search });
    },
    setCategory(category: string): void {
      patchState(store, { category });
    },
    toggleRecipe(id: string): void {
      const selected = store.selectedRecipeIds();
      patchState(store, {
        selectedRecipeIds: selected.includes(id)
          ? selected.filter((item) => item !== id)
          : [...selected, id],
      });
    },
    clearSelection(): void {
      patchState(store, { selectedRecipeIds: [] });
    },
    reset(): void {
      patchState(store, initialState());
    },
  })),
  withHooks({
    onInit(store) {
      store.load();
    },
  }),
);
