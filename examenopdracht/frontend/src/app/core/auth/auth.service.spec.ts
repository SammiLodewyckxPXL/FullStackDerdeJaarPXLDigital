import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';
import { DemoUser } from '../../shared/models/models';

const KLANT: DemoUser = {
  id: 'dd5729ad-46c1-4bf8-a7bd-85d3892e1b54',
  name: 'Jamie Vermeulen',
  role: 'KLANT',
};

describe('AuthService', () => {
  beforeEach(() => sessionStorage.clear());

  it('signs in, exposes derived state and stores the user', () => {
    const auth = TestBed.inject(AuthService);

    auth.signIn(KLANT);

    expect(auth.user()).toEqual(KLANT);
    expect(auth.role()).toBe('KLANT');
    expect(auth.userId()).toBe(KLANT.id);
    expect(auth.isAuthenticated()).toBe(true);
    expect(JSON.parse(sessionStorage.getItem('mise-auth-user') ?? 'null')).toEqual(KLANT);
  });

  it('restores a valid stored user', () => {
    sessionStorage.setItem('mise-auth-user', JSON.stringify(KLANT));

    const auth = TestBed.inject(AuthService);

    expect(auth.user()).toEqual(KLANT);
    expect(auth.isAuthenticated()).toBe(true);
  });

  it('discards invalid stored data', () => {
    sessionStorage.setItem('mise-auth-user', JSON.stringify({ id: 'x', name: 'X', role: 'ADMIN' }));

    const auth = TestBed.inject(AuthService);

    expect(auth.user()).toBeNull();
    expect(sessionStorage.getItem('mise-auth-user')).toBeNull();
  });

  it('signs out and clears the stored user', () => {
    const auth = TestBed.inject(AuthService);
    auth.signIn(KLANT);

    auth.signOut();

    expect(auth.user()).toBeNull();
    expect(auth.role()).toBeNull();
    expect(auth.isAuthenticated()).toBe(false);
    expect(sessionStorage.getItem('mise-auth-user')).toBeNull();
  });
});
