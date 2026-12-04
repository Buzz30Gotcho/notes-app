import { Routes } from '@angular/router';

import { authGuard } from './auth/auth.guard';
import { Login } from './auth/login/login';
import { Profile } from './auth/profile/profile';
import { Register } from './auth/register/register';
import { CategoryList } from './categories/category-list/category-list';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'register', component: Register },
  // Page protégée : le guard renvoie vers /login si personne n'est connecté
  { path: 'profile', component: Profile, canActivate: [authGuard] },
  { path: 'categories', component: CategoryList },
  { path: '', redirectTo: 'register', pathMatch: 'full' },
];
