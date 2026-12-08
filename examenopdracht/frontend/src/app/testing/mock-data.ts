import { addDays, currentWeekStart } from '../shared/utils/date.utils';
import {
  DeliveryRun,
  DeliverySlot,
  InventoryItem,
  Order,
  Recipe,
} from '../shared/models/models';

const week = currentWeekStart();

export const MOCK_RECIPES: Recipe[] = [
  {
    id: '31b7b14a-39bd-4b37-8aa4-5946c5a74b90',
    name: 'Pasta pesto',
    description: 'Frisse basilicumpesto met geroosterde pijnboompitten en Parmezaan.',
    image: 'herb',
    category: 'Vegetarisch',
    prepTimeMinutes: 25,
    servings: 2,
    allergens: ['Noten', 'Melk'],
    tags: ['Favoriet', 'Snel'],
    weekStartDate: week,
    ingredients: [
      { ingredientId: 'ab41d04d-18dd-4b7f-bfee-bf37b5f0619f', name: 'Pasta', quantity: 200, unit: 'g' },
      { ingredientId: 'bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb', name: 'Basilicum', quantity: 25, unit: 'g' },
      { ingredientId: 'cccccccc-cccc-4ccc-8ccc-cccccccccccc', name: 'Pijnboompitten', quantity: 30, unit: 'g' },
    ],
  },
  {
    id: '37a14a27-9dd7-4a2d-b20d-2b4d55da9130',
    name: 'Risotto met champions',
    description: 'Romige risotto met geel ui, witte wijn en verse peterselie.',
    image: 'citrus',
    category: 'Vegetarisch',
    prepTimeMinutes: 35,
    servings: 2,
    allergens: ['Melk', 'Sulfiet'],
    tags: ['Comfort'],
    weekStartDate: week,
    ingredients: [
      { ingredientId: 'dddddddd-dddd-4ddd-8ddd-dddddddddddd', name: 'Arborio rijst', quantity: 180, unit: 'g' },
      { ingredientId: 'eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee', name: 'Champignons', quantity: 250, unit: 'g' },
      { ingredientId: 'ffffffff-ffff-4fff-8fff-ffffffffffff', name: 'Parmesan', quantity: 50, unit: 'g' },
    ],
  },
  {
    id: '5c2f1e37-8f0a-4d1f-9f0a-4a7c2d9b3e11',
    name: 'Gebakken zalm',
    description: 'Zalm uit de oven met citroen, dille en een frisse komkommer salade.',
    image: 'blue',
    category: 'Vis',
    prepTimeMinutes: 30,
    servings: 2,
    allergens: ['Vis'],
    tags: ['Favoriet', 'Eiwitrijk'],
    weekStartDate: week,
    ingredients: [
      { ingredientId: '11111111-2222-4333-8444-555555555555', name: 'Zalmfilet', quantity: 300, unit: 'g' },
      { ingredientId: '22222222-3333-4444-8555-666666666666', name: 'Komkommer', quantity: 1, unit: 'stuk' },
      { ingredientId: '33333333-4444-4555-8666-777777777777', name: 'Citroen', quantity: 1, unit: 'stuk' },
    ],
  },
  {
    id: '8b8f3d5a-0c1e-4a8e-a43b-7f7e2a9d1c22',
    name: 'Groene curry',
    description: 'Een milde curry met broccoli, courgette en kokosmelk.',
    image: 'green',
    category: 'Vegetarisch',
    prepTimeMinutes: 30,
    servings: 2,
    allergens: ['Soja'],
    tags: ['Vegan', 'Snel'],
    weekStartDate: week,
    ingredients: [
      { ingredientId: '44444444-5555-4666-8777-888888888888', name: 'Broccoli', quantity: 300, unit: 'g' },
      { ingredientId: '55555555-6666-4777-8888-999999999999', name: 'Kokosmelk', quantity: 400, unit: 'ml' },
      { ingredientId: '66666666-7777-4888-8999-aaaaaaaaaaaa', name: 'Courgette', quantity: 1, unit: 'stuk' },
    ],
  },
  {
    id: 'a3d7c2b1-6e4f-4a2e-8f3a-1b2c3d4e5f60',
    name: 'Kip met rozemarijn',
    description: 'Malse kipfilet met krieltjes en een frisse salade.',
    image: 'rose',
    category: 'Vlees',
    prepTimeMinutes: 40,
    servings: 2,
    allergens: [],
    tags: ['Klassiek'],
    weekStartDate: week,
    ingredients: [
      { ingredientId: '77777777-8888-4999-8aaa-bbbbbbbbbbbb', name: 'Kipfilet', quantity: 350, unit: 'g' },
      { ingredientId: '88888888-9999-4aaa-8bbb-cccccccccccc', name: 'Krieltjes', quantity: 400, unit: 'g' },
      { ingredientId: '99999999-aaaa-4bbb-8ccc-dddddddddddd', name: 'Rozemarijn', quantity: 5, unit: 'g' },
    ],
  },
  {
    id: 'c4e5f6a7-8b9c-4d0e-9f1a-2b3c4d5e6f70',
    name: 'Herfstsalade',
    description: 'Een kleurrijke salade met pompoen, appels en geroosterde zaden.',
    image: 'berry',
    category: 'Vegetarisch',
    prepTimeMinutes: 20,
    servings: 2,
    allergens: ['Noten'],
    tags: ['Vegan', 'Favoriet'],
    weekStartDate: week,
    ingredients: [
      { ingredientId: 'aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee', name: 'Pompoen', quantity: 300, unit: 'g' },
      { ingredientId: 'bbbbbbbb-cccc-4ddd-8eee-ffffffffffff', name: 'Appel', quantity: 1, unit: 'stuk' },
      { ingredientId: 'cccccccc-dddd-4eee-8fff-000000000000', name: 'Pompoenzaden', quantity: 30, unit: 'g' },
    ],
  },
];

export function createMockSlots(): DeliverySlot[] {
  return [
    {
      id: '3a94aadc-e10a-4f8e-b5d1-3836960e0279',
      date: addDays(week, 2),
      startsAt: '17:00',
      endsAt: '19:00',
      availableCapacity: 8,
    },
    {
      id: 'a1b2c3d4-e5f6-4a7b-8c9d-0e1f2a3b4c5d',
      date: addDays(week, 2),
      startsAt: '19:00',
      endsAt: '21:00',
      availableCapacity: 5,
    },
    {
      id: 'f1e2d3c4-b5a6-4978-8695-a4b3c2d1e0f9',
      date: addDays(week, 4),
      startsAt: '17:00',
      endsAt: '19:00',
      availableCapacity: 12,
    },
  ];
}

export const MOCK_SLOTS: DeliverySlot[] = createMockSlots();

const address = {
  recipientName: 'Jamie Vermeulen',
  street: 'Stationsstraat',
  houseNumber: '10',
  postalCode: '3500',
  city: 'Hasselt',
};

export function createMockOrders(): Order[] {
  return [
    {
      id: 'ef670c22-78c7-49c5-bce7-2efc4a31a36c',
      customerId: 'dd5729ad-46c1-4bf8-a7bd-85d3892e1b54',
      status: 'CONFIRMED',
      orderLines: [
        {
          recipeId: '31b7b14a-39bd-4b37-8aa4-5946c5a74b90',
          recipeName: 'Pasta pesto',
          recipeServings: 2,
        },
      ],
      personCount: 2,
      deliverySlotId: '3a94aadc-e10a-4f8e-b5d1-3836960e0279',
      deliveryAddress: address,
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    },
    {
      id: 'c53f1a70-8c4e-4f0b-a70b-04f9e1cb6a92',
      customerId: 'dd5729ad-46c1-4bf8-a7bd-85d3892e1b54',
      status: 'DELIVERED',
      orderLines: [
        {
          recipeId: '5c2f1e37-8f0a-4d1f-9f0a-4a7c2d9b3e11',
          recipeName: 'Gebakken zalm',
          recipeServings: 2,
        },
      ],
      personCount: 2,
      deliverySlotId: 'f1e2d3c4-b5a6-4978-8695-a4b3c2d1e0f9',
      deliveryAddress: address,
      createdAt: new Date(Date.now() - 7 * 86_400_000).toISOString(),
      updatedAt: new Date(Date.now() - 5 * 86_400_000).toISOString(),
    },
  ];
}

export const MOCK_ORDERS: Order[] = createMockOrders();

export const MOCK_INVENTORY: InventoryItem[] = [
  {
    ingredientId: 'ab41d04d-18dd-4b7f-bfee-bf37b5f0619f',
    ingredientName: 'Pasta',
    unit: 'g',
    quantityOnHand: 2400,
    quantityReserved: 1200,
    availableQuantity: 1200,
    reorderThreshold: 1500,
    lowStock: true,
  },
  {
    ingredientId: 'dddddddd-dddd-4ddd-8ddd-dddddddddddd',
    ingredientName: 'Arborio rijst',
    unit: 'g',
    quantityOnHand: 1800,
    quantityReserved: 400,
    availableQuantity: 1400,
    reorderThreshold: 500,
    lowStock: false,
  },
  {
    ingredientId: '11111111-2222-4333-8444-555555555555',
    ingredientName: 'Zalmfilet',
    unit: 'g',
    quantityOnHand: 900,
    quantityReserved: 600,
    availableQuantity: 300,
    reorderThreshold: 400,
    lowStock: true,
  },
];

export function createMockRuns(): DeliveryRun[] {
  return [
    {
      id: 'b8f2a2c1-1f9e-4a2b-9a3d-5e6f7a8b9c0d',
      deliverySlotId: '3a94aadc-e10a-4f8e-b5d1-3836960e0279',
      driverId: 'af91770f-43d6-4fef-95a9-1d3f25f17e25',
      stops: [
        {
          id: 'bc9c60fc-8393-44c9-85bd-b706a9e3be85',
          orderId: 'ef670c22-78c7-49c5-bce7-2efc4a31a36c',
          customerId: 'dd5729ad-46c1-4bf8-a7bd-85d3892e1b54',
          deliveryAddress: address,
          position: 1,
          status: 'PLANNED',
        },
      ],
    },
  ];
}

export const MOCK_RUNS: DeliveryRun[] = createMockRuns();

export function resetMockData(): void {
  MOCK_ORDERS.splice(0, MOCK_ORDERS.length, ...createMockOrders());
  MOCK_SLOTS.splice(0, MOCK_SLOTS.length, ...createMockSlots());
  MOCK_RUNS.splice(0, MOCK_RUNS.length, ...createMockRuns());
}
