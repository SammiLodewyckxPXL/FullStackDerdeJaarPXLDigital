# Definitief API-contract - Maaltijdboxen aan huis

Dit contract is afgestemd op de case-opdracht en de user stories US1-US6.
De machineleesbare versie staat in [`openapi.yaml`](./openapi.yaml).
De entiteiten en berichten staan in [`DOMAIN-MODEL.md`](./DOMAIN-MODEL.md).

## Contractregels

- De Angular-applicatie roept alleen de API Gateway aan:
  `http://localhost:8080`.
- Alle publieke paden beginnen met `/api`; JSON is het request- en
  responseformaat.
- IDs zijn UUID's die als strings worden verstuurd.
- Tijdstippen zijn ISO-8601 met UTC-offset; datums van leverslots zijn
  lokale datums volgens `Europe/Brussels`.
- Geen JPA-entity verlaat haar service. Responses zijn DTO's.
- Een geldig user-context wordt meegestuurd op iedere publieke
  businessaanvraag:
  - `X-USER`: niet-lege gebruikersidentificatie.
  - `X-ROLE`: `KLANT`, `MEDEWERKER` of `CHAUFFEUR`.
- Dit is de afgesproken oefen-authenticatie, geen echte verificatie.
  De backend vertrouwt de headers; clients kunnen zich dus voordoen als
  een andere gebruiker. Gebruik dit niet als productiebeveiliging.

### Foutformaat en statuscodes

```json
{
  "code": "INSUFFICIENT_STOCK",
  "message": "Een of meer ingrediënten zijn niet beschikbaar.",
  "status": 409,
  "path": "/api/orders",
  "timestamp": "2026-12-01T14:00:00Z",
  "traceId": "4b2e...",
  "details": []
}
```

| HTTP-status | Gebruik |
|---|---|
| `200 OK` | Ophalen, wijzigen of annuleren is gelukt. |
| `201 Created` | Recept of bestelling aangemaakt. |
| `400 Bad Request` | Ongeldige body, query of user-context. |
| `401 Unauthorized` | `X-USER` of `X-ROLE` ontbreekt. |
| `403 Forbidden` | Rol mag de bewerking niet uitvoeren. |
| `404 Not Found` | Recept, bestelling, voorraaditem of slot bestaat niet. |
| `409 Conflict` | Onvoldoende voorraad/capaciteit of ongeldige statusovergang. |
| `503 Service Unavailable` | Een vereiste synchrone service kan niet antwoorden. |

Foutcodes zijn stabiele machinecodes, onder meer `VALIDATION_ERROR`,
`USER_CONTEXT_REQUIRED`, `INVALID_USER_CONTEXT`, `FORBIDDEN`,
`RESOURCE_NOT_FOUND`, `INSUFFICIENT_STOCK`, `DELIVERY_SLOT_FULL`,
`CANCELLATION_NOT_ALLOWED`, `INVALID_STATUS_TRANSITION` en
`DEPENDENCY_UNAVAILABLE`. De `message` is leesbaar; stacktraces worden
nooit teruggestuurd.

## Publieke endpoints

### US1 - Weekmenu en receptenbeheer

| Methode | Pad | Toegestane rol | Resultaat |
|---|---|---|---|
| GET | `/api/recipes?weekStartDate={date}` | KLANT, MEDEWERKER | Recepten van de opgegeven week; zonder parameter de huidige week. |
| GET | `/api/recipes/{id}` | KLANT, MEDEWERKER | Eén recept inclusief ingrediënten en hoeveelheden. |
| POST | `/api/recipes` | MEDEWERKER | Recept toevoegen; `201 Created`. |
| PUT | `/api/recipes/{id}` | MEDEWERKER | Volledig recept vervangen; `200 OK`. |

Een recept bevat `name`, `description`, `image`, `category`,
`prepTimeMinutes`, `servings`, `allergens`, `tags`, `weekStartDate` en
minstens één ingrediënt. Een ingrediëntregel bevat `name`, `quantity` en
`unit`. De Recipe Service beheert de ingredient-ID's en hergebruikt een
ingredient op basis van de genormaliseerde naam en eenheid.
Bij een bestelling is `personCount` het door de klant gekozen aantal
personen; `orderLines[].recipeServings` is de snapshot van het
basisaantal porties van het recept.

Validatie: naam en eenheid zijn verplicht; `prepTimeMinutes`, `servings`
en ingredienthoeveelheden zijn groter dan nul; allergenen en tags zijn
arrays. Een ongeldige of ontbrekende `weekStartDate` geeft
`400 VALIDATION_ERROR`.

### US2 - Box bestellen

| Methode | Pad | Toegestane rol | Resultaat |
|---|---|---|---|
| GET | `/api/deliveries/slots?postalCode={code}&date={date}` | KLANT | Beschikbare leverslots voor postcode en datum. |
| POST | `/api/orders` | KLANT | Controleert voorraad en slot synchroon, maakt een bevestigde bestelling aan; `201 Created`. |

`customerId` komt uit `X-USER` en mag niet uit de request-body worden
overgenomen.

```json
{
  "recipeIds": [
    "31b7b14a-39bd-4b37-8aa4-5946c5a74b90",
    "37a14a27-9dd7-4a2d-b20d-2b4d55da9130"
  ],
  "personCount": 2,
  "deliverySlotId": "3a94aadc-e10a-4f8e-b5d1-3836960e0279",
  "deliveryAddress": {
    "recipientName": "An Voorbeeld",
    "street": "Stationsstraat",
    "houseNumber": "10",
    "postalCode": "3500",
    "city": "Hasselt"
  }
}
```

Validatie: `recipeIds` bevat minstens één unieke ID uit het weekmenu;
`personCount` is groter dan nul; slot en volledig afleveradres zijn
verplicht. Bestelling faalt met `409 INSUFFICIENT_STOCK` of
`409 DELIVERY_SLOT_FULL` als een controle niet slaagt. Bij succes is de
response-status `CONFIRMED`; de drie event-consumers worden niet
afgewacht. Als Recipe, Inventory of Delivery niet antwoordt, volgt
`503 DEPENDENCY_UNAVAILABLE` en wordt geen bestelling bevestigd.

### US3 - Eigen bestellingen opvolgen

| Methode | Pad | Toegestane rol | Resultaat |
|---|---|---|---|
| GET | `/api/orders` | KLANT | Alleen bestellingen van de gebruiker in `X-USER`. |
| GET | `/api/orders/{id}` | KLANT | Eén bestelling, alleen als die van de gebruiker in `X-USER` is. |

Orderstatussen zijn `PLACED`, `CONFIRMED`, `IN_DELIVERY`, `DELIVERED` en
`CANCELLED`. De POST kan kortstondig `PLACED` opslaan tijdens de
synchrone controles; de response wordt pas met `CONFIRMED` verstuurd.

### US4 - Voorraad beheren

| Methode | Pad | Toegestane rol | Resultaat |
|---|---|---|---|
| GET | `/api/inventory?lowStockOnly={boolean}` | MEDEWERKER | Voorraad, gereserveerde hoeveelheid, beschikbaarheid en lage voorraad. |
| PATCH | `/api/inventory/{ingredientId}` | MEDEWERKER | Voorraad aanvullen; `200 OK`. |

```json
{
  "quantityToAdd": 10
}
```

`quantityToAdd` moet groter dan nul zijn. `availableQuantity` is
`quantityOnHand - quantityReserved`; `lowStock` is waar wanneer de
beschikbare hoeveelheid kleiner dan of gelijk aan `reorderThreshold` is.
De PATCH-response bevat het bijgewerkte voorraaditem.

### US5 - Leverronde uitvoeren

| Methode | Pad | Toegestane rol | Resultaat |
|---|---|---|---|
| GET | `/api/deliveries` | CHAUFFEUR | Runs en stops van de chauffeur uit `X-USER`. |
| PATCH | `/api/deliveries/{deliveryStopId}/status` | CHAUFFEUR | Zet een stop op `IN_DELIVERY` of `DELIVERED`; `200 OK`. |

Een levering mag van `PLANNED` naar `IN_DELIVERY` en daarna naar
`DELIVERED`. De Delivery Service publiceert bij iedere wijziging
`delivery.status.changed`; Order Service werkt daarmee de eigen
orderstatus bij. Notification Service logt de melding.

### US6 - Bestelling annuleren

| Methode | Pad | Toegestane rol | Resultaat |
|---|---|---|---|
| PATCH | `/api/orders/{id}/cancel` | KLANT | Annuleert de eigen bestelling vóór `IN_DELIVERY`; `200 OK`. |

Annuleren van een bestelling die al `IN_DELIVERY` of `DELIVERED` is geeft
`409 CANCELLATION_NOT_ALLOWED`. De Order Service publiceert
`order.cancelled`; vrijgave van voorraad, annulering van de geplande stop
en notificatie gebeuren asynchroon.

## Synchrone service-aanroepen

Deze endpoints zijn alleen beschikbaar op de betreffende service binnen
het interne netwerk; ze zijn geen frontend-API.

| Aanroeper | Methode en pad | Contract |
|---|---|---|
| Order -> Recipe | `GET /api/recipes/{id}` | Leest recept, basisporties en ingredientregels om de vereiste hoeveelheden te berekenen; Feign geeft `X-USER` en `X-ROLE` van de oorspronkelijke aanvraag door. |
| Order -> Inventory | `POST /internal/inventory/check` | Body: `{ "requirements": [{ "ingredientId": "UUID", "quantity": 400, "unit": "g" }] }`; response: `{ "available": true, "shortages": [] }`. |
| Order -> Delivery | `POST /internal/delivery-slots/{slotId}/availability` | Body bevat `postalCode`; response `{ "available": true }` of `{ "available": false }`. |

De Inventory-check reserveert nog niets. Voorraad wordt na bevestiging
gereserveerd via `order.confirmed`. De capaciteitscontrole controleert
slot en bezorggebied; de Delivery Service maakt de stop na bevestiging.

## RabbitMQ-contract

Alle events gebruiken de durable topic exchange `mealbox.events`. De
routing key is gelijk aan `eventType`. Elke consumer heeft een eigen
durable queue, zodat een consumer die tijdelijk offline is berichten
later kan verwerken. De envelope bevat altijd `eventId` (UUID),
`eventType`, `occurredAt` (UTC), `traceId` en `data`.

### `order.confirmed`

Producer: Order Service. Dit event heeft precies drie onafhankelijke
consumers:

| Queue | Binding key | Actie |
|---|---|---|
| `inventory.order-confirmed` | `order.confirmed` | Maakt een idempotente voorraadreservatie aan. |
| `delivery.order-confirmed` | `order.confirmed` | Plant een stop in het gekozen leverslot/run. |
| `notification.order-confirmed` | `order.confirmed` | Logt de bestelbevestiging voor de klant. |

`data` bevat `orderId`, `customerId`, `personCount`, `deliverySlotId`,
`deliveryAddress`, `orderLines` (met `recipeId`, `recipeName` en
`recipeServings`) en geaggregeerde
`ingredientRequirements`. De hoeveelheid per ingrediënt is berekend op
basis van de gekozen personCount en de porties van elk recept.

```json
{
  "eventId": "4b2e2f42-2a71-47aa-aae5-a476315d6768",
  "eventType": "order.confirmed",
  "occurredAt": "2026-12-01T14:00:00Z",
  "traceId": "9d3a8b7c5e1f4a22",
  "data": {
    "orderId": "ef670c22-78c7-49c5-bce7-2efc4a31a36c",
    "customerId": "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54",
    "personCount": 2,
    "deliverySlotId": "3a94aadc-e10a-4f8e-b5d1-3836960e0279",
    "deliveryAddress": {
      "recipientName": "An Voorbeeld",
      "street": "Stationsstraat",
      "houseNumber": "10",
      "postalCode": "3500",
      "city": "Hasselt"
    },
    "orderLines": [
      {
        "recipeId": "31b7b14a-39bd-4b37-8aa4-5946c5a74b90",
        "recipeName": "Pasta pesto",
        "recipeServings": 2
      }
    ],
    "ingredientRequirements": [
      {
        "ingredientId": "ab41d04d-18dd-4b7f-bfee-bf37b5f0619f",
        "name": "Pasta",
        "quantity": 200,
        "unit": "g"
      }
    ]
  }
}
```

### `order.cancelled`

Producer: Order Service. Bindings:
`inventory.order-cancelled`, `delivery.order-cancelled` en
`notification.order-cancelled`, elk op `order.cancelled`.
`data` bevat `orderId`, `customerId`, `deliverySlotId` en `cancelledAt`.
Inventory zoekt de actieve reservatie op `orderId` en geeft die
maximaal één keer vrij; Delivery annuleert de geplande stop; Notification
logt de annulering.

```json
{
  "eventId": "2e34e340-3ad2-4864-8aa5-a5d1cb4a5229",
  "eventType": "order.cancelled",
  "occurredAt": "2026-12-01T14:15:00Z",
  "traceId": "9d3a8b7c5e1f4a22",
  "data": {
    "orderId": "ef670c22-78c7-49c5-bce7-2efc4a31a36c",
    "customerId": "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54",
    "deliverySlotId": "3a94aadc-e10a-4f8e-b5d1-3836960e0279",
    "cancelledAt": "2026-12-01T14:15:00Z"
  }
}
```

### `delivery.status.changed`

Producer: Delivery Service. Bindings:
`order.delivery-status-changed`, `inventory.delivery-status-changed` en
`notification.delivery-status-changed`, elk op `delivery.status.changed`.
`data` bevat `orderId`, `deliveryStopId`, `customerId`, `driverId`,
`status` (`IN_DELIVERY` of `DELIVERED`) en `changedAt`.
Order werkt de bestelling bij; Inventory verbruikt de reservatie bij
`DELIVERED`; Notification logt de statusmelding.

```json
{
  "eventId": "5b2a753b-9924-4f86-a5c4-5c0ba7ed81a7",
  "eventType": "delivery.status.changed",
  "occurredAt": "2026-12-02T09:30:00Z",
  "traceId": "33ce8efbca9a47e6",
  "data": {
    "orderId": "ef670c22-78c7-49c5-bce7-2efc4a31a36c",
    "deliveryStopId": "bc9c60fc-8393-44c9-85bd-b706a9e3be85",
    "customerId": "dd5729ad-46c1-4bf8-a7bd-85d3892e1b54",
    "driverId": "af91770f-43d6-4fef-95a9-1d3f25f17e25",
    "status": "DELIVERED",
    "changedAt": "2026-12-02T09:30:00Z"
  }
}
```

### Betrouwbaarheid en tracing

Order schrijft de bestelling en een `OutboxEvent` in dezelfde
databasetransactie. Delivery schrijft de gewijzigde leverstatus en een
`DeliveryOutboxEvent` in dezelfde databasetransactie. Beide publishers
proberen niet-verzonden events periodiek opnieuw te versturen; een
uitgevallen consumer vertraagt de HTTP-aanvraag niet. Een event kan bij
een onduidelijke brokerbevestiging opnieuw aankomen, daarom verwerken
consumers dubbele `eventId`'s idempotent.
Consumers bewaren verwerkte `eventId`'s in hun eigen database en
verwerken duplicaten niet opnieuw. Notification heeft conform de case
geen database en logt daarom alleen `eventId` plus de melding; er wordt
geen externe mail verstuurd. De `traceId` reist mee in elke event-envelope.
