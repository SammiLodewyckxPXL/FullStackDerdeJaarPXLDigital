# Beslissingen – Maaltijdboxen aan huis

## Week 1 – Servicegrenzen en architectuur

- **Gedaan:** Recipe, config, discoverry en api-gateway services gemaakt (geen functionaliteit) en het c4 model level2.
- **Openstaand:** De services hebben nog geen businessfunctionaliteit. Entities, repositories, endpoints, events en tests moeten per service worden uitgewerkt.
- **Beslissing:** Elke microservice krijgt een eigen verantwoordelijkheid en, waar van toepassing, een eigen databank.
- **Waarom:** Hierdoor blijven de services onafhankelijker, beter onderhoudbaar en kunnen ze afzonderlijk aangepast en uitgebreid worden.
- **Extra keuze:** Notification krijgt geen eigen databank, omdat deze service enkel meldingen verstuurt en geen eigen bedrijfsgegevens moet bewaren.

## Week 2 

- Niets gedaan.

## Week 3 – Full-stack implementatie

- **Gedaan:** De businessfunctionaliteit voor US1–US6 is uitgewerkt in Recipe, Order, Inventory, Delivery en Notification Service, met eigen gegevensopslag per service en API-endpoints via de Gateway.
- **Communicatie:** Bestellingen controleren recept, voorraad en leverslot synchroon; bevestigingen, annuleringen en leverstatussen worden via RabbitMQ-events verwerkt. Consumers verwerken events idempotent.
- **Beslissing:** De API-contracten, DTO's, rollen en servicelogica zijn afgestemd op `openapi.yaml`; Notification bewaart geen databasegegevens.
- **Documentatie en verificatie:** `API-CONTRACT.md` en `DOMAIN-MODEL.md` beschrijven de endpoints, entiteiten en events. De services hebben API- en integratietests en kunnen met Docker Compose gestart worden.

## Week 4 – Receptenbeheer en demo-opzet

- **Gedaan:** Medewerkers kunnen recepten aanmaken en aanpassen, inclusief ingrediënten, hoeveelheden, allergenen, tags en de week waarin het recept wordt aangeboden.
- **Frontend:** De medewerkerinterface heeft een receptenoverzicht per week en een formulier voor toevoegen en aanpassen; de routes zijn rolbeveiligd.
- **Demo-opzet:** De seeders vullen recepten en weekmenu's, voorraad, leverslots en demo-bestellingen idempotent aan. De seederhorizon en het seeden per service zijn instelbaar.
- **Structuur en verificatie:** De Angular-code is per feature ingedeeld, met gedeelde onderdelen en tests apart. Seeder-, API- en frontendtests zijn toegevoegd of bijgewerkt.

## Week 5 – PostgreSQL-integratie en leverstatus-outbox

- **Testen:** Delivery heeft een Testcontainers-integratietest die JPA-relaties en adresvelden opslaat en terugleest op echte PostgreSQL. De bestaande snelle API-tests blijven H2 gebruiken.
- **Betrouwbaarheid:** Leverstatus en `delivery.status.changed` worden atomair in de Delivery-database opgeslagen. Een periodieke outbox-publisher probeert bij brokeruitval opnieuw; event-ID's ondersteunen idempotente verwerking.
- **Verificatie:** De Delivery API-tests slagen, inclusief een foutscenario waarin RabbitMQ faalt en het event later opnieuw wordt verzonden. De Testcontainers-test vereist een beschikbare Docker-engine.

## Contract- en domeinbeslissingen

- **Casecriteria gecontroleerd:** US1 bevat weekmenu lezen én receptbeheer door medewerkers; US3 vraagt een lijst eigen bestellingen; US2 vraagt een synchrone voorraad- en slotcontrole; US5 moet ook Order Service op de hoogte brengen van de leverstatus.
- **API-contract:** `openapi.yaml` is de machineleesbare contractbron. `X-USER` en `X-ROLE` vormen de oefen-authenticatie; echte verificatie of tokens zijn volgens de case niet nodig.
- **Domeingrenzen:** geen Customer Service; Order bewaart het afleveradres als bestelsnapshot. Delivery bewaart een eigen snapshot voor route-uitvoering. IDs over servicegrenzen zijn waarden, geen gedeelde databaseforeign keys.
- **Events:** `order.confirmed` heeft drie queues (Inventory, Delivery, Notification). `order.cancelled` geeft reservaties vrij en annuleert stops. `delivery.status.changed` actualiseert Order en laat Inventory/Notification reageren.
- **Vereenvoudiging:** Notification bewaart geen gegevens en logt meldingen; routeoptimalisatie en echte e-mail zijn buiten scope. De kernfunctionaliteit voor US1–US6 en bijbehorende tests zijn geïmplementeerd.

