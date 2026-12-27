# Domeinmodel - Maaltijdboxen aan huis

Dit model volgt de case-opdracht: vijf businessservices met eigen
databases voor vier services; Notification Service heeft expliciet geen
database. IDs van andere services zijn waarden in DTO's/events, geen
databaseforeign keys.

## Gedeelde keuzes

- IDs zijn UUID's.
- Hoeveelheden worden als decimalen opgeslagen met een expliciete
  eenheid (`g`, `ml`, `stuk`); eenheden worden niet stilzwijgend
  omgerekend.
- Een receptingredient-hoeveelheid geldt voor het aantal `servings` van
  het recept. Order Service schaalt deze hoeveelheid naar
  `personCount` en aggregeert gelijke ingredients voor de voorraadcheck.
- `customerId`, `driverId`, `recipeId`, `ingredientId`, `orderId` en
  `deliverySlotId` die in een andere service zijn aangemaakt, worden
  lokaal als UUID-waarde opgeslagen. Er is nooit een cross-database-FK.

## Recipe Service - Recipe DB

| Entiteit | Belangrijkste velden | Relaties en regels |
|---|---|---|
| `Recipe` | `id`, `name`, `description`, `image`, `category`, `prepTimeMinutes`, `servings`, `allergens`, `tags` | Heeft ingredientregels en kan via menu-items in meerdere weken voorkomen. |
| `Ingredient` | `id`, `name`, `normalizedName`, `unit` | `normalizedName` + `unit` is uniek; een ingredient kan in veel recepten voorkomen. |
| `RecipeIngredient` | `recipeId`, `ingredientId`, `quantity`, `unit` | Join-entiteit tussen Recipe en Ingredient; unieke combinatie `(recipeId, ingredientId)`. Hoeveelheid hoort bij de `servings` van het recept. |
| `MenuWeek` | `weekStartDate` | Eén rij per week; `weekStartDate` is de maandag in `Europe/Brussels`. |
| `MenuItem` | `menuWeekStartDate`, `recipeId`, `position` | Join-entiteit; unieke combinatie `(menuWeekStartDate, recipeId)`. `recipeId` verwijst binnen dezelfde DB naar Recipe. |

Een receptresponse bevat de ingredientregels, maar de JPA-entiteiten
blijven intern. De publieke `weekStartDate` komt uit `MenuItem` /
`MenuWeek`. Medewerkers kunnen recepten aanmaken of volledig vervangen;
de request bevat ingredientnamen, hoeveelheden en eenheden. Recipe
Service maakt ontbrekende ingredients aan of hergebruikt de
genormaliseerde bestaande ingredienten.

## Order Service - Order DB

| Entiteit | Belangrijkste velden | Relaties en regels |
|---|---|---|
| `Order` | `id`, `customerId`, `personCount`, `deliverySlotId`, `status`, afleveradresvelden, `createdAt`, `updatedAt` | Bevat één of meer OrderLines. `customerId` komt uit `X-USER`; slot en klant zijn externe IDs. |
| `OrderLine` | `id`, `orderId`, `recipeId`, `recipeNameSnapshot`, `recipeServingsSnapshot` | FK naar Order; `recipeId` is een externe ID. Eén regel per gekozen recept. Portiekeuze van de klant staat op `Order.personCount`. |
| `OutboxEvent` | `eventId`, `eventType`, `payload`, `occurredAt`, `publishedAt`, `attempts` | Technische tabel; event en orderstatus worden in dezelfde transactie opgeslagen. |
| `ProcessedEvent` | `eventId`, `processedAt` | Inbox/idempotency-tabel voor events die Order consumeert. `eventId` is uniek. |

Order Service heeft geen Customer Service nodig voor deze case.
`customerId` is de headeridentiteit; het afleveradres wordt als snapshot
bij de bestelling opgeslagen, zodat latere adreswijzigingen de bestaande
bestelling niet aanpassen. De beperkte snapshot bestaat uit
`recipientName`, `street`, `houseNumber`, `postalCode` en `city`.

Orderstatusovergangen:

```text
PLACED -> CONFIRMED -> IN_DELIVERY -> DELIVERED
   |          |
   +----------+-> CANCELLED
```

Annuleren is alleen toegestaan vóór `IN_DELIVERY`. De succesvolle
`POST /api/orders` response bevat `CONFIRMED`; `PLACED` is alleen de
tussentoestand terwijl de synchrone controles plaatsvinden.

## Inventory Service - Inventory DB

| Entiteit | Belangrijkste velden | Relaties en regels |
|---|---|---|
| `StockItem` | `ingredientId`, `ingredientName`, `unit`, `quantityOnHand`, `quantityReserved`, `reorderThreshold` | `ingredientId` is uniek en verwijst als externe ID naar Recipe Service. `available = quantityOnHand - quantityReserved`. |
| `InventoryReservation` | `id`, `orderId`, `status`, `createdAt`, `updatedAt` | Eén reservatie per order; unieke `orderId`; statussen `ACTIVE`, `RELEASED`, `CONSUMED`. |
| `InventoryReservationLine` | `id`, `reservationId`, `ingredientId`, `quantity`, `unit` | FK naar reservatie; legt de per-order gereserveerde hoeveelheden vast. |
| `ProcessedEvent` | `eventId`, `processedAt` | Uniek event-ID voorkomt dubbele reservatie/vrijgave/verbruik. |

`ingredientName` is een display-snapshot; Inventory Service beheert geen
Ingredient-entiteit. Een bevestigde bestelling verhoogt
`quantityReserved`. Annulering verlaagt die reservatie zonder de
`quantityOnHand` te verlagen. Bij `DELIVERED` worden zowel de
reservatie als de fysieke voorraad afgeboekt. Bijwerken van de
voorraad via de medewerker verhoogt `quantityOnHand`.

## Delivery Service - Delivery DB

| Entiteit | Belangrijkste velden | Relaties en regels |
|---|---|---|
| `DeliverySlot` | `id`, `deliveryDate`, `startsAt`, `endsAt`, `postalCodes`, `capacity` | Een slot hoort bij één bezorgdatum en tijdsvenster; capaciteit is begrensd. |
| `DeliveryRun` | `id`, `deliverySlotId`, `driverId`, `status` | Eén slot kan meerdere runs hebben; `driverId` komt uit de identity-header. |
| `DeliveryStop` | `id`, `deliveryRunId`, `orderId`, `customerId`, afleveradresvelden, `position`, `status` | FK naar DeliveryRun; order/customer IDs zijn extern. Eén stop per order. |
| `ProcessedEvent` | `eventId`, `processedAt` | Uniek event-ID voorkomt dubbele stopaanmaak of annulering. |
| `DeliveryOutboxEvent` | `eventId`, `eventType`, `payload`, `occurredAt`, `publishedAt`, `attempts` | Technische tabel; leverstatus en `delivery.status.changed` worden samen opgeslagen. Een publisher probeert niet-verzonden events opnieuw. |

Een stop bevat hetzelfde minimale afleveradres-snapshot als de Order. Dit
is een bewuste duplicatie: Delivery Service moet een route kunnen
uitvoeren zonder de Order DB te lezen. Slotbeschikbaarheid is gebaseerd
op datum, postcodegebied en aantal geplande stops. Een geannuleerde stop
maakt capaciteit opnieuw vrij.

## Notification Service

Notification Service heeft conform de case geen domeinentiteiten en
geen database. Ze logt `eventId`, `customerId`, `orderId` en het
meldingstype. Echte e-mail of andere externe notificatiekanalen zijn
buiten scope.

## Eigenaarschap en synchronisatie

- Recipe Service is de bron voor recepten en ingredienthoeveelheden.
- Order Service haalt de gekozen receptgegevens synchroon via Feign op,
  berekent ingredientvereisten en bewaart alleen IDs plus snapshots.
- Order Service controleert voorraad en slotcapaciteit synchroon vóór
  bevestiging. Deze check wijzigt geen voorraad of leverplanning.
- Na bevestiging voeren Inventory, Delivery en Notification hun acties
  asynchroon uit via RabbitMQ. De eenvoudige case gaat uit van
  opeenvolgende bestellingen; gelijktijdige voorraad-/slotchecks kunnen
  anders nog een race opleveren. Een latere uitbreiding kan daarvoor
  tijdelijke holds invoeren.
