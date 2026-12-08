import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { AppShell } from '../../../shared/layout/app-shell';
import { toApiError } from '../../../shared/utils/api-error.utils';
import { currentWeekStart } from '../../../shared/utils/date.utils';
import { ApiError, Recipe } from '../../../shared/models/models';
import { RecipeService } from '../data-access/recipe.service';

function isMonday(value: string): boolean {
  const [year, month, day] = value.split('-').map(Number);
  const date = new Date(year, month - 1, day);
  return date.getFullYear() === year && date.getMonth() === month - 1 &&
    date.getDate() === day && date.getDay() === 1;
}

@Component({
  selector: 'app-recipe-management-page',
  imports: [AppShell, RouterLink],
  templateUrl: './recipe-management-page.html',
  styleUrl: './recipe-management-page.css',
})
export class RecipeManagementPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly recipesApi = inject(RecipeService);

  readonly weekStartDate = signal(currentWeekStart());
  readonly recipes = signal<Recipe[]>([]);
  readonly loading = signal(false);
  readonly error = signal<ApiError | null>(null);
  readonly weekError = signal('');

  ngOnInit(): void {
    const requestedWeek = this.route.snapshot.queryParamMap.get('weekStartDate');
    const weekStartDate = requestedWeek && isMonday(requestedWeek) ? requestedWeek : currentWeekStart();
    this.weekStartDate.set(weekStartDate);
    this.loadWeek();
  }

  changeWeek(value: string): void {
    this.weekError.set('');
    if (!isMonday(value)) {
      this.weekError.set('Kies een maandag als startdatum van de week.');
      return;
    }

    this.weekStartDate.set(value);
    this.loadWeek();
  }

  private loadWeek(): void {
    this.loading.set(true);
    this.error.set(null);
    this.recipesApi.getWeeklyRecipes(this.weekStartDate()).subscribe({
      next: (recipes) => {
        this.recipes.set(recipes);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.error.set(toApiError(error, 'De recepten konden niet worden opgehaald.'));
        this.loading.set(false);
      },
    });
  }
}
