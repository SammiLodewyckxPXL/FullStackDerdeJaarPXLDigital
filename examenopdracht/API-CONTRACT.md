# API-contract - Maaltijdboxen aan huis

## Basis

- Alle frontend-aanvragen gaan via de API Gateway op poort `8080`
- De basis-URL voor publieke endpoints is `/api`.
- Alle content types zijn `application/json`.
- Padparameters en IDs zijn strings.
- Onbekende resources geven `404 NOT_FOUND`.
- Ongeldige requestgegevens geven `400 VALIDATION_ERROR`.
- Niet-toegestane bedrijfsregels, onvoldoende voorraad of onvoldoende capaciteit geven `409 CONFLICT`.
- Alle foutreacties gebruiken:

```json
{
  "code": "string",
  "message": "string",
  "status": 400,
  "path": "/api/orders",
  "timestamp": "2026-01-01T12:00:00Z",
  "details": []
}
```

## Publieke REST-endpoints

### Recepten

| Methode | Pad | Doel | Geautoriseerde rol |
|---|---|---|---|
| GET | `/api/recipes` | Haal het weekmenu op met alle recepten en hun ingrediënten. | KLANT, MEDEWERKER, CHAUFFEUR |
| GET | `/api/recipes/{id}` | Haal één recept op. | KLANT, MEDEWERKER, CHAUFFEUR |

**`GET /api/recipes` response - `200 OK`:**

```json
[
  {
    "id": "recipe-1",
    "name": "Pasta pesto",
    "description": "Pasta met pesto.",
    "image": "pasta",
    "category": "Vegetarisch",
    "prepTimeMinutes": 20,
    "servings": 2,
    "allergens": ["Gluten", "Noten"],
    "tags": ["Snel klaar"],
    "ingredients": [
      {
        "ingredientId": "ingredient-1",
        "name": "Pasta",
        "quantity": 400,
        "unit": "g"
      }
    ]
  }
]
```

**Validatie:** `id` moet bestaan. Anders `404 NOT_FOUND`.

### Bestellingen

| Methode | Pad | Doel | Geautoriseerde rol |
|---|---|---|---|
| POST | `/api/orders` | Plaats en bevestig een bestelling. | KLANT |
| GET | `/api/orders/{id}` | Haal een bestelling en actuele status op. | KLANT |
| PATCH | `/api/orders/{id}/cancel` | Annuleer een bestelling. | KLANT |

**`POST /api/orders` request:**

```json
{
  "customerId": "customer-1",
  "recipeIds": ["recipe-1", "recipe-2"],
  "personCount": 2,
  "deliverySlotId": "slot-1"
}
```

**Validatieregels:**

- `customerId` is verplicht.
- `recipeIds` moet minimaal één geldig recept bevatten.
- `personCount` moet groter dan `0` zijn.
- `deliverySlotId` is verplicht.
- Onbekende recepten geven `400 VALIDATION_ERROR`.
- Onvoldoende voorraad geeft `409 INSUFFICIENT_STOCK`.
- Onvoldoende slotcapaciteit geeft `409 INSUFFICIENT_DELIVERY_CAPACITY`.

**`POST /api/orders` response - `201 Created`:**

```json
{
  "id": "order-1",
  "customerId": "customer-1",
  "status": "CONFIRMED",
  "personCount": 2,
  "deliverySlotId": "slot-1",
  "orderLines": [
    {
      "recipeId": "recipe-1",
      "quantity": 1
    }
  ],
  "createdAt": "2026-01-01T12:00:00Z"
}
```

**`GET /api/orders/{id}` response - `200 OK`:**

```json
{
  "id": "order-1",
  "customerId": "customer-1",
  "status": "CONFIRMED",
  "personCount": 2,
  "deliverySlotId": "slot-1",
  "orderLines": [
    {
      "recipeId": "recipe-1",
      "quantity": 1
    }
  ],
  "createdAt": "2026-01-01T12:00:00Z",
  "updatedAt": "2026-01-01T12:05:00Z"
}
```

**`PATCH /api/orders/{id}/cancel` response - `200 OK`:**

```json
{
  "id": "order-1",
  "status": "CANCELLED",
  "updatedAt": "2026-01-01T12:10:00Z"
}
```

Als annuleren volgens de bedrijfsregels niet meer toegelaten is: `409 CANCELLATION_NOT_ALLOWED`.

### Voorraad

| Methode | Pad | Doel | Geautoriseerde rol |
|---|---|---|---|
| GET | `/api/inventory` | Haal alle voorraaditems op. | MEDEWERKER |
| PATCH | `/api/inventory/{id}` | Pas een voorraaditem aan. | MEDEWERKER |

**`PATCH /api/inventory/{id}` request:**

```json
{
  "availableQuantity": 50
}
```

**Validatie:** `availableQuantity` moet groter dan of gelijk aan `0` zijn.

**Response - `200 OK`:**

```json
{
  "id": "stock-1",
  "ingredientId": "ingredient-1",
  "availableQuantity": 50,
  "unit": "g",
  "updatedAt": "2026-01-01T12:10:00Z"
}
```

### Leveringen

| Methode | Pad | Doel | Geautoriseerde rol |
|---|---|---|---|
| GET | `/api/deliveries` | Haal geplande leveringen op. | MEDEWERKER, CHAUFFEUR |
| PATCH | `/api/deliveries/{id}/status` | Wijzig de status van een levering. | MEDEWERKER, CHAUFFEUR |

**`PATCH /api/deliveries/{id}/status` request:**

```json
{
  "status": "DELIVERED"
}
```

Toegestane statussen:

- `PLANNED`
- `OUT_FOR_DELIVERY`
- `DELIVERED`
- `FAILED`

**Response - `200 OK`:**

```json
{
  "id": "delivery-1",
  "orderId": "order-1",
  "deliverySlotId": "slot-1",
  "status": "DELIVERED",
  "updatedAt": "2026-01-01T12:10:00Z"
}
```

Een ongeldige overgang geeft `409 INVALID_DELIVERY_STATUS_TRANSITION`.

## Synchrone service-endpoints

Deze endpoints zijn bedoeld voor service-naar-servicecommunicatie via Feign en worden niet rechtstreeks gebruikt door de Angular-applicatie.

| Aanroepende service | Methode | Ontvangerpad | Doel |
|---|---|---|---|
| Order Service | POST | `/internal/inventory/check` | Controleer of alle benodigde ingrediënten beschikbaar zijn. |
| Order Service | GET | `/internal/delivery-slots/{id}/availability` | Controleer of het leverslot nog capaciteit heeft. |

Voorbeeld inventory-check request:

```json
{
  "requirements": [
    {
      "ingredientId": "ingredient-1",
      "quantity": 400,
      "unit": "g"
    }
  ]
}
```

Succesresponse: `200 OK` met `{ "available": true }` of `{ "available": false }`.

## RabbitMQ-events

| Event | Producer | Consumers | Doel |
|---|---|---|---|
| `order.confirmed` | Order Service | Inventory, Delivery, Notification | Reserveer voorraad, plan levering en verstuur bevestiging. |
| `order.cancelled` | Order Service | Inventory, Delivery, Notification | Geef gereserveerde voorraad vrij, annuleer levering en informeer de klant. |
| `delivery.status.changed` | Delivery Service | Notification | Informeer de klant bij een statuswijziging. |

Alle events moeten `eventId`, `occurredAt`, `orderId` en een gebeurtenisspecifieke `payload` bevatten. Consumers moeten op `eventId` idempotent verwerken.
