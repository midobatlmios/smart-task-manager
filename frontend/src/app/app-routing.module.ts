// src/app/app-routing.module.ts
// VERSION MISE À JOUR — avec LayoutComponent pour les routes protégées

import { NgModule } from '@angular/core';
import { RouterModule } from '@angular/router';

import { routes } from './app.routes';

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}
