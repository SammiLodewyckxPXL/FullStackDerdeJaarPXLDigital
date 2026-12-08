# Mise frontend

Angular 21-demo voor de maaltijdboxen-case. De klantstromen uit de opdracht zijn uitgewerkt: US1 (weekmenu), US2 (box samenstellen en bestellen), US3 (bestellingen volgen) en US6 (bestelling annuleren). US4 (voorraad) en US5 (leverronde) zijn als extra toegevoegd.

## Starten

```bash
npm install
npm start
```

Open daarna `http://localhost:4200`. Kies op de loginpagina een demo-profiel:

| Profiel | Rol | Toegang |
| --- | --- | --- |
| Jamie Vermeulen | `KLANT` | welkom, weekmenu, bestellen, bestellingen |
| Lien Verhoeven | `MEDEWERKER` | welkom, weekmenu, recepten beheren, voorraad |
| Tom Peeters | `CHAUFFEUR` | welkom, leveringen |

De demo-authenticatie is bewust nep: er worden geen tokens gebruikt. Elke `HttpClient`-request krijgt via `authInterceptor` de headers `X-USER` en `X-ROLE`. De sessie staat in `sessionStorage`.

## API en mock

Alle endpoints staan in `src/environments/environment.ts` en `environment.production.ts`:

- `apiUrl`: `http://localhost:8080/api` (alleen HTTP, JSON, UUID's als string).
- `useMockBackend`: `true` tijdens ontwikkeling, `false` in de productiebuild.
- De productiebuild gebruikt `environment.production.ts` via `fileReplacements` in `angular.json`.
- `mockApiInterceptor` simuleert de gateway in development: menu, slots, bestellingen, annulering, voorraad en ritten. Hij controleert ook rollen en geeft `ApiError`-responses terug (`code`, `message`, `status`, `path`, `timestamp`, `traceId`, `details`).

Zet `useMockBackend` op `false` om tegen de echte API Gateway te praten. De frontend wijzigt `openapi.yaml` niet; die file is het contract.

## State en navigatie

- NgRx SignalStores: `MenuStore`, `CheckoutStore`, `OrdersStore`, `InventoryStore`, `DeliveryStore`.
- `authGuard` blokkeert niet-aangemelde gebruikers en controleert optionele `data.roles` per route.
- `AppShell` toont rolafhankelijke navigatie en een vaste "← Terug naar welkom"-link.
- Annuleren is optimistisch: `OrdersStore.cancel()` zet het order meteen op `CANCELLED` en herstelt de vorige versie bij een fout.
- Medewerkers kunnen via **Recepten beheren** recepten voor een gekozen week toevoegen en aanpassen. Ingrediënten, hoeveelheden en eenheden worden per recept ingevuld.

## Mappenstructuur

De code onder `src/app` is gegroepeerd per verantwoordelijkheid:

```text
app/
├── core/auth/              # authenticatie, headers en routebeveiliging
├── features/
│   ├── auth/pages/         # login
│   ├── delivery/           # leveringen
│   ├── inventory/          # voorraad
│   ├── menu/               # weekmenu en receptenbeheer
│   ├── orders/              # bestellen en bestellingen opvolgen
│   └── welcome/             # startpagina per rol
├── shared/                  # modellen, layout en hulpfuncties
└── testing/                 # API-mocks en pagina-/service-integratietests
```

Binnen businessfeatures staan pagina's, API-clients (`data-access`) en SignalStores (`state`) apart. Unit-tests van auth, helpers en stores staan naast de code; cross-feature pagina- en API-tests staan in `testing`.

## Tests en coverage

```bash
npm run verify        # productiebuild + unit-tests met coverage
npm run test:coverage # Vitest via Angular CLI; rapport in coverage/frontend
npm run e2e           # Playwright (start zelf de dev-server)
npm run e2e:coverage  # Playwright + Monocart; rapport in coverage/e2e
```

Voor e2e is Chromium nodig: `npx playwright install chromium`. De rauwe V8/CSS-data staan tijdelijk in `e2e/coverage-data` en worden door `e2e/generate-coverage.mjs` omgezet naar onder andere `coverage/e2e/index.html` en `lcov.info`.

De Playwright-flow dekt: redirect naar login, inloggen als klant, menu filteren/selecteren, bestelling plaatsen, detail bekijken, annuleren en terug navigeren.
