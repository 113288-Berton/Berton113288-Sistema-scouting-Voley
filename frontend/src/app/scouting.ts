import { DatePipe } from '@angular/common';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, DestroyRef, HostBinding, computed, inject, input, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { catchError, map, EMPTY, exhaustMap, forkJoin, Observable, Subscription, timer } from 'rxjs';
import { ActionForm, Catalog, Player, ScoutAction, ScoutMatch } from './scouting.models';
import { ScoutingReview } from './scouting-review';
import { VisualChoice } from './visual-choice';

function emptyForm(): ActionForm {
  return { equipoId: null, jugadorId: null, habilidadId: null, evaluacionId: null,
    zonaId: null, ladoCancha: null, observacion: '', zonaDestinoId: null, ladoDestino: null, destinoX: null, destinoY: null, destinoFuera: false, precisionDestino: null, videoSegundos: null };
}

@Component({
  selector: 'app-scouting', imports: [FormsModule, DatePipe, ScoutingReview, VisualChoice],
  templateUrl: './scouting.html', styleUrl: './scouting.css',
})
export class Scouting implements OnInit {
  @HostBinding('class.scout-live') get liveLayout() { return !!this.selectedMatch() && this.mode() === 'registro' && this.contextReady() && !!this.selectedSet(); }
  @HostBinding('class.scout-review') get reviewLayout() { return !!this.selectedMatch() && this.mode() === 'lectura' && this.contextReady(); }
  private readonly http = inject(HttpClient);
  private readonly destroyRef = inject(DestroyRef);
  private contextRequest?: Subscription;
  private initialSelectionHandled = false;
  readonly initialMatch = input<number | null>(null);
  readonly matches = signal<ScoutMatch[]>([]);
  readonly matchesPage = signal(0);
  readonly matchesPerPage = 6;
  readonly Math = Math;
  readonly catalog = signal<Catalog | null>(null);
  readonly players = signal<Player[]>([]);
  readonly matchActions = signal<ScoutAction[]>([]);
  readonly matchId = signal<number | null>(null);
  readonly setId = signal<number | null>(null);
  readonly mode = signal<'registro' | 'lectura'>('registro');
  readonly rallyClave = signal<string>(crypto.randomUUID());
  readonly rallyActions = computed(() => this.actions().filter(a => a.rallyClave === this.rallyClave() && a.activa));
  readonly busy = signal(false);
  readonly loading = signal(false);
  readonly contextReady = signal(false);
  readonly refreshing = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly selectedMatch = computed(() => this.matches().find(m => m.id === this.matchId()));
  readonly selectedSet = computed(() => this.selectedMatch()?.sets.find(s => s.id === this.setId()));
  readonly setOptions = computed(() => (this.selectedMatch()?.sets ?? []).map(s=>({value:s.id,label:`Set ${s.numero}`,detail:s.estado.replace('_',' ')})));
  readonly actions = computed(() => this.matchActions().filter(a => a.setId === this.setId()));
  readonly slots = [
    { zone: 'Z5', x: 20, y: 20 }, { zone: 'Z6', x: 20, y: 100 }, { zone: 'Z1', x: 20, y: 180 },
    { zone: 'Z4', x: 130, y: 20 }, { zone: 'Z3', x: 130, y: 100 }, { zone: 'Z2', x: 130, y: 180 },
  ];
  readonly tacticalZones = [
    { depth:0, lane:0, number:4 }, { depth:0, lane:1, number:3 }, { depth:0, lane:2, number:2 },
    { depth:1, lane:0, number:7 }, { depth:1, lane:1, number:8 }, { depth:1, lane:2, number:9 },
    { depth:2, lane:0, number:5 }, { depth:2, lane:1, number:6 }, { depth:2, lane:2, number:1 },
  ];
  precision: 3 | 6 = 3;
  get targets() {
    return this.tacticalZones.flatMap(zone => this.precision === 3 ? [{ ...zone, subDepth:0, subLane:0, label:String(zone.number) }]
      : [0,1].flatMap(subDepth => [0,1].map(subLane => ({ ...zone, subDepth, subLane,
          label: `${zone.number}${subDepth === 0 ? (subLane === 0 ? 'C' : 'D') : (subLane === 0 ? 'B' : 'A')}` }))));
  }
  form = emptyForm();
  editing: number | null = null;
  destinoActivo = false;
  historyOpen = false;
  historyPage = 0;
  readonly historyPerPage = 1;
  changeOpen = false; changeTeam: number | null = null; changeOut: number | null = null; changeIn: number | null = null;
  readonly benchPages=signal<Record<number,number>>({}); readonly benchPageSize=6;

  onCourt(team:number) { return this.selectedSet()?.rotaciones?.find(r=>r.equipoId===team); }
  changePlayers(team:number|null, inCourt:boolean) {
    if(!team)return [];
    const rotation=this.onCourt(team), ids=new Set(rotation?.titulares.map(p=>p.jugadorId)??[]);
    return this.roster(team).filter(p=>p.posicion!=='LIBERO' && (inCourt?ids.has(p.id):!ids.has(p.id) && p.id!==rotation?.jugadorReemplazadoPorLiberoId));
  }
  bench(team:number) { const rotation=this.onCourt(team), ids=new Set(rotation?.titulares.map(p=>p.jugadorId)??[]); return this.roster(team).filter(p=>!ids.has(p.id)&&p.id!==rotation?.jugadorReemplazadoPorLiberoId); }
  benchPage(team:number) {return Math.min(this.benchPages()[team]??0,Math.max(0,Math.ceil(this.bench(team).length/this.benchPageSize)-1));}
  visibleBench(team:number) {const page=this.benchPage(team);return this.bench(team).slice(page*this.benchPageSize,(page+1)*this.benchPageSize);}
  setBenchPage(team:number,page:number) {this.benchPages.update(v=>({...v,[team]:page}));}
  changeOptions(inCourt:boolean) { return [{value:null,label:inCourt?'Elegir quién sale':'Elegir quién entra'},...this.changePlayers(this.changeTeam,inCourt).map(p=>({value:p.id,label:`#${p.numeroCamiseta} ${p.nombre}`,detail:p.posicion}))]; }
  openChanges(player?:Player) { const match=this.selectedMatch(); if(!match || this.busy() || this.destinoActivo || this.editing!==null || !!this.form.zonaId || this.rallyActions().length>0 || this.selectedSet()?.estado!=='EN_CURSO') return; if(player && !this.changePlayers(player.equipoId,false).some(p=>p.id===player.id))return; this.changeTeam=player?.equipoId ?? match.local.id; this.changeOut=null; this.changeIn=player?.id ?? null; this.error.set(''); this.changeOpen=true; }
  selectChangeTeam(id:number){this.changeTeam=id;this.changeOut=null;this.changeIn=null;}
  saveChange(){
    const match=this.selectedMatch(),set=this.selectedSet(); if(!match||!set||!this.changeTeam||!this.changeOut||!this.changeIn||this.busy())return;
    this.busy.set(true); this.error.set(''); this.revision++;
    this.http.post<ScoutMatch>(`/api/sets/${set.id}/sustituciones`,{equipoId:this.changeTeam,saleId:this.changeOut,entraId:this.changeIn}).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next:updated=>{this.matches.update(list=>list.map(m=>m.id===updated.id?updated:m));this.busy.set(false);this.changeOpen=false;this.notice.set('Cambio registrado en la formación.');},
      error:e=>{this.busy.set(false);this.fail(e);},
    });
  }
  availableSkills() {
    const player=this.selectedExecutor(), set=this.selectedSet();
    const original=this.editing===null?null:this.actions().find(a=>a.id===this.editing);
    const serveAllowed=original ? original.habilidad.toLocaleLowerCase()==='saque' : this.rallyActions().length===0 && !!player && set?.equipoAlSaqueId===player.equipoId && this.onCourt(player.equipoId)?.titulares.some(p=>p.jugadorId===player.id&&p.posicion===1);
    return (this.catalog()?.habilidades ?? []).filter(h=>{const skill=h.nombre.toLocaleLowerCase();return !(player?.posicion==='LIBERO' && ['ataque','bloqueo','saque'].includes(skill)) && (skill!=='saque'||serveAllowed);});
  }

  private revision = 0;
  readonly liveWarning = signal(false);
  readonly courtPlayers = computed(() => {
    const roster = new Map(this.players().map(player => [player.id, player]));
    const positions = new Map<string, Player>();
    for (const rotation of this.selectedSet()?.rotaciones ?? []) {
      for (const slot of rotation.titulares) {
        const player = roster.get(slot.jugadorId);
        if (player) positions.set(rotation.equipoId + '-Z' + slot.posicion, player);
      }
    }
    return positions;
  });

  chooseCourtPlayer(side: string, code: string, player: Player) {
    if (this.busy() || this.selectedSet()?.estado === 'PENDIENTE') return;
    if (this.destinoActivo) { this.chooseZone(side, code); return; }
    if (this.editing === null && this.form.jugadorId !== player.id) this.form.evaluacionId = null;
    this.chooseZone(side, code);
    this.chooseTeam(player.equipoId);
    this.form.jugadorId = player.id;
    this.form.habilidadId = null;
  }

  ngOnInit() {
    this.refresh();
    timer(5000, 5000).pipe(exhaustMap(() => {
      const id = this.matchId();
      if (!id || document.hidden || this.busy() || this.refreshing() || !this.contextReady()) return EMPTY;
      const revision = this.revision;
      return forkJoin({
        match: this.http.get<ScoutMatch>(`/api/partidos/${id}`),
        actions: this.http.get<ScoutAction[]>(`/api/scouting/partidos/${id}/acciones`),
      }).pipe(map(result => ({ ...result, revision })), catchError(() => {
        if (revision === this.revision) this.liveWarning.set(true);
        return EMPTY;
      }));
    }), takeUntilDestroyed(this.destroyRef)).subscribe(({ match, actions, revision }) => {
      if (this.revision !== revision || this.busy()) return;
      this.matches.update(list => list.map(m => m.id === match.id ? match : m));
      this.matchActions.set(actions);
      this.liveWarning.set(false);
    });
  }

  chooseSkill(id: number) {
    if(!this.availableSkills().some(skill=>skill.id===id)) return;
    this.form.habilidadId = id;
    this.clearField('habilidadId');
    this.destinoActivo = true;
  }

  assessmentId(name:string) {return this.catalog()?.evaluaciones.find(e=>e.nombre.toLocaleLowerCase()===name.toLocaleLowerCase())?.id ?? null;}
  assessmentName() {return this.catalog()?.evaluaciones.find(e=>e.id===this.form.evaluacionId)?.nombre ?? '';}
  setAssessment(id:number|null) {if(!this.busy()){this.form.evaluacionId=id;this.clearField('evaluacionId');}}


  refresh() {
    if (this.busy() || this.refreshing()) return;
    this.refreshing.set(true);
    this.error.set('');
    forkJoin({
      matches: this.http.get<ScoutMatch[]>('/api/partidos'),
      catalog: this.http.get<Catalog>('/api/scouting/catalogos'),
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: ({ matches, catalog }) => {
        const id = this.matchId() ?? (this.initialSelectionHandled ? null : this.initialMatch());
        this.initialSelectionHandled = true;
        this.matches.set(matches);
        this.catalog.set(catalog);
        this.refreshing.set(false);
        if (id !== null) this.selectMatch(matches.some(m => m.id === id) ? id : null);
      },
      error: e => { this.refreshing.set(false); this.fail(e); },
    });
  }

  selectMatch(id: number | null) {
    if (this.busy()) return;
    this.historyOpen = false; this.historyPage = 0;
    this.initialSelectionHandled = true;
    this.revision++;
    this.liveWarning.set(false);
    this.contextRequest?.unsubscribe();
    this.contextReady.set(false);
    const previousSet = id === this.matchId() ? this.setId() : null;
    this.matchId.set(id);
    this.players.set([]);
    this.matchActions.set([]);
    this.loading.set(false);
    const match = this.selectedMatch();
    const set = match?.sets.find(s => s.id === previousSet)
      ?? match?.sets.find(s => s.estado === 'EN_CURSO') ?? match?.sets.at(-1);
    this.selectSet(set?.id ?? null);
    if (!match) return;
    this.loading.set(true);
    this.contextRequest = forkJoin({
      local: this.http.get<Player[]>(`/api/equipos/${match.local.id}/jugadores`),
      visitante: this.http.get<Player[]>(`/api/equipos/${match.visitante.id}/jugadores`),
      actions: this.http.get<ScoutAction[]>(`/api/scouting/partidos/${match.id}/acciones`),
    }).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: r => {
        this.players.set([...r.local, ...r.visitante]);
        this.matchActions.set(r.actions);
        this.contextReady.set(true);
        this.loading.set(false);
      },
      error: e => { this.loading.set(false); this.fail(e); },
    });
  }

  selectMode(mode: 'registro' | 'lectura') {
    this.mode.set(mode);
    if (this.contextReady()) {
      this.error.set('');
      this.notice.set('');
    }
  }

  selectSet(id: number | null) {
    this.setId.set(id);
    const key = id === null ? null : `scouting-rally-${id}`;
    const rally = key ? sessionStorage.getItem(key) ?? crypto.randomUUID() : crypto.randomUUID();
    if (key) sessionStorage.setItem(key, rally);
    this.rallyClave.set(rally);
    this.resetForm();
    this.notice.set('');
    this.error.set('');
  }

  roster(teamId: number) { return this.players().filter(player => player.equipoId === teamId); }

  chooseRosterPlayer(player: Player) {
    if (this.busy() || this.selectedSet()?.estado === 'PENDIENTE') return;
    const rotation = this.selectedSet()?.rotaciones?.find(item => item.equipoId === player.equipoId);
    const slot = rotation?.titulares.find(item => item.jugadorId === player.id);
    const match = this.selectedMatch();
    if (slot && match) {
      this.chooseCourtPlayer(player.equipoId === match.local.id ? 'LOCAL' : 'VISITANTE', 'Z' + slot.posicion, player);
      return;
    }
    this.notice.set('Este jugador no figura en la formación actual. Seleccioná un jugador que esté en cancha.');
  }

  selectedExecutor() { return this.players().find(p => p.id === this.form.jugadorId); }

  startMatch() {
    const match = this.selectedMatch();
    if (!match || match.estado !== 'PROGRAMADO' || this.busy()) return;
    this.revision++;
    this.busy.set(true);
    this.error.set('');
    this.http.post<ScoutMatch>(`/api/partidos/${match.id}/iniciar`, {})
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: updated => {
          this.matches.update(list => list.map(item => item.id === updated.id ? updated : item));
          this.resetForm();
          this.busy.set(false);
          this.notice.set('Partido iniciado. Tocá un jugador para registrar su acción.');
        },
        error: e => { this.busy.set(false); this.fail(e); },
      });
  }

  teamPlayers() { return this.players().filter(p => p.equipoId === this.form.equipoId); }

  chooseTeam(id: number | null) {
    this.form.equipoId = id;
    this.form.jugadorId = null;
    this.clearField('equipoId');
    this.clearField('jugadorId');
  }

  chooseZone(side: string, code: string) {
    if (this.busy() || this.selectedSet()?.estado === 'PENDIENTE') return;
    const zone = this.catalog()?.zonas.find(z => z.codigo === code);
    if (!zone) return;
    const match = this.selectedMatch();
    if (!this.form.equipoId && match) this.chooseTeam(side === 'LOCAL' ? match.local.id : match.visitante.id);
    if (this.destinoActivo) {
      this.form.ladoDestino = side;
      this.form.zonaDestinoId = zone.id;
      this.form.destinoX = null; this.form.destinoY = null; this.form.destinoFuera = false; this.form.precisionDestino = null;
      this.destinoActivo = false;
      this.clearField('zonaDestinoId');
      this.save();
      return;
    }
    this.form.ladoCancha = side;
    this.form.zonaId = zone.id;
    this.clearField('zonaId');
    this.clearField('ladoCancha');
  }

  chooseTacticalDestination(side: string, depth: number, lane: number, subDepth: number, subLane: number) {
    if (this.busy() || !this.destinoActivo) return;
    this.form.ladoDestino = side; this.form.zonaDestinoId = null;
    this.form.destinoX = (depth + (this.precision === 3 ? .5 : (subDepth + .5) / 2)) / 3;
    this.form.destinoY = (lane + (this.precision === 3 ? .5 : (subLane + .5) / 2)) / 3;
    this.form.precisionDestino = this.precision;
    this.form.destinoFuera = false; this.destinoActivo = false;
    this.clearField('zonaDestinoId'); this.save();
  }

  chooseOutside(side: string) {
    if (this.busy() || !this.destinoActivo) return;
    this.form.ladoDestino = side; this.form.zonaDestinoId = null;
    this.form.destinoX = null; this.form.destinoY = null; this.form.destinoFuera = true; this.form.precisionDestino = null;
    this.destinoActivo = false; this.clearField('zonaDestinoId'); this.save();
  }

  tacticalNumber(x: number | null | undefined, y: number | null | undefined) {
    if (x == null || y == null) return null;
    return this.tacticalZones.find(z => z.depth === Math.min(2, Math.floor(x * 3)) && z.lane === Math.min(2, Math.floor(y * 3)))?.number ?? null;
  }

  tacticalLabel(x: number | null | undefined, y: number | null | undefined, precision: number | null | undefined) {
    const number = this.tacticalNumber(x, y);
    if (number == null || x == null || y == null) return '';
    if (precision !== 6) return String(number);
    const subDepth = Math.min(5, Math.floor(x * 6)) % 2, subLane = Math.min(5, Math.floor(y * 6)) % 2;
    return `${number}${subDepth === 0 ? (subLane === 0 ? 'C' : 'D') : (subLane === 0 ? 'B' : 'A')}`;
  }

  selectedZone(side: string, code: string) {
    return this.form.ladoCancha === side && this.catalog()?.zonas.find(z => z.id === this.form.zonaId)?.codigo === code;
  }

  private ballPosition(side: string | null | undefined, zoneId: number | null | undefined) {
    if ((side !== 'LOCAL' && side !== 'VISITANTE') || !zoneId) return null;
    const code = this.catalog()?.zonas.find(zone => zone.id === zoneId)?.codigo;
    const slot = this.slots.find(item => item.zone === code);
    if (!slot) return null;
    // Position the marker in a corner so the player remains clickable.
    return { x: (side === 'LOCAL' ? slot.x + 4 : 386 - slot.x) + 90,
      y: (side === 'LOCAL' ? slot.y + 4 : 200 - slot.y) + 56 };
  }

  ballPath() {
    const last = this.rallyActions().at(-1);
    const match = this.selectedMatch();
    const set = this.selectedSet();
    const serverId = set?.estado === 'EN_CURSO' ? set.equipoAlSaqueId
      : set?.estado === 'PENDIENTE' ? set.equipoSaqueInicialId : null;
    const servingSide = match
      ? serverId === match.local.id ? 'LOCAL' : serverId === match.visitante.id ? 'VISITANTE' : null
      : null;
    const origin = this.ballPosition(last?.ladoCancha, last?.zonaId);
    const destination = last?.destinoFuera && last.ladoDestino ? { x: last.ladoDestino === 'LOCAL' ? 9 : 491, y: 140 }
      : last?.destinoX != null && last?.destinoY != null && last.ladoDestino
        ? { x: last.ladoDestino === 'LOCAL' ? 250 - last.destinoX * 230 : 250 + last.destinoX * 230,
            y: last.ladoDestino === 'LOCAL' ? 20 + last.destinoY * 240 : 260 - last.destinoY * 240 }
        : this.ballPosition(last?.ladoDestino, last?.zonaDestinoId);
    const serveZone = this.catalog()?.zonas.find(z => z.codigo === 'Z1');
    const servingBall = !last ? this.ballPosition(servingSide, serveZone?.id) : null;
    const servingTeam = servingSide === 'LOCAL' ? match?.local : servingSide === 'VISITANTE' ? match?.visitante : null;
    const server = servingTeam ? this.courtPlayers().get(servingTeam.id + '-Z1') : null;
    const side = destination ? last?.ladoDestino : last?.ladoCancha;
    const zoneId = destination ? last?.zonaDestinoId : last?.zonaId;
    const teamName = side === 'LOCAL' ? match?.local.nombre : side === 'VISITANTE' ? match?.visitante.nombre : null;
    const zoneName = last?.destinoFuera ? 'afuera' : last?.destinoX != null ? `zona táctica ${this.tacticalLabel(last.destinoX,last.destinoY,last.precisionDestino)}` : this.catalog()?.zonas.find(z => z.id === zoneId)?.nombre;
    const location = servingBall ? `Esperando el saque · ${servingTeam?.nombre} · zona 1${server ? ' · #' + server.numeroCamiseta + ' ' + server.nombre : ''}`
      : destination ? `Último destino registrado · ${teamName} · ${zoneName}`
      : origin ? `Último contacto · ${teamName} · ${zoneName}`
      : null;
    return { origin, destination, ball: destination ?? origin ?? servingBall, servingTeam, location };
  }

  save() {
    const set = this.setId();
    if (!set || this.busy() || this.selectedSet()?.estado === 'PENDIENTE') return;
    const fields: Record<string, string> = {};
    if (!this.form.equipoId) fields['equipoId'] = 'Elegí el equipo que ejecutó la acción.';
    if (!this.form.jugadorId) fields['jugadorId'] = 'Elegí un jugador de ese equipo.';
    if (!this.form.habilidadId) fields['habilidadId'] = 'Elegí la acción realizada.';
    if (!this.form.zonaId || !this.form.ladoCancha) fields['zonaId'] = 'Marcá una zona en uno de los dos campos.';
    if (!this.form.ladoDestino || (!this.form.zonaDestinoId && !this.form.destinoFuera && (this.form.destinoX == null || this.form.destinoY == null))) fields['zonaDestinoId'] = 'Marcá la zona de destino de la pelota.';
    this.fieldErrors.set(fields);
    if (Object.keys(fields).length) {
      this.error.set('Revisá los campos marcados antes de guardar.');
      return;
    }
    const url = `/api/scouting/sets/${set}/acciones`;
    const request = this.editing === null ? this.http.post<ScoutAction>(url, { ...this.form, rallyClave: this.rallyClave() })
      : this.http.put<ScoutAction>(`${url}/${this.editing}`, this.form);
    this.persist(request, this.editing === null ? 'Acción registrada.' : 'Acción corregida.', true);
  }

  closeRally(winnerId: number) {
    const set = this.setId(), match = this.selectedMatch(), rally = this.rallyClave();
    if (!set || !match || this.busy() || this.editing !== null || this.form.zonaId) return;
    this.revision++;
    this.busy.set(true);
    this.error.set('');
    this.http.post<ScoutMatch>(`/api/sets/${set}/scouting/rallies/${rally}/cerrar`, { equipoGanadorId: winnerId })
      .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
        next: updated => {
          this.matches.update(list => list.map(item => item.id === updated.id ? updated : item));
          this.rallyClave.set(crypto.randomUUID());
          sessionStorage.setItem(`scouting-rally-${set}`, this.rallyClave());
          this.resetForm();
          this.busy.set(false);
          this.notice.set('Punto registrado. Comienza el siguiente rally.');
          this.http.get<ScoutAction[]>(`/api/scouting/partidos/${match.id}/acciones`)
            .pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
              next: actions => this.matchActions.set(actions),
              error: () => this.liveWarning.set(true),
            });
        },
        error: e => { this.busy.set(false); this.fail(e); },
      });
  }

  edit(a: ScoutAction) {
    if (!a.activa || this.busy()) return;
    this.editing = a.id;
    this.form = { equipoId: a.equipoId, jugadorId: a.jugadorId, habilidadId: a.habilidadId,
      evaluacionId: a.evaluacionId, zonaId: a.zonaId, ladoCancha: a.ladoCancha, observacion: a.observacion ?? '', zonaDestinoId: a.zonaDestinoId ?? null, ladoDestino: a.ladoDestino ?? null, destinoX:a.destinoX ?? null, destinoY:a.destinoY ?? null, destinoFuera:a.destinoFuera ?? false, precisionDestino:a.precisionDestino ?? null, videoSegundos: a.videoSegundos ?? null };
    this.fieldErrors.set({});
    this.error.set('');
    this.notice.set('Editá los datos y guardá la corrección.');
  }

  cancel(a: ScoutAction) {
    if (!a.activa || this.busy()) return;
    this.persist(this.http.post<ScoutAction>(`/api/scouting/sets/${a.setId}/acciones/${a.id}/anular`, {}),
      'Acción anulada.', this.editing === a.id);
  }

  private persist(request: Observable<ScoutAction>, message: string, clear: boolean) {
    this.revision++;
    this.busy.set(true);
    this.error.set('');
    this.notice.set('');
    request.pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: saved => {
        this.matchActions.update(actions => actions.some(a => a.id === saved.id)
          ? actions.map(a => a.id === saved.id ? saved : a) : [...actions, saved]);
        if (clear) this.resetForm();
        this.busy.set(false);
        this.notice.set(message);
      },
      error: e => { this.busy.set(false); this.fail(e); },
    });
  }

  clearField(key: string) {
    this.fieldErrors.update(current => {
      const errors = { ...current };
      delete errors[key];
      return errors;
    });
  }

  resetForm() { this.destinoActivo = false; this.editing = null; this.form = emptyForm(); this.fieldErrors.set({}); }
  private fail(e: HttpErrorResponse) {
    this.error.set(e.error?.detail ?? 'No se pudo completar la operación. Revisá la conexión e intentá nuevamente.');
    this.fieldErrors.set(e.error?.errores ?? {});
  }
}

