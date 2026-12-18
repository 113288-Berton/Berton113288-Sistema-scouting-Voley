export interface Option { id: number; nombre: string }
export interface ScoutSet { puntos?: { id: number; secuencia: number; activo: boolean; equipoAnotadorId: number }[]; rotaciones?: { equipoId: number; liberoId: number | null; liberoActivo: boolean; jugadorReemplazadoPorLiberoId: number | null; titulares: { jugadorId: number; posicion: number }[] }[]; id: number; numero: number; estado: string; puntosLocal: number; puntosVisitante: number; equipoSaqueInicialId: number | null; equipoAlSaqueId: number | null }
export interface ScoutMatch { id: number; fechaHora: string; estado: string; local: Option; visitante: Option; sets: ScoutSet[] }
export interface Player extends Option { numeroCamiseta: number; posicion: string; equipoId: number }
export interface Catalog {
  habilidades: Option[];
  evaluaciones: Option[];
  zonas: (Option & { codigo: string })[];
  aviso: string;
}
export interface ActionForm {
  equipoId: number | null;
  jugadorId: number | null;
  habilidadId: number | null;
  evaluacionId: number | null;
  zonaId: number | null;
  ladoCancha: string | null;
  observacion: string;
  rallyClave?: string | null;
  zonaDestinoId?: number | null;
  ladoDestino?: string | null;
  destinoX?: number | null;
  destinoY?: number | null;
  destinoFuera?: boolean | null;
  precisionDestino?: number | null;
  videoSegundos?: number | null;
}
export interface ScoutAction extends Omit<ActionForm, 'observacion'> {
  puntoId: number | null; rallyClave: string | null; id: number; setId: number; equipo: string; jugador: string | null;
  habilidad: string; evaluacion: string | null; zona: string | null;
  observacion: string | null; activa: boolean; registradaEn: string; modificadaEn: string | null;
}
