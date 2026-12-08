import {
  HttpErrorResponse,
  HttpEvent,
  HttpInterceptorFn,
  HttpRequest,
  HttpResponse,
} from '@angular/common/http';
import { Observable, of, throwError } from 'rxjs';
import { environment } from '../../environments/environment';
import { MOCK_INVENTORY, MOCK_ORDERS, MOCK_RECIPES, MOCK_RUNS, MOCK_SLOTS } from './mock-data';
import {
  ApiError,
  DeliverySlot,
  DeliveryStatusUpdate,
  Order,
  OrderCreate,
  Recipe,
  RecipeIngredient,
  RecipeWrite,
  RestockRequest,
} from '../shared/models/models';

const apiBase = new URL(environment.apiUrl).pathname.replace(/\/$/, '');

function clone<T>(value: T): T {
  return JSON.parse(JSON.stringify(value)) as T;
}

function uuid(): string {
  const generated = globalThis.crypto?.randomUUID?.();
  if (generated) return generated;

  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (char) => {
    const random = Math.floor(Math.random() * 16);
    const digit = char === 'x' ? random : (random & 0x3) | 0x8;
    return digit.toString(16);
  });
}

function ok(request: HttpRequest<unknown>, body: unknown, status = 200): Observable<HttpEvent<unknown>> {
  return of(
    new HttpResponse({
      status,
      body: clone(body),
      url: request.urlWithParams,
    }),
  );
}

function fail(
  request: HttpRequest<unknown>,
  status: number,
  code: string,
  message: string,
): Observable<HttpEvent<unknown>> {
  const error: ApiError = {
    code,
    message,
    status,
    path: new URL(request.urlWithParams).pathname,
    timestamp: new Date().toISOString(),
    traceId: 'mock-trace-id',
    details: [],
  };

  return throwError(
    () =>
      new HttpErrorResponse({
        status,
        error,
        url: request.urlWithParams,
      }),
  );
}

function findSlot(id: string): DeliverySlot | undefined {
  return MOCK_SLOTS.find((slot) => slot.id === id);
}

function toRecipeIngredients(recipe: RecipeWrite): RecipeIngredient[] {
  return recipe.ingredients.map((ingredient) => ({ ingredientId: uuid(), ...ingredient }));
}

export const mockApiInterceptor: HttpInterceptorFn = (request, next) => {
  if (!environment.useMockBackend || !request.url.startsWith(environment.apiUrl)) {
    return next(request);
  }

  const url = new URL(request.urlWithParams);
  const path = url.pathname.startsWith(apiBase)
    ? url.pathname.slice(apiBase.length)
    : url.pathname;
  const parts = path.split('/').filter(Boolean);
  const method = request.method.toUpperCase();
  const role = request.headers.get('X-ROLE');
  const user = request.headers.get('X-USER');
  const [resource, id, action] = parts;

  if (resource === 'recipes') {
    if (!role || (role !== 'KLANT' && role !== 'MEDEWERKER')) {
      return fail(request, 403, 'FORBIDDEN', 'Deze rol mag recepten niet bekijken.');
    }

    if (method === 'GET' && parts.length === 1) {
      return ok(request, MOCK_RECIPES);
    }

    if (method === 'GET' && parts.length === 2) {
      const recipe = MOCK_RECIPES.find((item) => item.id === id);
      return recipe ? ok(request, recipe) : fail(request, 404, 'RESOURCE_NOT_FOUND', 'Recept niet gevonden.');
    }

    if (method === 'POST' && parts.length === 1) {
      if (role !== 'MEDEWERKER') {
        return fail(request, 403, 'FORBIDDEN', 'Alleen medewerkers kunnen recepten toevoegen.');
      }
      const body = request.body as RecipeWrite;
      const recipe: Recipe = {
        id: uuid(),
        ...body,
        ingredients: toRecipeIngredients(body),
      };
      MOCK_RECIPES.unshift(recipe);
      return ok(request, recipe, 201);
    }

    if (method === 'PUT' && parts.length === 2) {
      if (role !== 'MEDEWERKER') {
        return fail(request, 403, 'FORBIDDEN', 'Alleen medewerkers kunnen recepten aanpassen.');
      }
      const index = MOCK_RECIPES.findIndex((item) => item.id === id);
      if (index < 0) return fail(request, 404, 'RESOURCE_NOT_FOUND', 'Recept niet gevonden.');
      const body = request.body as RecipeWrite;
      const recipe: Recipe = {
        id,
        ...body,
        ingredients: toRecipeIngredients(body),
      };
      MOCK_RECIPES[index] = recipe;
      return ok(request, recipe);
    }
  }

  if (resource === 'orders') {
    if (!user || !role) {
      return fail(request, 401, 'USER_CONTEXT_REQUIRED', 'Gebruikerscontext ontbreekt.');
    }
    if (role !== 'KLANT') {
      return fail(request, 403, 'FORBIDDEN', 'Alleen klanten kunnen bestellingen bekijken.');
    }

    if (method === 'GET' && parts.length === 1) {
      return ok(request, MOCK_ORDERS.filter((order) => order.customerId === user));
    }

    if (method === 'GET' && parts.length === 2) {
      const order = MOCK_ORDERS.find((item) => item.id === id && item.customerId === user);
      return order ? ok(request, order) : fail(request, 404, 'RESOURCE_NOT_FOUND', 'Bestelling niet gevonden.');
    }

    if (method === 'POST' && parts.length === 1) {
      const body = request.body as OrderCreate;
      if (!body?.recipeIds?.length || !body.personCount || !body.deliverySlotId || !body.deliveryAddress) {
        return fail(request, 400, 'VALIDATION_ERROR', 'De bestelling is onvolledig.');
      }

      const slot = findSlot(body.deliverySlotId);
      if (!slot) {
        return fail(request, 404, 'RESOURCE_NOT_FOUND', 'Leverslot niet gevonden.');
      }
      if (slot.availableCapacity <= 0) {
        return fail(request, 409, 'DELIVERY_SLOT_FULL', 'Dit leverslot is vol.');
      }

      const orderLines = body.recipeIds.map((recipeId) => {
        const recipe = MOCK_RECIPES.find((item) => item.id === recipeId);
        if (!recipe) {
          throw new Error(`Onbekend recept: ${recipeId}`);
        }
        return {
          recipeId,
          recipeName: recipe.name,
          recipeServings: recipe.servings,
        };
      });

      const now = new Date().toISOString();
      const order: Order = {
        id: uuid(),
        customerId: user,
        status: 'CONFIRMED',
        orderLines,
        personCount: body.personCount,
        deliverySlotId: body.deliverySlotId,
        deliveryAddress: body.deliveryAddress,
        createdAt: now,
        updatedAt: now,
      };

      slot.availableCapacity -= 1;
      MOCK_ORDERS.unshift(order);
      return ok(request, order, 201);
    }

    if (method === 'PATCH' && parts.length === 3 && action === 'cancel') {
      const order = MOCK_ORDERS.find((item) => item.id === id && item.customerId === user);
      if (!order) return fail(request, 404, 'RESOURCE_NOT_FOUND', 'Bestelling niet gevonden.');
      if (order.status === 'IN_DELIVERY' || order.status === 'DELIVERED' || order.status === 'CANCELLED') {
        return fail(request, 409, 'CANCELLATION_NOT_ALLOWED', 'Deze bestelling kan niet meer geannuleerd worden.');
      }

      order.status = 'CANCELLED';
      order.updatedAt = new Date().toISOString();
      const slot = findSlot(order.deliverySlotId);
      if (slot) slot.availableCapacity += 1;
      return ok(request, order);
    }
  }

  if (resource === 'deliveries') {
    if (!user || !role) {
      return fail(request, 401, 'USER_CONTEXT_REQUIRED', 'Gebruikerscontext ontbreekt.');
    }

    if (parts[1] === 'slots' && method === 'GET') {
      if (role !== 'KLANT') {
        return fail(request, 403, 'FORBIDDEN', 'Alleen klanten kunnen leverslots zoeken.');
      }
      const postalCode = url.searchParams.get('postalCode');
      const date = url.searchParams.get('date');
      if (!postalCode || !date) {
        return fail(request, 400, 'VALIDATION_ERROR', 'Postcode en datum zijn verplicht.');
      }
      return ok(request, MOCK_SLOTS.filter((slot) => slot.date === date && slot.availableCapacity > 0));
    }

    if (parts.length === 1 && method === 'GET') {
      if (role !== 'CHAUFFEUR') {
        return fail(request, 403, 'FORBIDDEN', 'Alleen chauffeurs kunnen leverrondes bekijken.');
      }
      return ok(request, MOCK_RUNS.filter((run) => run.driverId === user));
    }

    if (parts.length === 3 && action === 'status' && method === 'PATCH') {
      if (role !== 'CHAUFFEUR') {
        return fail(request, 403, 'FORBIDDEN', 'Alleen chauffeurs kunnen leveringen bijwerken.');
      }
      const run = MOCK_RUNS.find(
        (item) => item.driverId === user && item.stops.some((stop) => stop.id === id),
      );
      const stop = run?.stops.find((item) => item.id === id);
      if (!stop) return fail(request, 404, 'RESOURCE_NOT_FOUND', 'Levering niet gevonden.');

      const status = (request.body as DeliveryStatusUpdate).status;
      const validTransition =
        (status === 'IN_DELIVERY' && stop.status === 'PLANNED') ||
        (status === 'DELIVERED' && stop.status === 'IN_DELIVERY');
      if (!validTransition) {
        return fail(request, 409, 'INVALID_STATUS_TRANSITION', 'Deze leverstatus is niet toegestaan.');
      }

      stop.status = status;
      if (status === 'DELIVERED') {
        const order = MOCK_ORDERS.find((item) => item.id === stop.orderId);
        if (order) order.status = 'DELIVERED';
      }
      return ok(request, stop);
    }
  }

  if (resource === 'inventory') {
    if (role !== 'MEDEWERKER') {
      return fail(request, 403, 'FORBIDDEN', 'Alleen medewerkers kunnen voorraad bekijken.');
    }

    if (parts.length === 1 && method === 'GET') {
      const lowStockOnly = url.searchParams.get('lowStockOnly') === 'true';
      return ok(request, lowStockOnly ? MOCK_INVENTORY.filter((item) => item.lowStock) : MOCK_INVENTORY);
    }

    if (parts.length === 2 && method === 'PATCH') {
      const item = MOCK_INVENTORY.find((entry) => entry.ingredientId === id);
      if (!item) return fail(request, 404, 'RESOURCE_NOT_FOUND', 'Voorraaditem niet gevonden.');
      const quantityToAdd = (request.body as RestockRequest).quantityToAdd;
      if (!quantityToAdd || quantityToAdd <= 0) {
        return fail(request, 400, 'VALIDATION_ERROR', 'De hoeveelheid moet groter zijn dan nul.');
      }
      item.quantityOnHand += quantityToAdd;
      item.availableQuantity = item.quantityOnHand - item.quantityReserved;
      item.lowStock = item.availableQuantity <= item.reorderThreshold;
      return ok(request, item);
    }
  }

  return fail(request, 404, 'RESOURCE_NOT_FOUND', `Onbekend endpoint: ${method} ${path}`);
};
