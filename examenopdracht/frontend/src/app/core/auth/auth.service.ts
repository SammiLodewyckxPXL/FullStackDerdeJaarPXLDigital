import { computed, Injectable, signal } from '@angular/core';
import { DemoUser, Role } from '../../shared/models/models';

const STORAGE_KEY = 'mise-auth-user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly userState = signal<DemoUser | null>(this.readStoredUser());

  readonly user = this.userState.asReadonly();
  readonly role = computed<Role | null>(() => this.user()?.role ?? null);
  readonly userId = computed<string | null>(() => this.user()?.id ?? null);
  readonly isAuthenticated = computed(() => this.user() !== null);

  signIn(user: DemoUser): void {
    sessionStorage.setItem(STORAGE_KEY, JSON.stringify(user));
    this.userState.set(user);
  }

  signOut(): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.userState.set(null);
  }

  private readStoredUser(): DemoUser | null {
    const raw = sessionStorage.getItem(STORAGE_KEY);
    if (!raw) return null;

    try {
      const parsed = JSON.parse(raw) as Partial<DemoUser>;
      if (
        typeof parsed.id === 'string' &&
        typeof parsed.name === 'string' &&
        (parsed.role === 'KLANT' || parsed.role === 'MEDEWERKER' || parsed.role === 'CHAUFFEUR')
      ) {
        return { id: parsed.id, name: parsed.name, role: parsed.role };
      }
    } catch {
      sessionStorage.removeItem(STORAGE_KEY);
      return null;
    }

    sessionStorage.removeItem(STORAGE_KEY);
    return null;
  }
}
