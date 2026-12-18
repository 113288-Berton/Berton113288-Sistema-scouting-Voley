import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { catchError, map, of, switchMap, tap } from 'rxjs';

export type AppUser = { id:number; nombre:string; email:string; tema:string; emailVerificado:boolean };

@Injectable({ providedIn:'root' })
export class AuthService {
  private readonly http=inject(HttpClient);
  readonly user=signal<AppUser|null>(null);
  readonly initialized=signal(false);

  initialize(){
    this.http.get('/api/auth/csrf',{responseType:'text'}).pipe(
      switchMap(()=>this.http.get<AppUser>('/api/auth/me')),
      catchError(()=>of(null)),
    ).subscribe(user=>{this.user.set(user);this.initialized.set(true);});
  }
  login(email:string,password:string){return this.http.post<AppUser>('/api/auth/login',{email,password}).pipe(tap(user=>this.user.set(user)));}
  register(nombre:string,email:string,password:string){return this.http.post<AppUser>('/api/auth/register',{nombre,email,password}).pipe(tap(user=>{if(user.emailVerificado)this.user.set(user);}));}
  logout(){return this.http.post<void>('/api/auth/logout',{}).pipe(tap(()=>this.user.set(null)));}
  updateProfile(profile:Pick<AppUser,'nombre'|'email'|'tema'>){return this.http.put<AppUser>('/api/profile',profile).pipe(tap(user=>this.user.set(user)));}
  changePassword(passwordActual:string,passwordNueva:string){return this.http.put<void>('/api/profile/password',{passwordActual,passwordNueva});}
  forgotPassword(email:string){return this.http.post<void>('/api/auth/password/forgot',{email});}
  resetPassword(token:string,passwordNueva:string){return this.http.post<void>('/api/auth/password/reset',{token,passwordNueva});}
  verifyEmail(token:string){return this.http.post<void>('/api/auth/verify-email',{token});}
  resendVerification(email:string){return this.http.post<void>('/api/auth/verification/resend',{email});}
}
