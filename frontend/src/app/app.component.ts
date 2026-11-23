import { Component, OnInit } from '@angular/core';
import { KeycloakService } from 'keycloak-angular';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  title = 'E-Commerce Secured Portal';
  isAuthenticated = false;
  username = '';
  roles: string[] = [];

  constructor(private readonly keycloakService: KeycloakService) {}

  async ngOnInit(): Promise<void> {
    this.isAuthenticated = await this.keycloakService.isLoggedIn();
    if (this.isAuthenticated) {
      const profile = await this.keycloakService.loadUserProfile();
      this.username = profile.username ?? profile.firstName ?? 'user';
      this.roles = this.keycloakService.getUserRoles(true);
    }
  }

  login(): void {
    this.keycloakService.login({ redirectUri: window.location.origin });
  }

  logout(): void {
    this.keycloakService.logout(window.location.origin);
  }

  hasRole(role: string): boolean {
    return this.roles.includes(role);
  }
}
