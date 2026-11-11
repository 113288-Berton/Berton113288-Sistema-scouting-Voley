import { Component, computed, DestroyRef, inject, input, signal } from '@angular/core';

type CourtTeam = { id: number; nombre: string };
type CourtRosterPlayer = { id: number; numeroCamiseta: number; posicion: string };
type CourtRotation = { equipoId: number; liberoId: number | null; liberoActivo: boolean; titulares: { jugadorId: number; nombre: string; posicion: number }[] };

@Component({
  selector: 'app-match-court',
  templateUrl: './match-court.html',
  styleUrl: './match-court.css',
})
export class MatchCourt {
  readonly local = input.required<CourtTeam>();
  readonly visitor = input.required<CourtTeam>();
  readonly rotations = input.required<CourtRotation[]>();
  readonly roster = input<CourtRosterPlayer[]>([]);
  readonly servingTeamId = input.required<number>();
  readonly playing = input(true);
  readonly selectedId = signal<number | null>(null);
  readonly showRotation = signal(false);
  readonly compact = signal(false);

  readonly athletes = computed(() => this.rotations().flatMap(rotation =>
    rotation.titulares.map(player => {
      const rosterPlayer = this.roster().find(p => p.id === player.jugadorId);
      const local = rotation.equipoId === this.local().id;
      return { ...player, local, teamId: rotation.equipoId,
        teamName: local ? this.local().nombre : this.visitor().nombre,
        jersey: rosterPlayer?.numeroCamiseta ?? '•',
        role: rosterPlayer?.posicion ?? 'Titular',
        liberoActive: rotation.liberoActivo && rotation.liberoId === player.jugadorId,
        serving: this.playing() && rotation.equipoId === this.servingTeamId() && player.posicion === 1,
      };
    })
  ));
  readonly selected = computed(() => this.athletes().find(p => p.jugadorId === this.selectedId()));

  constructor() {
    const query = window.matchMedia('(max-width: 700px)');
    const update = () => this.compact.set(query.matches);
    update();
    query.addEventListener('change', update);
    inject(DestroyRef).onDestroy(() => query.removeEventListener('change', update));
  }

  // Both teams face the net: front row 4–3–2, back row 5–6–1.
  coordinates(position: number, local: boolean): [number, number] {
    const positions: Record<number, [number, number]> = {
      1: [220, 480], 2: [440, 480], 3: [440, 310],
      4: [440, 140], 5: [220, 140], 6: [220, 310],
    };
    let [x, y] = positions[position] ?? [220, 310];
    if (!local) { x = 1120 - x; y = 620 - y; }
    return this.compact() ? [620 - y, x] : [x, y];
  }

  transform(position: number, local: boolean): string {
    const [x, y] = this.coordinates(position, local);
    return `translate(${x}px, ${y}px)`;
  }

  rotationPath(local: boolean): string {
    return [1, 6, 5, 4, 3, 2, 1].map((position, index) => {
      const [x, y] = this.coordinates(position, local);
      return `${index ? 'L' : 'M'}${x} ${y}`;
    }).join(' ');
  }

  shortName(name: string): string {
    return name.length > 17 ? name.slice(0, 16) + '…' : name;
  }
}
