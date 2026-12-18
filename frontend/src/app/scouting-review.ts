import { DatePipe } from '@angular/common';
import { Component, computed, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Catalog, Player, ScoutAction, ScoutMatch } from './scouting.models';
import { VisualChoice } from './visual-choice';

@Component({
  selector: 'app-scouting-review',
  imports: [FormsModule, DatePipe, VisualChoice],
  templateUrl: './scouting-review.html',
  styleUrls: ['./scouting.css', './scouting-review.css'],
})
export class ScoutingReview {
  readonly match = input.required<ScoutMatch>();
  readonly catalog = input.required<Catalog>();
  readonly actions = input.required<ScoutAction[]>();
  readonly players = input.required<Player[]>();
  readonly setId = signal<number | null>(null);
  readonly teamId = signal<number | null>(null);
  readonly playerId = signal<number | null>(null);
  readonly skillId = signal<number | null>(null);
  readonly rallyId = signal<string | null>(null);
  readonly location = signal<"origen" | "destino">("origen");
  readonly detailPage = signal(0);
  readonly visibleDetailPage = computed(() => Math.min(this.detailPage(), Math.max(0, this.details().length - 1)));
  readonly rallies = computed(() => [...new Set(this.actions().filter(a => a.rallyClave).map(a => a.rallyClave as string))]);
  readonly court = [
    { side: 'LOCAL', zones: ['Z5', 'Z4', 'Z6', 'Z3', 'Z1', 'Z2'] },
    { side: 'VISITANTE', zones: ['Z2', 'Z1', 'Z3', 'Z6', 'Z4', 'Z5'] },
  ];
  zonesFor(side: string) {
    if (this.location() === 'origen') return this.court.find(field => field.side === side)?.zones ?? [];
    return side === 'LOCAL' ? ['Z5','Z7','Z4','Z6','Z8','Z3','Z1','Z9','Z2'] : ['Z2','Z9','Z1','Z3','Z8','Z6','Z4','Z7','Z5'];
  }
  readonly roster = computed(() => this.players().filter(p => !this.teamId() || p.equipoId === this.teamId()));
  readonly setOptions=computed(()=>[{value:null,label:'Partido completo'},...this.match().sets.map(s=>({value:s.id,label:`Set ${s.numero}`}))]);
  readonly teamOptions=computed(()=>[{value:null,label:'Ambos equipos'},{value:this.match().local.id,label:this.match().local.nombre},{value:this.match().visitante.id,label:this.match().visitante.nombre}]);
  readonly playerOptions=computed(()=>[{value:null,label:'Todo el plantel'},...this.roster().map(p=>({value:p.id,label:`#${p.numeroCamiseta} ${p.nombre}`,detail:p.equipoId===this.match().local.id?this.match().local.nombre:this.match().visitante.nombre}))]);
  readonly rallyOptions=computed(()=>[{value:null,label:'Todos los rallies'},...this.rallies().map((r,i)=>({value:r,label:`Rally ${i+1}`}))]);
  readonly skillOptions=computed(()=>[{value:null,label:'Todas las acciones'},...this.catalog().habilidades.map(h=>({value:h.id,label:h.nombre}))]);
  readonly filtered = computed(() => this.actions().filter(a => a.activa
    && (!this.teamId() || a.equipoId === this.teamId())
    && (!this.setId() || a.setId === this.setId())
    && (!this.playerId() || a.jugadorId === this.playerId())
    && (!this.skillId() || a.habilidadId === this.skillId())
    && (!this.rallyId() || a.rallyClave === this.rallyId())));
  readonly distribution = computed(() => {
    const zones = new Map(this.catalog().zonas.map(z => [z.id, z.codigo]));
    const counts = new Map<string, number>();
    let unlocated = 0;
    let outside = 0;
    for (const action of this.filtered()) {
      const destination = this.location() === 'destino';
      if (destination && action.destinoFuera) { outside++; continue; }
      if (destination && action.destinoX != null && action.destinoY != null && (action.ladoDestino === 'LOCAL' || action.ladoDestino === 'VISITANTE')) {
        const depth=Math.min(2,Math.floor(action.destinoX*3)), lane=Math.min(2,Math.floor(action.destinoY*3));
        const code=[['Z4','Z3','Z2'],['Z7','Z8','Z9'],['Z5','Z6','Z1']][depth][lane];
        const key=action.ladoDestino+'-'+code;
        counts.set(key,(counts.get(key) ?? 0)+1);
        continue;
      }
      // Legacy rotation zones do not identify a tactical 3×3 cell.
      if (destination) { unlocated++; continue; }
      const zoneId = destination ? action.zonaDestinoId : action.zonaId;
      const side = destination ? action.ladoDestino : action.ladoCancha;
      const code = zoneId == null ? undefined : zones.get(zoneId);
      const field = this.court.find(f => f.side === side);
      if (!field || !code || !field.zones.includes(code)) {
        unlocated++;
        continue;
      }
      const key = field.side + '-' + code;
      counts.set(key, (counts.get(key) ?? 0) + 1);
    }
    return { counts, unlocated, outside };
  });
  readonly details = computed(() => [...this.filtered()].sort((a, b) =>
    Date.parse(b.registradaEn) - Date.parse(a.registradaEn) || b.id - a.id));
  readonly setNumbers = computed(() => new Map(this.match().sets.map(s => [s.id, s.numero])));
  selectTeam(id: number | null) { this.teamId.set(id); this.playerId.set(null); }
}
