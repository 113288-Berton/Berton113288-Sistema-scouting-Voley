import { Component, DestroyRef, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';

type Demo = 'planilla' | 'scouting' | 'equipos';

@Component({
  selector: 'app-landing',
  imports: [RouterLink],
  templateUrl: './landing.html',
  styleUrl: './landing.css',
})
export class Landing {
  readonly selected = signal<Demo>('planilla');
  readonly actionIndex = signal(0);
  readonly actions = [
    { nombre: 'Saque', detalle: 'Desde el saque hacia el campo rival', imagen: 'saque' },
    { nombre: 'Recepción', detalle: 'El equipo controla el saque rival', imagen: 'recepcion' },
    { nombre: 'Armado', detalle: 'El segundo toque prepara el ataque', imagen: 'armado' },
    { nombre: 'Ataque', detalle: 'El remate cruza hacia el campo rival', imagen: 'ataque' },
    { nombre: 'Bloqueo', detalle: 'El bloqueo intercepta el ataque rival', imagen: 'bloqueo' },
    { nombre: 'Defensa', detalle: 'El equipo levanta un ataque rival', imagen: 'defensa' },
  ];
  private readonly destroyRef = inject(DestroyRef);

  constructor() {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return;
    const timer = window.setInterval(() => this.actionIndex.update(index => (index + 1) % this.actions.length), 4500);
    this.destroyRef.onDestroy(() => window.clearInterval(timer));
  }
  readonly examples = {
    planilla: {
      title: 'Cuando cambia el saque, gira el equipo.',
      description: 'Armá los dos sextetos y elegí quién saca primero. Al recuperar el saque, la cancha muestra cómo rota la formación y cuándo entra el líbero.',
      detail: 'Llevá el tanteador punto a punto, cerrá cada set y corregí una anotación desde el historial.',
      asset: 'rotacion',
      alt: 'Los seis jugadores azules rotan una posición en el sentido de la flecha al recuperar el saque.',
      caption: 'Rotación del sexteto que recupera el saque',
    },
    scouting: {
      title: 'Un punto puede contar varias jugadas.',
      description: 'Seguí la pelota desde la recepción hasta el ataque. En cada toque podés marcar la zona, quién intervino y cómo resultó la acción.',
      detail: 'Después, filtrá por set, equipo, jugador o habilidad para ver dónde se concentró el juego.',
      asset: 'jugada',
      alt: 'Secuencia animada de un saque rival, recepción, armado y ataque del equipo azul.',
      caption: 'Secuencia de recepción, armado y ataque',
    },
    equipos: {
      title: 'Tu plantel, listo para jugar.',
      description: 'Creá tu equipo y sumá jugadores con sus números de camiseta y posiciones para preparar la formación.',
      detail: 'Estamos preparando la personalización con logo y colores de camiseta.',
      asset: 'plantel',
      alt: 'Camisetas ilustradas con números que aparecen en una formación de vóley.',
      caption: 'Creación de equipo y armado del plantel',
    },
  } as const;
}
