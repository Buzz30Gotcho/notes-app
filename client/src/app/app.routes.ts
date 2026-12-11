import { Routes } from '@angular/router';

import { authGuard } from './auth/auth.guard';
import { Login } from './auth/login/login';
import { Profile } from './auth/profile/profile';
import { Register } from './auth/register/register';
import { CategoryList } from './categories/category-list/category-list';
import { NoteList } from './notes/note-list/note-list';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'register', component: Register },
  // Pages protégées : le guard renvoie vers /login si personne n'est connecté
  { path: 'profile', component: Profile, canActivate: [authGuard] },
  { path: 'categories', component: CategoryList, canActivate: [authGuard] },
  { path: 'notes', component: NoteList, canActivate: [authGuard] },
  // Page d'accueil : les notes (le guard renvoie vers /login si personne n'est connecté)
  { path: '', redirectTo: 'notes', pathMatch: 'full' },
];
