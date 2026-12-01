# Beslissingen – Maaltijdboxen aan huis

## Week 1 – Servicegrenzen en architectuur

- **Gedaan:** Recipe, config, discoverry en api-gateway services gemaakt (geen functionaliteit) en het c4 model level2.
- **Openstaand:** De services hebben nog geen businessfunctionaliteit. Entities, repositories, endpoints, events en tests moeten per service worden uitgewerkt.
- **Beslissing:** Elke microservice krijgt een eigen verantwoordelijkheid en, waar van toepassing, een eigen databank.
- **Waarom:** Hierdoor blijven de services onafhankelijker, beter onderhoudbaar en kunnen ze afzonderlijk aangepast en uitgebreid worden.
- **Extra keuze:** Notification krijgt geen eigen databank, omdat deze service enkel meldingen verstuurt en geen eigen bedrijfsgegevens moet bewaren.

## Week 2 

- Niets gedaan.

## Contract- en domeinbeslissingen

- **Casecriteria gecontroleerd:** US1 bevat weekmenu lezen én receptbeheer door medewerkers; US3 vraagt een lijst eigen bestellingen; US2 vraagt een synchrone voorraad- en slotcontrole; US5 moet ook Order Service op de hoogte brengen van de leverstatus.
- **API-contract:** `openapi.yaml` is de machineleesbare contractbron. `X-USER` en `X-ROLE` vormen de oefen-authenticatie; echte verificatie of tokens zijn volgens de case niet nodig.
- **Domeingrenzen:** geen Customer Service; Order bewaart het afleveradres als bestelsnapshot. Delivery bewaart een eigen snapshot voor route-uitvoering. IDs over servicegrenzen zijn waarden, geen gedeelde databaseforeign keys.
- **Events:** `order.confirmed` heeft drie queues (Inventory, Delivery, Notification). `order.cancelled` geeft reservaties vrij en annuleert stops. `delivery.status.changed` actualiseert Order en laat Inventory/Notification reageren.
- **Vereenvoudiging:** Notification bewaart geen gegevens en logt meldingen; routeoptimalisatie en echte e-mail zijn buiten scope. De volledige implementatie en tests staan nog open.

