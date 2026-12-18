import { inject } from '@angular/core';
import { CanActivateFn, Router, Routes } from '@angular/router';

const accountLink: CanActivateFn = route => {
  const params = route.queryParamMap;
  if (params.has('verify') || params.has('reset')) {
    return inject(Router).createUrlTree(['/ingresar'], { queryParams: route.queryParams });
  }
  return true;
};

export const routes: Routes = [
  { path: '', pathMatch: 'full', canActivate: [accountLink], loadComponent: () => import('./landing').then(m => m.Landing) },
  { path: 'ingresar', loadComponent: () => import('./auth-screen').then(m => m.AuthScreen) },
  { path: '**', redirectTo: '' },
];
