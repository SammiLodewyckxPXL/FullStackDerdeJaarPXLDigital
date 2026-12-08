import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, provideRouter, Router, RouterStateSnapshot, UrlTree } from '@angular/router';
import { AuthService } from './auth.service';
import { authGuard } from './auth.guard';
import { DemoUser } from '../../shared/models/models';

const KLANT: DemoUser = { id: 'user-1', name: 'Jamie', role: 'KLANT' };
const CHAUFFEUR: DemoUser = { id: 'user-2', name: 'Tom', role: 'CHAUFFEUR' };

function routeWithRoles(roles?: string[]): ActivatedRouteSnapshot {
  return { data: roles ? { roles } : {} } as unknown as ActivatedRouteSnapshot;
}

describe('authGuard', () => {
  const state = {} as RouterStateSnapshot;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
  });

  function run(roles?: string[]) {
    return TestBed.runInInjectionContext(() => authGuard(routeWithRoles(roles), state));
  }

  function url(result: unknown): string {
    const router = TestBed.inject(Router);
    return router.serializeUrl(result as UrlTree);
  }

  it('redirects anonymous users to login', () => {
    expect(url(run())).toBe('/login');
  });

  it('redirects users with the wrong role to welcome', () => {
    TestBed.inject(AuthService).signIn(CHAUFFEUR);

    expect(url(run(['KLANT']))).toBe('/welcome');
  });

  it('allows an authenticated user with an allowed role', () => {
    TestBed.inject(AuthService).signIn(KLANT);

    expect(run(['KLANT'])).toBe(true);
    expect(run()).toBe(true);
  });
});
