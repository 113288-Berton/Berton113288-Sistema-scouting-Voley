import { DatePipe } from '@angular/common';
import { HttpClient } from '@angular/common/http';
import { Component, computed, effect, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Observable, forkJoin } from 'rxjs';
import { MatchCourt } from './match-court';
import { AuthService } from './core/auth.service';
import { Router, RouterOutlet } from '@angular/router';
import { Scouting } from './scouting';
import { VisualChoice, VisualOption } from './visual-choice';

type Player = { id:number; nombre:string; numeroCamiseta:number; posicion:string; equipoId:number };
type Team = { id:number; nombre:string };
type Point = { id:number; secuencia:number; equipoAnotadorId:number; equipoAnotadorOriginalId:number|null; activo:boolean; motivoCorreccion:string|null };
type SetData = { id:number; numero:number; puntosLocal:number; puntosVisitante:number; estado:string; equipoSaqueInicialId:number; equipoAlSaqueId:number; equipoGanadorId:number|null; rotaciones:{equipoId:number;numero:number;liberoId:number|null;liberoActivo:boolean;jugadorReemplazadoPorLiberoId:number|null;titulares:{jugadorId:number;nombre:string;posicion:number}[]}[]; puntos:Point[] };
type Match = { id:number; fechaHora:string; estado:string; modoMarcador:string; local:Team; visitante:Team; setsLocal:number; setsVisitante:number; sets:SetData[] };
type Palette = {id:string;name:string;desc:string;colors:string[]};

@Component({
  selector: 'app-root', imports: [DatePipe, FormsModule, MatchCourt, RouterOutlet, Scouting, VisualChoice], templateUrl: './app.html', styleUrl: './app.css',
})
export class App {
  readonly Math = Math;
  private readonly http=inject(HttpClient);
  private readonly router=inject(Router);
  readonly auth=inject(AuthService);
  readonly profileOpen=signal(false); readonly profileSection=signal<'datos'|'clave'>('datos'); readonly profileError=signal(''); readonly profileNotice=signal('');
  profileName=''; profileEmail=''; currentPassword=''; newPassword='';
  private loaded=false;
  readonly view=signal<'inicio'|'equipos'|'partidos'|'configurar'|'en-vivo'|'scouting'>('inicio');
  readonly teams=signal<Team[]>([]); readonly players=signal<Player[]>([]); readonly matches=signal<Match[]>([]);
  readonly teamsPage=signal(0); readonly playersPage=signal(0); readonly matchesPage=signal(0); readonly setupStep=signal<1|2>(1);
  readonly managementMobile=signal<'equipos'|'plantel'>('equipos'); readonly setupSide=signal<'local'|'visitante'>('local');
  readonly teamsPerPage=3; readonly playersPerPage=3; readonly matchesPerPage=1; readonly scoreHistoryPage=signal(0);
  readonly selectedTeam=signal<number|null>(null); readonly activeMatch=signal<Match|null>(null);
  readonly busy=signal(false); readonly notice=signal(''); readonly error=signal('');
  readonly downloadingReport=signal<number|null>(null);
  readonly theme=signal(localStorage.getItem('scout-theme')||'mikasa');
  readonly mode=signal<'MANUAL'|'AUTOMATICO'>('MANUAL');
  readonly playerPosition=signal('ARMADOR');
  readonly localId=signal<number|null>(null); readonly visitorId=signal<number|null>(null); readonly firstServeId=signal<number|null>(null);
  readonly matchDate=signal(new Date().toISOString().slice(0,16));
  readonly localSlots=signal<(number|null)[]>(Array(6).fill(null)); readonly visitorSlots=signal<(number|null)[]>(Array(6).fill(null));
  readonly localLibero=signal<number|null>(null); readonly visitorLibero=signal<number|null>(null);
  readonly nextServerId=signal<number|null>(null);
  readonly correction=signal<{setId:number;pointId:number;teamId:number;reason:string}|null>(null);
  readonly palettes:Palette[]=[
    {id:'mikasa',name:'Mikasa V200W · azul/amarillo',desc:'V200W',colors:['#1457d9','#ffe23b','#f7f7f2']},
    {id:'molten',name:'Molten FLISTATEC · rojo/verde',desc:'V5M5000',colors:['#ed473c','#68ae49','#fffdf5']},
    {id:'usa',name:'Molten USA · rojo/blanco/azul',desc:'V5M5000-3USA',colors:['#dc3f42','#fffdf5','#315db7']},
    {id:'cev',name:'Mikasa CEV · verde/amarillo',desc:'V200W-CEV',colors:['#399b55','#ffe23b','#f7f7f2']},
  ];
  readonly selectedRoster=computed(()=>this.players().filter(p=>p.equipoId===this.selectedTeam()));
  readonly currentSet=computed(()=>this.activeMatch()?.sets.find(s=>s.estado==='EN_CURSO')||this.activeMatch()?.sets.at(-1)||null);
  readonly nextSetServer=computed(()=>{
    const match=this.activeMatch(),previous=this.currentSet();
    if(!match||!previous)return null;
    if(previous.numero===4)return this.nextServerId();
    return previous.equipoSaqueInicialId===match.local.id?match.visitante.id:match.local.id;
  });

  constructor(){
    this.auth.initialize();
    effect(()=>{
      const user=this.auth.user();
      if(this.auth.initialized()&&user&&!this.loaded){this.loaded=true;this.view.set('inicio');
        if(location.pathname!=='/' || location.search) void this.router.navigateByUrl('/', {replaceUrl:true});
        this.theme.set(user.tema||'mikasa');localStorage.setItem('scout-theme',user.tema||'mikasa');this.loadAll();}
      if(this.auth.initialized()&&!user){this.loaded=false;this.teams.set([]);this.players.set([]);this.matches.set([]);this.activeMatch.set(null);}
    });
  }
  loadAll(){ this.http.get<Team[]>('/api/equipos').subscribe({next:v=>{this.teams.set(v);if(v.length)this.fetchPlayers(v);},error:()=>{}}); this.http.get<Match[]>('/api/partidos').subscribe({next:v=>this.matches.set(v),error:()=>{}}); }
  go(view:'inicio'|'equipos'|'partidos'|'configurar'|'en-vivo'|'scouting'){this.view.set(view);this.clearMessages();if(view==='equipos'){this.managementMobile.set('equipos');this.loadTeams();}if(view==='partidos')this.loadMatches();if(view==='configurar'){this.setupStep.set(1);this.setupSide.set('local');}}
  loadTeams(){this.http.get<Team[]>('/api/equipos').subscribe({next:t=>{this.teams.set(t);if(t.length)this.fetchPlayers(t);if(t.length&&!this.selectedTeam())this.selectTeam(t[0].id);}});}
  selectTeam(id:number){this.selectedTeam.set(id);this.playersPage.set(0);this.http.get<Player[]>(`/api/equipos/${id}/jugadores`).subscribe({next:p=>this.players.update(current=>[...current.filter(player=>player.equipoId!==id),...p]),error:e=>this.fail(e)});}
  private fetchPlayers(t:Team[]){forkJoin(t.map(team=>this.http.get<Player[]>(`/api/equipos/${team.id}/jugadores`))).subscribe({next:p=>this.players.set(p.flat()),error:e=>this.fail(e)});}
  createTeam(name:string){if(!name.trim())return;this.run(this.http.post<Team>('/api/equipos',{nombre:name}),()=>{this.notice.set('Equipo creado');this.loadTeams();});}
  createPlayer(name:string,number:string,position:string){const id=this.selectedTeam();if(!id)return;this.run(this.http.post(`/api/equipos/${id}/jugadores`,{nombre:name,numeroCamiseta:Number(number),posicion:position}),()=>{this.notice.set('Jugador agregado al plantel');this.selectTeam(id);});}
  setTheme(id:string){this.theme.set(id);localStorage.setItem('scout-theme',id);if(this.auth.user())this.auth.updateProfile({nombre:this.auth.user()!.nombre,email:this.auth.user()!.email,tema:id}).subscribe({error:e=>this.fail(e)});}
  openProfile(){const u=this.auth.user();if(!u)return;this.profileName=u.nombre;this.profileEmail=u.email;this.profileError.set('');this.profileNotice.set('');this.currentPassword='';this.newPassword='';this.profileOpen.set(true);}
  saveProfile(){this.profileError.set('');this.profileNotice.set('');this.auth.updateProfile({nombre:this.profileName,email:this.profileEmail,tema:this.theme()}).subscribe({next:u=>{this.theme.set(u.tema);this.profileNotice.set('Perfil actualizado.');},error:e=>this.profileError.set(e?.error?.detail||'No se pudo actualizar el perfil.')});}
  changePassword(){this.profileError.set('');this.profileNotice.set('');this.auth.changePassword(this.currentPassword,this.newPassword).subscribe({next:()=>{this.currentPassword='';this.newPassword='';this.profileNotice.set('Contraseña actualizada.');},error:e=>this.profileError.set(e?.error?.detail||'No se pudo cambiar la contraseña.')});}
  logout(){this.auth.logout().subscribe({next:()=>this.profileOpen.set(false),error:()=>{this.auth.user.set(null);this.profileOpen.set(false);}});}
  roster(teamId:number|null){return this.players().filter(p=>p.equipoId===teamId);}
  teamOptions(exclude:number|null=null):VisualOption[]{return [{value:null,label:'Elegir equipo'},...this.teams().map(t=>({value:t.id,label:t.nombre,detail:`${this.roster(t.id).length} jugadores`,disabled:t.id===exclude}))];}
  serveOptions():VisualOption[]{return [{value:null,label:'Elegir quién saca'},...this.teams().filter(t=>t.id===this.localId()||t.id===this.visitorId()).map(t=>({value:t.id,label:t.nombre}))];}
  slotOptions(side:string,index:number,teamId:number|null):VisualOption[]{return [{value:null,label:'Sin asignar'},...this.availableForSlot(side,index,teamId).map(p=>({value:p.id,label:`#${p.numeroCamiseta} ${p.nombre}`,detail:p.posicion}))];}
  liberoOptions(teamId:number|null):VisualOption[]{return [{value:null,label:'Sin líbero'},...this.roster(teamId).filter(p=>p.posicion==='LIBERO').map(p=>({value:p.id,label:`#${p.numeroCamiseta} ${p.nombre}`,detail:'Líbero'}))];}
  changeSetupTeam(side:'local'|'visitante', id:number|null){(side==='local'?this.localId:this.visitorId).set(id);(side==='local'?this.localSlots:this.visitorSlots).set(Array(6).fill(null));(side==='local'?this.localLibero:this.visitorLibero).set(null);if(this.firstServeId()!==this.localId()&&this.firstServeId()!==this.visitorId())this.firstServeId.set(null);}
  available(teamId:number|null){return this.roster(teamId).filter(p=>p.posicion!=='LIBERO');}
  availableForSlot(side:string,index:number,teamId:number|null){const slots=side==='local'?this.localSlots():this.visitorSlots();return this.available(teamId).filter(player=>!slots.some((id,i)=>i!==index&&id===player.id));}
  setSlot(side:string,index:number,value:number|null){const target=side==='local'?this.localSlots:this.visitorSlots;const id=value?+value:null;target.update(slots=>id&&slots.some((selected,i)=>i!==index&&selected===id)?slots:slots.map((selected,i)=>i===index?id:selected));}
  setLibero(side:string,value:number|null){(side==='local'?this.localLibero:this.visitorLibero).set(value?+value:null);}
  advanceSetup(){const local=this.localId(),visitor=this.visitorId(),server=this.firstServeId();if(!local||!visitor||local===visitor||!server||![local,visitor].includes(server)){this.error.set('Elegí dos equipos diferentes y cuál empieza sacando.');return;}this.clearMessages();this.setupStep.set(2);}
  createMatch(){const local=this.localId(),away=this.visitorId(),serve=this.firstServeId();if(!local||!away||!serve||local===away){this.error.set('Elegí dos equipos distintos y quién empieza sacando.');return;}if(this.localSlots().some(x=>!x)||this.visitorSlots().some(x=>!x)){this.error.set('Completá las seis posiciones de ambos equipos.');return;}if(new Set(this.localSlots()).size!==6||new Set(this.visitorSlots()).size!==6){this.error.set('Cada jugador puede ocupar una sola zona. Revisá las dos formaciones.');return;}
    const formations=(slots:(number|null)[],libero:number|null)=>({titulares:slots.map((jugadorId,i)=>({jugadorId,posicion:i+1})),liberoId:libero||null});
    const body={fechaHora:this.matchDate(),equipoLocalId:local,equipoVisitanteId:away,equipoSaqueInicialId:serve,modoMarcador:this.mode(),local:formations(this.localSlots(),this.localLibero()),visitante:formations(this.visitorSlots(),this.visitorLibero())};
    this.run(this.http.post<Match>('/api/partidos',body),match=>{this.notice.set('Partido configurado');this.activeMatch.set(match);this.loadMatches();this.view.set('partidos');});
  }
  startMatch(match:Match){this.run(this.http.post<Match>(`/api/partidos/${match.id}/iniciar`,{}),m=>{this.setActive(m);this.view.set('en-vivo');});}
  continueNextSet(){const m=this.activeMatch(),previous=this.currentSet(),server=this.nextSetServer();if(!m||!previous||!server||previous.estado!=='FINALIZADO'||m.setsLocal>=3||m.setsVisitante>=3)return;
    const formation=(teamId:number)=>{const rotation=previous.rotaciones.find(r=>r.equipoId===teamId);return {titulares:(rotation?.titulares||[]).slice().sort((a,b)=>a.posicion-b.posicion).map(p=>({jugadorId:p.jugadorId,posicion:p.posicion})),liberoId:rotation?.liberoId??null};};
    const body={equipoSaqueInicialId:server,local:formation(m.local.id),visitante:formation(m.visitante.id)};
    this.run(this.http.post<Match>(`/api/partidos/${m.id}/sets`,body),updated=>{this.setActive(updated);this.nextServerId.set(null);this.notice.set(`Set ${updated.sets.length} iniciado`);});
  }
  openMatch(match:Match){this.http.get<Match>(`/api/partidos/${match.id}`).subscribe({next:m=>{this.setActive(m);this.view.set(m.estado==='PROGRAMADO'?'partidos':'en-vivo');},error:e=>this.fail(e)});}
  downloadReport(match:Match){
    if(match.estado!=='FINALIZADO'||this.downloadingReport()!==null)return;
    this.downloadingReport.set(match.id);this.clearMessages();
    this.http.get(`/api/scouting/partidos/${match.id}/informe.xlsx`,{responseType:'blob'}).subscribe({
      next:file=>{const url=URL.createObjectURL(file);const link=document.createElement('a');link.href=url;link.download=`seis-en-juego-partido-${match.id}.xlsx`;link.click();setTimeout(()=>URL.revokeObjectURL(url),1000);this.downloadingReport.set(null);},
      error:async e=>{this.downloadingReport.set(null);try{const body=JSON.parse(await e.error.text());this.error.set(body.detail||'No se pudo descargar el informe.');}catch{this.error.set('No se pudo descargar el informe. Revisá la conexión e intentá nuevamente.');}}
    });
  }
  private setActive(m:Match){if(this.activeMatch()?.id!==m.id||this.activeMatch()?.sets.length!==m.sets.length)this.nextServerId.set(null);this.activeMatch.set(m);this.loadMatches();}
  loadMatches(){this.http.get<Match[]>('/api/partidos').subscribe({next:m=>this.matches.set(m),error:e=>this.fail(e)});}
  score(teamId:number,delta:number){const set=this.currentSet();if(!set)return;const m=this.activeMatch()!;if(m.modoMarcador==='AUTOMATICO'&&delta<0){this.error.set('Para corregir en automático, elegí el punto del historial.');return;}
    const url=`/api/sets/${set.id}/${m.modoMarcador==='AUTOMATICO'?'rallies':'puntos'}`;const body=m.modoMarcador==='AUTOMATICO'?{equipoGanadorId:teamId}:{equipoId:teamId,cambio:delta>0?'+1':'-1'};
    this.run(this.http.post<Match>(url,body),updated=>this.setActive(updated));
  }
  beginCorrection(set:SetData,point:Point){this.correction.set({setId:set.id,pointId:point.id,teamId:point.equipoAnotadorId,reason:''});}
  correctPoint(){const c=this.correction();if(!c||!c.reason.trim())return;this.run(this.http.put<Match>(`/api/sets/${c.setId}/puntos/${c.pointId}`,{equipoAnotadorId:c.teamId,motivo:c.reason}),m=>{this.setActive(m);this.correction.set(null);this.notice.set('Anotación corregida y tanteador recalculado');});}
  private run<T>(request:Observable<T>,success:(value:T)=>void){this.busy.set(true);this.clearMessages();request.subscribe({next:(value:T)=>{this.busy.set(false);success(value);},error:(e:any)=>{this.busy.set(false);this.fail(e);}});}
  private fail(e:any){this.error.set(e?.error?.detail||e?.error?.message||'No se pudo completar la operación. Revisá la conexión y los datos.');}
  private clearMessages(){this.notice.set('');this.error.set('');}
  teamName(id:number|null){return this.teams().find(t=>t.id===id)?.nombre||'Equipo';}
  isServing(set:SetData,teamId:number){return set.equipoAlSaqueId===teamId;}
}
