import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import {
  AbstractControl,
  FormArray,
  FormControl,
  FormGroup,
  NonNullableFormBuilder,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AppShell } from '../../../shared/layout/app-shell';
import { toApiError } from '../../../shared/utils/api-error.utils';
import { currentWeekStart } from '../../../shared/utils/date.utils';
import { ApiError, IngredientUnit, Recipe, RecipeWrite } from '../../../shared/models/models';
import { RecipeService } from '../data-access/recipe.service';

type IngredientForm = FormGroup<{
  name: FormControl<string>;
  quantity: FormControl<number>;
  unit: FormControl<IngredientUnit>;
}>;

const mondayValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
  const value = control.value as string;
  if (!value) return null;

  const [year, month, day] = value.split('-').map(Number);
  const date = new Date(year, month - 1, day);
  const validDate = date.getFullYear() === year &&
    date.getMonth() === month - 1 &&
    date.getDate() === day;
  return validDate && date.getDay() === 1 ? null : { monday: true };
};

function listFromInput(value: string): string[] {
  return value.split(',').map((item) => item.trim()).filter(Boolean);
}

@Component({
  selector: 'app-recipe-editor-page',
  imports: [AppShell, RouterLink, ReactiveFormsModule],
  templateUrl: './recipe-editor-page.html',
  styleUrl: './recipe-editor-page.css',
})
export class RecipeEditorPage implements OnInit {
  private readonly formBuilder = inject(NonNullableFormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly recipesApi = inject(RecipeService);

  readonly recipeId = this.route.snapshot.paramMap.get('id');
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly error = signal<ApiError | null>(null);

  readonly form = this.formBuilder.group({
    name: ['', Validators.required],
    description: [''],
    image: [''],
    category: ['', Validators.required],
    prepTimeMinutes: [30, [Validators.required, Validators.min(1)]],
    servings: [2, [Validators.required, Validators.min(1)]],
    allergens: [''],
    tags: [''],
    weekStartDate: [
      this.route.snapshot.queryParamMap.get('weekStartDate') ?? currentWeekStart(),
      [Validators.required, mondayValidator],
    ],
    ingredients: this.formBuilder.array<IngredientForm>(
      [this.createIngredient()],
      Validators.minLength(1),
    ),
  });

  get ingredients(): FormArray<IngredientForm> {
    return this.form.controls.ingredients;
  }

  ngOnInit(): void {
    if (this.recipeId) this.loadRecipe(this.recipeId);
  }

  addIngredient(): void {
    this.ingredients.push(this.createIngredient());
  }

  removeIngredient(index: number): void {
    if (this.ingredients.length > 1) this.ingredients.removeAt(index);
  }

  submit(): void {
    this.error.set(null);
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const values = this.form.getRawValue();
    const request: RecipeWrite = {
      ...values,
      allergens: listFromInput(values.allergens),
      tags: listFromInput(values.tags),
    };

    this.saving.set(true);
    const operation = this.recipeId
      ? this.recipesApi.replaceRecipe(this.recipeId, request)
      : this.recipesApi.createRecipe(request);

    operation.subscribe({
      next: (recipe) => {
        this.saving.set(false);
        void this.router.navigate(['/recipes/manage'], {
          queryParams: { weekStartDate: recipe.weekStartDate },
        });
      },
      error: (error: HttpErrorResponse) => {
        this.error.set(toApiError(error, 'Het recept kon niet worden opgeslagen.'));
        this.saving.set(false);
      },
    });
  }

  private loadRecipe(id: string): void {
    this.loading.set(true);
    this.recipesApi.getRecipe(id).subscribe({
      next: (recipe) => {
        this.populateForm(recipe);
        this.loading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.error.set(toApiError(error, 'Het recept kon niet worden opgehaald.'));
        this.loading.set(false);
      },
    });
  }

  private populateForm(recipe: Recipe): void {
    this.form.patchValue({
      name: recipe.name,
      description: recipe.description,
      image: recipe.image,
      category: recipe.category,
      prepTimeMinutes: recipe.prepTimeMinutes,
      servings: recipe.servings,
      allergens: recipe.allergens.join(', '),
      tags: recipe.tags.join(', '),
      weekStartDate: recipe.weekStartDate,
    });
    this.ingredients.clear();
    for (const ingredient of recipe.ingredients) {
      this.ingredients.push(
        this.formBuilder.group({
          name: [ingredient.name, Validators.required],
          quantity: [ingredient.quantity, [Validators.required, Validators.min(0.01)]],
          unit: [ingredient.unit],
        }),
      );
    }
  }

  private createIngredient(): IngredientForm {
    return this.formBuilder.group({
      name: ['', Validators.required],
      quantity: [1, [Validators.required, Validators.min(0.01)]],
      unit: ['g' as IngredientUnit],
    });
  }
}
