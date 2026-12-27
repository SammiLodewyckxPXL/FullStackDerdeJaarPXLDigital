# Plan van aanpak -- Maaltijdboxen aan huis

## 1\. Doel en aanpak

Voor de applicatie **Maaltijdboxen aan huis** bouwen we een
Angular-frontend en een backend op basis van Spring Boot-microservices.
De architectuur wordt vooraf vastgelegd, zodat de verantwoordelijkheden
van de services en hun onderlinge communicatie duidelijk zijn voordat de
implementatie start.

De frontend communiceert via één centraal toegangspunt: de API Gateway.
De backend gebruikt synchrone communicatie wanneer een service
onmiddellijk een antwoord nodig heeft en asynchrone communicatie wanneer
verdere verwerking onafhankelijk mag gebeuren.

## 2\. Projectstructuur

De opdracht wordt ondergebracht in de bestaande repository:

``` text
examenopdracht/
├── frontend/
│   └── Angular-applicatie
├── backend/
│   ├── api-gateway/
│   ├── discovery-service/
│   ├── config-service/
│   ├── recipe-service/
│   ├── order-service/
│   ├── inventory-service/
│   ├── delivery-service/
│   └── notification-service/
├── README.md
└── BESLISSINGEN.md
```

## 3\. Servicegrenzen en verantwoordelijkheden

Elke businessservice is verantwoordelijk voor een afgebakend onderdeel
van het domein en beheert zijn eigen gegevens. Een service leest of
wijzigt niet rechtstreeks de database van een andere service.

\---

Service           Verantwoordelijkheid   Entiteiten /       Database
gegevens

\---

Recipe Service    Recepten en            Recipe, Ingredient Recipe DB
ingrediënten van  
recepten beheren

Order Service     Bestellingen en        Order, OrderLine   Order DB
bestelregels beheren

Inventory Service Beschikbare voorraad   StockItem          Inventory DB
beheren en  
ingrediënten  
reserveren of  
vrijgeven

Delivery Service  Leverslots en          DeliverySlot,      Delivery DB
leveringen beheren     DeliveryRun

Notification      Meldingen versturen    Geen eigen         Geen database
Service           naar klanten           domeinentiteiten  
vereist
---

**Motivatie van de grenzen:** recepten, bestellingen, voorraad,
leveringen en meldingen hebben elk een eigen verantwoordelijkheid en
kunnen afzonderlijk evolueren. De service die eigenaar is van bepaalde
gegevens, blijft verantwoordelijk voor het lezen en wijzigen ervan.
Andere services gebruiken de API of berichten van die service.

## 4\. Infrastructuur en architectuur

De oplossing bevat naast de vijf businessservices ook de volgende
infrastructuurcomponenten:

* **Angular Frontend:** gebruikersinterface voor klanten, medewerkers
en chauffeurs.
* **API Gateway:** enige ingang voor de frontend. Routeert
HTTP-aanvragen naar de juiste backendservice. CORS wordt op de
Gateway ingesteld.
* **Discovery Service (Eureka):** registreert welke services
beschikbaar zijn. Services registreren zich bij Eureka; de Gateway
en services kunnen de geregistreerde locaties opvragen.
* **Config Service:** levert centrale configuratie aan de Gateway en
de microservices. De configuratie kan in een
Git-configuratierepository worden bijgehouden.
* **RabbitMQ:** message broker voor asynchrone events tussen services.
* **Feign:** wordt gebruikt voor synchrone REST-aanroepen tussen
microservices.
* **Circuit breaker:** beschermt synchrone communicatie wanneer een
afhankelijke service niet beschikbaar is.
* **Micrometer Tracing:** helpt om aanvragen en hun trace-ID doorheen
de verschillende services te volgen.

### Communicatieoverzicht

<img width="739" height="722" alt="image" src="https://github.com/user-attachments/assets/45696c5b-01bf-43fa-9363-d2b075357db6" />


In het definitieve C4 Level 2-diagram worden de businessservices,
databases en infrastructuur als afzonderlijke containers getoond.
Synchrone REST/Feign-verbindingen worden met volle pijlen aangeduid.
Asynchrone RabbitMQ-berichten en infrastructuurverbindingen worden met
gestippelde pijlen aangeduid.

## 5\. Communicatie tussen services

### 5.1 Synchrone communicatie

Bij synchrone communicatie wacht de aanroepende service op een antwoord.
Dit gebruiken we wanneer het antwoord nodig is om de huidige bewerking
te kunnen afronden.

Voorbeeld bij het plaatsen van een bestelling: - Order Service vraagt
via Feign aan Inventory Service of de benodigde voorraad beschikbaar
is. - Order Service vraagt via Feign aan Delivery Service of er nog
capaciteit is in het gekozen leverslot. - Als een controle niet slaagt
of de vereiste service niet tijdig antwoordt, wordt de bestelling niet
bevestigd. - Bij onvoldoende voorraad of onvoldoende capaciteit krijgt
de frontend een duidelijke foutmelding, bijvoorbeeld HTTP 409 Conflict.

### 5.2 Asynchrone communicatie

Bij asynchrone communicatie publiceert een service een bericht op
RabbitMQ. De producer hoeft niet te wachten tot alle consumers hun werk
hebben uitgevoerd.

Na een succesvolle bestelling publiceert Order Service het event
`order.confirmed`. Drie services verwerken dit event onafhankelijk: -
Inventory Service reserveert de nodige ingrediënten. - Delivery Service
plant de levering. - Notification Service verstuurt een bevestiging.

Deze vervolgstappen mogen de initiële bevestiging van de bestelling niet
blokkeren of doen mislukken. De consumers moeten berichten veilig kunnen
verwerken, zodat een opnieuw afgeleverd bericht niet tot dubbele
verwerking leidt.

## 6\. User stories en flows

De onderstaande flows volgen de officiële case-opdracht. De definitieve
request- en responsecontracten staan in [`openapi.yaml`](./openapi.yaml);
het domeinmodel en de eventpayloads staan in
[`DOMAIN-MODEL.md`](./DOMAIN-MODEL.md) en
[`API-CONTRACT.md`](./API-CONTRACT.md).

### US1 -- Weekrecepten bekijken

1. De klant opent de receptenpagina in de Angular-frontend.
2. Angular stuurt een aanvraag naar de API Gateway.
3. De Gateway routeert de aanvraag naar Recipe Service.
4. Recipe Service haalt de recepten en bijhorende ingrediënten op uit
Recipe DB.
5. Recipe Service stuurt de gegevens terug via de Gateway naar Angular.
6. Een medewerker kan via Recipe Service recepten met ingredienten
toevoegen en volledig aanpassen.

**Communicatie:** synchrone HTTP/REST.

API:

``` http
GET /api/recipes
GET /api/recipes/{id}
POST /api/recipes
PUT /api/recipes/{id}
```

### US2 -- Een box samenstellen en bestellen

1. De klant selecteert recepten, het aantal personen, een leverslot en
een afleveradres in Angular. Beschikbare slots worden opgehaald voor
datum en postcode.
2. Angular stuurt de bestelling naar de API Gateway.
3. De Gateway routeert de aanvraag naar Order Service.
4. Order Service haalt via Feign de gekozen recepten en
ingredienthoeveelheden op bij Recipe Service en vraagt via Feign aan
Inventory Service of de benodigde ingrediënten beschikbaar zijn.
5. Order Service vraagt via Feign aan Delivery Service of het gekozen
leverslot nog capaciteit heeft.
6. Als voorraad of capaciteit onvoldoende is, wordt de bestelling niet
aanvaard. Order Service geeft een duidelijke fout terug,
bijvoorbeeld HTTP 409 Conflict.
7. Als beide controles slagen, slaat Order Service de bestelling en
bestelregels op in Order DB en bevestigt de bestelling.
8. Order Service publiceert het event `order.confirmed` naar RabbitMQ.
9. Inventory Service, Delivery Service en Notification Service
consumeren het event en voeren hun eigen vervolgactie uit.

**Communicatie:** - Voorraadcontrole: synchroon via Feign. -
Capaciteitscontrole: synchroon via Feign. - Verdere verwerking na
bevestiging: asynchroon via RabbitMQ.

API:

``` http
GET /api/deliveries/slots?postalCode={code}&date={date}
POST /api/orders
```

### US3 -- Bestelling opvolgen

1. De klant vraagt de status van een bestelling op in Angular.
2. Angular stuurt de aanvraag via de API Gateway naar Order Service.
3. Order Service haalt de eigen bestellingen en actuele status op uit
Order DB, gefilterd op de gebruiker in de request-header.
4. Order Service stuurt de gegevens terug via de Gateway naar Angular.

**Communicatie:** synchrone HTTP/REST.

API:

``` http
GET /api/orders
GET /api/orders/{id}
```

### US4 -- Voorraad beheren

1. Een medewerker opent het voorraadbeheer in Angular.
2. Angular vraagt via de API Gateway de voorraad op bij Inventory
Service.
3. Inventory Service leest de voorraadgegevens uit Inventory DB.
4. De medewerker past een voorraaditem aan.
5. Angular stuurt de wijziging via de Gateway naar Inventory Service.
6. Inventory Service valideert de wijziging en slaat ze op in Inventory
DB.

**Communicatie:** synchrone HTTP/REST.

API:

``` http
GET /api/inventory
PATCH /api/inventory/{ingredientId}
```

### US5 -- Levering uitvoeren

1. De chauffeur vraagt de eigen leverronde en leverstops op via Angular.
2. Angular stuurt de aanvraag via de API Gateway naar Delivery Service.
3. Delivery Service haalt de leveringen op uit Delivery DB.
4. De chauffeur voert een levering uit en registreert de nieuwe status.
5. Delivery Service valideert en bewaart de statuswijziging in Delivery
DB.
6. Als de klant over de statuswijziging geïnformeerd moet worden,
publiceert Delivery Service een event naar RabbitMQ.
7. Order Service werkt de orderstatus bij op basis van het event;
Inventory Service boekt de reservatie bij `DELIVERED` af en Notification
Service logt de statusmelding. Echte e-mail valt buiten de case.

**Communicatie:** - Leveringen ophalen en status wijzigen: synchrone
HTTP/REST. - Melding versturen: asynchroon via RabbitMQ.

API:

``` http
GET /api/deliveries
PATCH /api/deliveries/{deliveryStopId}/status
```

### US6 -- Bestelling annuleren

1. De klant vraagt via Angular om een bestelling te annuleren.
2. Angular stuurt de aanvraag via de API Gateway naar Order Service.
3. Order Service controleert of de bestelling volgens de bedrijfsregels
nog geannuleerd mag worden.
4. Als annuleren niet meer toegelaten is, geeft Order Service een
duidelijke foutmelding terug.
5. Als annuleren wel toegelaten is, wijzigt Order Service de status in
Order DB.
6. Order Service publiceert een annulerings-event, bijvoorbeeld
`order.cancelled`, naar RabbitMQ.
7. Inventory Service verwerkt het event en geeft eventueel
gereserveerde voorraad vrij.
8. Delivery Service verwerkt het event en annuleert de geplande
levering indien dat nog mogelijk is.
9. Notification Service kan de klant informeren over de annulering.

**Communicatie:** - Annulering controleren en registreren: synchrone
HTTP/REST. - Vrijgeven van voorraad, aanpassen van levering en melding:
asynchroon via RabbitMQ.

API:

``` http
PATCH /api/orders/{id}/cancel
```

## 7\. Definitief API-overzicht

| Service | Methode | Pad |
|---|---|---|
| Recipe | GET | `/api/recipes` |
| Recipe | GET | `/api/recipes/{id}` |
| Recipe | POST | `/api/recipes` |
| Recipe | PUT | `/api/recipes/{id}` |
| Order | GET | `/api/orders` |
| Order | GET | `/api/orders/{id}` |
| Order | POST | `/api/orders` |
| Order | PATCH | `/api/orders/{id}/cancel` |
| Inventory | GET | `/api/inventory` |
| Inventory | PATCH | `/api/inventory/{ingredientId}` |
| Delivery | GET | `/api/deliveries/slots` |
| Delivery | GET | `/api/deliveries` |
| Delivery | PATCH | `/api/deliveries/{deliveryStopId}/status` |

De contractdetails en foutresponses zijn vastgelegd in
[`API-CONTRACT.md`](./API-CONTRACT.md) en [`openapi.yaml`](./openapi.yaml).
De database-entiteiten, relaties en eventrouting staan in
[`DOMAIN-MODEL.md`](./DOMAIN-MODEL.md).

## 8\. Foutafhandeling en betrouwbaarheid

* Bij onvoldoende voorraad of geen beschikbare capaciteit wordt een
bestelling niet bevestigd.
* De synchrone Feign-aanroepen krijgen time-outs en een passende
foutafhandeling.
* Een circuit breaker voorkomt dat een onbeschikbare afhankelijke
service onbeperkt nieuwe aanvragen veroorzaakt.
* Fouten bij asynchrone verwerking mogen de reeds bevestigde
bestelling niet ongedaan maken.
* Consumers verwerken events idempotent, zodat dubbele levering van
een bericht geen dubbele reservatie of melding veroorzaakt.
* Micrometer Tracing wordt gebruikt om aanvragen over de verschillende
services te kunnen opvolgen.

## 9\. Bewuste vereenvoudigingen

* Er wordt één API Gateway gebruikt als toegangspunt voor de
Angular-frontend.
* Elke businessservice beheert één eigen database; Notification
Service heeft geen database.
* De leverplanning gebruikt een eenvoudige indeling in leverslots en
leverrondes. Complexe routeoptimalisatie wordt niet voorzien.
* De voorraad- en capaciteitscontrole gebeuren synchroon vóór de
bestelling wordt bevestigd.
* De verdere verwerking van een bevestigde bestelling gebeurt
asynchroon via RabbitMQ.
* De API-paden en DTO's worden eenvoudig gehouden en afgestemd op de
user stories.

## 10\. Beslissingen en voortgang

De wekelijkse voortgang en architectuurbeslissingen worden bijgehouden
in `BESLISSINGEN.md`. Dat bestand wordt bij elke projectweek aangevuld
met drie tot vijf regels over wat uitgevoerd is, wat nog openstaat en
welke keuzes gemaakt zijn.

Eerste beslissing: - De backend wordt opgesplitst in Recipe, Order,
Inventory, Delivery en Notification Service. - Elke businessservice is
eigenaar van haar eigen gegevens en database; Notification Service
krijgt geen database. - De API Gateway wordt het enige toegangspunt voor
de frontend. - Feign wordt gebruikt voor synchrone controles; RabbitMQ
voor asynchrone events. - Deze servicegrenzen worden gekozen om
verantwoordelijkheden duidelijk te scheiden en services onafhankelijk te
kunnen ontwikkelen.

## 11\. Contractbeslissingen en implementatie

De paden, DTO's, validaties, rollen, foutcodes, entiteiten en
eventpayloads zijn gecontroleerd tegenover de officiële case-opdracht.
De backend gebruikt de voorgeschreven `X-USER`- en `X-ROLE`-headers; er
wordt geen echt authenticatiesysteem gebouwd. De exacte keuzes en
vereenvoudigingen zijn vastgelegd in de gelinkte contract- en
domeinbestanden.

`openapi.yaml` is de bron voor de frontend. Zodra de week-10 spec wordt
getagd, wordt die niet gewijzigd zonder de frontend bewust mee aan te
passen. De controllers, DTO-klassen, entities, repositories,
RabbitMQ-listeners/publishers en tests zijn voor US1-US6 geïmplementeerd.
De services bevatten demo-seeddata zodat het weekmenu, de voorraad, de
leverslots en de bestellingen meteen bruikbaar zijn.

### Demo-seeddata

De seeders zijn idempotent: bij elke opstart worden ontbrekende gegevens
aangevuld zonder bestaande records te overschrijven of te dupliceren.

* **Recipe Service** maakt de zes vaste demo-recepten aan en vult voor de
  huidige week tot en met drie maanden vooruit elke week met die zes
  recepten.
* **Delivery Service** maakt voor elke dag van vandaag tot en met drie
  maanden vooruit twee leverslots (17:00-19:00 en 19:00-21:00) en seedt
  één demo-leverrit met stop voor de chauffeur.
* **Inventory Service** vult ontbrekende voorraaditems aan en vult een
  item opnieuw aan wanneer de voorraad onder de drempel zakt.
* **Order Service** seedt twee demo-bestellingen voor de vaste klant.

De horizon is instelbaar met `DEMO_SEED_HORIZON_MONTHS` (standaard `3`).
Per service kan seeden worden uitgeschakeld met `RECIPE_SEED_ENABLED`,
`DELIVERY_SEED_ENABLED`, `INVENTORY_SEED_ENABLED` of
`ORDER_SEED_ENABLED` (standaard `true`).

## Backend starten met Docker Compose

Start vanuit de repositoryroot (`examenopdracht`):

```powershell
docker compose up --build
```

De root-Compose-file is [docker-compose.yml](docker-compose.yml); de bestaande backend-Compose-file blijft ook beschikbaar in [backend/docker-compose.yml](backend/docker-compose.yml). De poorten aan de hostzijde zijn standaard `8080` (Gateway), `8761`
(Eureka), `8888` (Config), `5672` (RabbitMQ) en `15672` (RabbitMQ
beheer). Je kunt ze aanpassen door `backend/.env.example` naar `.env`
te kopiëren naar `.env` in de repositoryroot en de gewenste variabelen te wijzigen. Compose leest `.env`
automatisch vanuit de repositoryroot; niet-ingestelde poorten behouden hun
standaardwaarde. Alleen de hostpoorten veranderen; de containerpoorten
voor communicatie tussen services blijven vast.

Dit bouwt en start de Gateway, alle services, vier afzonderlijke
PostgreSQL-databases en RabbitMQ. De API Gateway is bereikbaar op
`http://localhost:8080`; Eureka op `http://localhost:8761` en de
RabbitMQ-beheerpagina op `http://localhost:15672`.

Voor lokaal gebruik gebruikt Compose tijdelijke RabbitMQ-inloggegevens
en PostgreSQL trust-authenticatie binnen het interne Docker-netwerk.
Gebruik deze configuratie niet voor productie. Pas de RabbitMQ-waarden
aan via `RABBITMQ_USERNAME` en `RABBITMQ_PASSWORD` indien nodig.
`docker compose down` stopt de containers maar behoudt de databasevolumes.

