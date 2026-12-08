import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../../environments/environment';
import { Recipe, RecipeWrite } from '../../../shared/models/models';

@Injectable({ providedIn: 'root' })
export class RecipeService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/recipes`;

  getWeeklyRecipes(weekStartDate?: string): Observable<Recipe[]> {
    let params = new HttpParams();
    if (weekStartDate) params = params.set('weekStartDate', weekStartDate);

    return this.http.get<Recipe[]>(this.baseUrl, { params });
  }

  getRecipe(id: string): Observable<Recipe> {
    return this.http.get<Recipe>(`${this.baseUrl}/${id}`);
  }

  createRecipe(recipe: RecipeWrite): Observable<Recipe> {
    return this.http.post<Recipe>(this.baseUrl, recipe);
  }

  replaceRecipe(id: string, recipe: RecipeWrite): Observable<Recipe> {
    return this.http.put<Recipe>(`${this.baseUrl}/${id}`, recipe);
  }
}
