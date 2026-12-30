import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

/**
 * Page d'accueil publique : présente l'application aux visiteurs
 * et propose de se connecter ou de créer un compte.
 */
@Component({
  selector: 'app-home',
  imports: [RouterLink],
  templateUrl: './home.html',
  styleUrl: './home.css',
})
export class Home {
  /** Les atouts présentés sous le titre. */
  protected readonly features = [
    {
      icon: '📝',
      title: 'Notes',
      text: 'Écris tes idées, tâches et souvenirs, avec une date si besoin.',
    },
    {
      icon: '🏷️',
      title: 'Catégories',
      text: 'Range tes notes par thème, chacun avec sa couleur.',
    },
    {
      icon: '⏰',
      title: 'Suivi',
      text: 'Brouillon, en cours, terminée : et un badge quand une note est en retard.',
    },
  ];
}
