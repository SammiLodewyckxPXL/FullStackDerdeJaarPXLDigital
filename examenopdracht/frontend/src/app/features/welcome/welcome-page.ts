import { Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AppShell } from '../../shared/layout/app-shell';
import { AuthService } from '../../core/auth/auth.service';
import { Role } from '../../shared/models/models';

interface WelcomeCard {
  icon: string;
  title: string;
  description: string;
  path: string;
  action: string;
  tag: string;
}

const CARDS: Record<Role, WelcomeCard[]> = {
  KLANT: [
    {
      icon: '✳',
      title: 'Weekmenu',
      description: 'Bekijk de recepten van deze week met bereidingstijd, personen en allergenen.',
      path: '/menu',
      action: 'Bekijk het menu',
      tag: 'US1',
    },
    {
      icon: '↗',
      title: 'Box samenstellen',
      description: 'Kies recepten, personen en een leverslot en plaats je bestelling.',
      path: '/checkout',
      action: 'Stel je box samen',
      tag: 'US2',
    },
    {
      icon: '◷',
      title: 'Mijn bestellingen',
      description: 'Volg de status van je bestellingen en annuleer zolang ze nog niet onderweg is.',
      path: '/orders',
      action: 'Bekijk bestellingen',
      tag: 'US3 · US6',
    },
  ],
  MEDEWERKER: [
    {
      icon: '✳',
      title: 'Weekmenu',
      description: 'Bekijk welke recepten deze week worden aangeboden.',
      path: '/menu',
      action: 'Bekijk het menu',
      tag: 'US1',
    },
    {
      icon: '＋',
      title: 'Recepten beheren',
      description: 'Voeg recepten met ingrediënten toe of pas bestaande recepten aan.',
      path: '/recipes/manage',
      action: 'Beheer recepten',
      tag: 'US1',
    },
    {
      icon: '▤',
      title: 'Voorraad',
      description: 'Zie welke ingrediënten opraken en vul de voorraad aan.',
      path: '/inventory',
      action: 'Beheer voorraad',
      tag: 'US4',
    },
  ],
  CHAUFFEUR: [
    {
      icon: '↗',
      title: 'Leveringen',
      description: 'Bekijk je rit en markeer stops als onderweg of geleverd.',
      path: '/deliveries',
      action: 'Open leveringen',
      tag: 'US5',
    },
  ],
};

@Component({
  selector: 'app-welcome-page',
  imports: [AppShell, RouterLink],
  template: `
    <app-shell>
      <section class="welcome-hero">
        <div>
          <p class="eyebrow">GOED ETEN, GOED GEVOEL</p>
          <h1 class="page-title">Welkom terug,<br /><em>{{ firstName() }}.</em></h1>
          <p class="lead">
            Alles voor deze week op één plek. Kies uit het weekmenu, stel je box samen en volg je
            bestelling van keuken tot deur.
          </p>
        </div>
        <aside class="welcome-note card card-pad">
          <span class="note-icon">✿</span>
          <strong>Vers gekozen, elke week</strong>
          <p>Wij houden de voorraad en de levering in de gaten, zodat jij alleen hoeft te kiezen.</p>
        </aside>
      </section>

      <section>
        <div class="section-head">
          <p class="eyebrow">WAT WIL JE DOEN?</p>
          <h2 class="section-title">Snel naar</h2>
        </div>
        <div class="welcome-grid">
          @for (card of cards(); track card.path) {
            <article class="welcome-card card">
              <div class="card-top">
                <span class="card-icon">{{ card.icon }}</span>
                <span class="badge neutral">{{ card.tag }}</span>
              </div>
              <h3>{{ card.title }}</h3>
              <p>{{ card.description }}</p>
              <a class="btn btn-primary" [routerLink]="card.path">{{ card.action }} →</a>
            </article>
          }
        </div>
      </section>
    </app-shell>
  `,
  styles: `
    .welcome-hero {
      display: grid;
      grid-template-columns: 1.6fr 1fr;
      gap: 48px;
      align-items: center;
      margin-bottom: 54px;
    }
    .welcome-hero em {
      color: var(--green);
      font-style: italic;
    }
    .welcome-note {
      display: grid;
      gap: 10px;
      background: #eef2e9;
    }
    .note-icon {
      font-size: 34px;
      color: var(--accent);
    }
    .welcome-note p {
      color: var(--muted);
      line-height: 1.6;
      font-size: 13px;
    }
    .section-head {
      margin-bottom: 18px;
    }
    .section-head h2 {
      margin-top: 6px;
    }
    .welcome-grid {
      display: grid;
      grid-template-columns: repeat(3, minmax(0, 1fr));
      gap: 20px;
    }
    .welcome-card {
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      gap: 14px;
      padding: 26px;
      min-height: 270px;
    }
    .card-top {
      display: flex;
      align-items: center;
      justify-content: space-between;
      width: 100%;
    }
    .card-icon {
      display: grid;
      place-items: center;
      width: 46px;
      height: 46px;
      border-radius: 14px;
      background: var(--green-soft);
      color: var(--green);
      font-size: 24px;
    }
    .welcome-card h3 {
      font-size: 24px;
    }
    .welcome-card p {
      color: var(--muted);
      font-size: 13px;
      line-height: 1.65;
      flex: 1;
    }
  `,
})
export class WelcomePage {
  readonly auth = inject(AuthService);

  readonly firstName = computed(() => this.auth.user()?.name.split(' ')[0] ?? 'klant');
  readonly cards = computed(() => {
    const role = this.auth.role();
    return role ? CARDS[role] : [];
  });
}
