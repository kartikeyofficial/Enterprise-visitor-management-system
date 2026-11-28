import { Routes } from '@angular/router';
import { HomeComponent } from './components/home/home.component';
import { RegisterComponent } from './components/register/register.component';
import { AdminComponent } from './components/admin/admin.component';
import { LoginComponent } from './components/login/login.component';
import { BadgeViewComponent } from './components/badge-view/badge-view.component';
import { DigiLockerPlatformComponent } from './components/digilocker-platform/digilocker-platform.component';
import { DigiLockerCallbackComponent } from './components/digilocker-callback/digilocker-callback.component';
import { adminGuard } from './guards/admin.guard';

export const routes: Routes = [
  { path: '', component: HomeComponent, title: 'Enterprise Visitor Management System' },
  { path: 'register', component: RegisterComponent, title: 'Visitor Registration & DigiLocker e-KYC' },
  { path: 'digilocker/platform', component: DigiLockerPlatformComponent, title: 'DigiLocker — MeriPehchaan OAuth 2.0 e-KYC' },
  { path: 'digilocker/callback', component: DigiLockerCallbackComponent, title: 'Completing DigiLocker Verification...' },
  { path: 'admin', component: AdminComponent, title: 'Reception Desk & QR Scanner', canActivate: [adminGuard] },
  { path: 'login', component: LoginComponent, title: 'System Login' },
  { path: 'badge/:passCode', component: BadgeViewComponent, title: 'Digital Visitor Badge' },
  { path: '**', redirectTo: '' }
];
