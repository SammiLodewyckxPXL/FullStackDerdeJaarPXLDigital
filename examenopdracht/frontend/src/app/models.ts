export type Role = 'KLANT' | 'MEDEWERKER' | 'CHAUFFEUR';

export interface DemoUser {
  id: string;
  name: string;
  role: Role;
}

export interface RecipeIngredient {
  ingredientId: string;
  name: string;
  quantity: number;
  unit: IngredientUnit;
}

export interface IngredientWrite {
  name: string;
  quantity: number;
  unit: IngredientUnit;
}

export type IngredientUnit = 'g' | 'ml' | 'stuk';

export interface Recipe {
  id: string;
  name: string;
  description: string;
  image: string;
  category: string;
  prepTimeMinutes: number;
  servings: number;
  allergens: string[];
  tags: string[];
  weekStartDate: string;
  ingredients: RecipeIngredient[];
}

export interface RecipeWrite {
  name: string;
  description: string;
  image: string;
  category: string;
  prepTimeMinutes: number;
  servings: number;
  allergens: string[];
  tags: string[];
  weekStartDate: string;
  ingredients: IngredientWrite[];
}

export interface DeliveryAddress {
  recipientName: string;
  street: string;
  houseNumber: string;
  postalCode: string;
  city: string;
}

export interface OrderCreate {
  recipeIds: string[];
  personCount: number;
  deliverySlotId: string;
  deliveryAddress: DeliveryAddress;
}

export interface OrderLine {
  recipeId: string;
  recipeName: string;
  recipeServings: number;
}

export type OrderStatus = 'PLACED' | 'CONFIRMED' | 'IN_DELIVERY' | 'DELIVERED' | 'CANCELLED';

export interface Order {
  id: string;
  customerId: string;
  status: OrderStatus;
  orderLines: OrderLine[];
  personCount: number;
  deliverySlotId: string;
  deliveryAddress: DeliveryAddress;
  createdAt: string;
  updatedAt: string;
}

export interface DeliverySlot {
  id: string;
  date: string;
  startsAt: string;
  endsAt: string;
  availableCapacity: number;
}

export interface InventoryItem {
  ingredientId: string;
  ingredientName: string;
  unit: IngredientUnit;
  quantityOnHand: number;
  quantityReserved: number;
  availableQuantity: number;
  reorderThreshold: number;
  lowStock: boolean;
}

export interface RestockRequest {
  quantityToAdd: number;
}

export type DeliveryStopStatus = 'PLANNED' | 'IN_DELIVERY' | 'DELIVERED' | 'CANCELLED';

export interface DeliveryStop {
  id: string;
  orderId: string;
  customerId: string;
  deliveryAddress: DeliveryAddress;
  position: number;
  status: DeliveryStopStatus;
}

export interface DeliveryRun {
  id: string;
  deliverySlotId: string;
  driverId: string;
  stops: DeliveryStop[];
}

export interface DeliveryStatusUpdate {
  status: 'IN_DELIVERY' | 'DELIVERED';
}

export interface ApiError {
  code: string;
  message: string;
  status: number;
  path: string;
  timestamp: string;
  traceId?: string;
  details?: Record<string, unknown>[];
}
