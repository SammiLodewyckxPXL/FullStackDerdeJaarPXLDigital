import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { environment } from '../environments/environment';
import { AuthService } from './auth.service';
import { DemoUser } from './models';

@Component({
  selector: 'app-login-page',
  templateUrl: './login-page.html',
  styleUrl: './login-page.css',
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly environment = environment;
  readonly users: DemoUser[] = environment.demoUsers;
  readonly roleDetails: Record<DemoUser['role'], string> = {
    KLANT: 'Weekmenu & bestellingen',
    MEDEWERKER: 'Recepten & voorraad',
    CHAUFFEUR: 'Leveringen & ritten',
  };
  readonly roleIcons: Record<DemoUser['role'], string> = {
    KLANT: '♡',
    MEDEWERKER: '✳',
    CHAUFFEUR: '↗',
  };

  enter(user: DemoUser): void {
    this.auth.signIn(user);
    void this.router.navigate(['/welcome']);
  }
}
