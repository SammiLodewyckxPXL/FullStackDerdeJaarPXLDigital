import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';
import { authInterceptor } from './auth.interceptor';
import { DemoUser } from '../../shared/models/models';

const KLANT: DemoUser = {
  id: 'user-1',
  name: 'Jamie Vermeulen',
  role: 'KLANT',
};

describe('authInterceptor', () => {
  let http: HttpClient;
  let controller: HttpTestingController;
  let auth: AuthService;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    controller = TestBed.inject(HttpTestingController);
    auth = TestBed.inject(AuthService);
  });

  afterEach(() => controller.verify());

  it('adds X-USER and X-ROLE for an authenticated user', () => {
    auth.signIn(KLANT);

    http.get('/api/orders').subscribe();
    const request = controller.expectOne('/api/orders');

    expect(request.request.headers.get('X-USER')).toBe('user-1');
    expect(request.request.headers.get('X-ROLE')).toBe('KLANT');
    request.flush([]);
  });

  it('leaves anonymous requests untouched', () => {
    http.get('/api/recipes').subscribe();
    const request = controller.expectOne('/api/recipes');

    expect(request.request.headers.has('X-USER')).toBe(false);
    expect(request.request.headers.has('X-ROLE')).toBe(false);
    request.flush([]);
  });
});
