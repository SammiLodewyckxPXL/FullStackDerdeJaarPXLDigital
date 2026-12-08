import { DemoUser } from '../app/shared/models/models';

export const environment = {
  production: false,
  apiUrl: 'http://localhost:8081/api',
  useMockBackend: false,
  defaultPostalCode: '3500',
  demoUsers: [
    {
      id: 'dd5729ad-46c1-4bf8-a7bd-85d3892e1b54',
      name: 'Jamie Vermeulen',
      role: 'KLANT',
    },
    {
      id: '11111111-1111-4111-8111-111111111111',
      name: 'Lien Verhoeven',
      role: 'MEDEWERKER',
    },
    {
      id: 'af91770f-43d6-4fef-95a9-1d3f25f17e25',
      name: 'Tom Peeters',
      role: 'CHAUFFEUR',
    },
  ] satisfies DemoUser[],
};
