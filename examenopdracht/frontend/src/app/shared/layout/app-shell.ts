import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { Role } from '../models/models';

interface NavLink {
  label: string;
  path: string;
}

const LINKS: Record<Role, NavLink[]> = {
  KLANT: [
    { label: 'Welkom', path: '/welcome' },
    { label: 'Weekmenu', path: '/menu' },
    { label: 'Bestellen', path: '/checkout' },
    { label: 'Mijn bestellingen', path: '/orders' },
  ],
  MEDEWERKER: [
    { label: 'Welkom', path: '/welcome' },
    { label: 'Weekmenu', path: '/menu' },
    { label: 'Recepten beheren', path: '/recipes/manage' },
    { label: 'Voorraad', path: '/inventory' },
  ],
  CHAUFFEUR: [
    { label: 'Welkom', path: '/welcome' },
    { label: 'Leveringen', path: '/deliveries' },
  ],
};

@Component({
  selector: 'app-shell',
  imports: [RouterLink, RouterLinkActive],
  template: `
    <div class="app-shell">
      <header class="topbar">
        <a class="brand" routerLink="/welcome" aria-label="Mise, naar welkom">
          <span class="brand-mark">m</span>
          <span>mise<span class="brand-dot">.</span></span>
        </a>

        <nav class="main-nav" aria-label="Hoofdnavigatie">
          @for (link of links(); track link.path) {
            <a [routerLink]="link.path" routerLinkActive="active">{{ link.label }}</a>
          }
        </nav>

        <div class="topbar-actions">
          @if (auth.user(); as user) {
            <span class="user-chip">
              <span class="avatar">{{ initials() }}</span>
              <span><strong>{{ user.name }}</strong><small>{{ user.role }}</small></span>
            </span>
          }
          <button class="signout" type="button" (click)="signOut()">Uitloggen</button>
        </div>
      </header>

      <main class="page"><ng-content /></main>

      <footer class="app-footer">
        <a routerLink="/welcome">← Terug naar welkom</a>
        <span>MISE · CLIENT DEMO</span>
      </footer>
    </div>
  `,
})
export class AppShell {
  readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly links = computed(() => {
    const role = this.auth.role();
    return role ? LINKS[role] : [];
  });

  readonly initials = computed(() => {
    const name = this.auth.user()?.name ?? '';
    return name
      .split(' ')
      .filter(Boolean)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase() ?? '')
      .join('');
  });

  signOut(): void {
    this.auth.signOut();
    void this.router.navigate(['/login']);
  }
}
