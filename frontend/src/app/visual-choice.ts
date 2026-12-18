import { Component, computed, input, output, signal, HostListener } from '@angular/core';
import { FormsModule } from '@angular/forms';

export interface VisualOption { value: string | number | null; label: string; detail?: string; disabled?: boolean }

@Component({
  selector: 'app-visual-choice', imports: [FormsModule],
  template: `
    <button type="button" class="choice-trigger" [disabled]="disabled()" (click)="show()" [attr.aria-label]="label() + ': ' + selectedLabel()" [attr.aria-expanded]="opened()" aria-haspopup="dialog">
      <span>{{ selectedLabel() }}</span><b aria-hidden="true">↗</b>
    </button>
    @if(opened()){
      <div class="choice-backdrop" (click)="close()">
        <section class="choice-dialog" role="dialog" aria-modal="true" [attr.aria-label]="label()" (click)="$event.stopPropagation()">
          <header><div><small>SELECCIÓN</small><h2>{{label()}}</h2></div><button type="button" class="choice-close" aria-label="Cerrar selección" (click)="close()">×</button></header>
          @if(options().length > 6){<input class="choice-search" aria-label="Buscar opción" placeholder="Buscar…" [ngModel]="query()" (ngModelChange)="query.set($event);page.set(0)">}
          <div class="choice-options">
            @for(option of visible(); track $index){<button type="button" class="choice-option" [class.selected]="option.value===value()" [disabled]="option.disabled" [attr.aria-pressed]="option.value===value()" (click)="choose(option)"><span class="choice-mark">{{option.value===value()?'✓':'○'}}</span><span><b>{{option.label}}</b>@if(option.detail){<small>{{option.detail}}</small>}</span></button>}
            @empty {<p class="choice-empty">No hay opciones para mostrar.</p>}
          </div>
          @if(filtered().length>pageSize){<nav class="choice-pages" aria-label="Páginas de opciones"><button type="button" [disabled]="page()===0" (click)="page.set(page()-1)">← Anterior</button><span>{{page()+1}} / {{pageCount()}}</span><button type="button" [disabled]="page()+1>=pageCount()" (click)="page.set(page()+1)">Siguiente →</button></nav>}
        </section>
      </div>
    }
  `,
})
export class VisualChoice {
  readonly label = input.required<string>();
  readonly value = input<string | number | null>(null);
  readonly options = input.required<VisualOption[]>();
  readonly disabled = input(false);
  readonly valueChange = output<any>();
  readonly opened = signal(false); readonly page = signal(0); readonly query = signal(''); readonly pageSize = 6;
  private previousFocus?: HTMLElement;
  readonly selectedLabel = computed(() => this.options().find(o => o.value === this.value())?.label ?? 'Elegir');
  readonly filtered = computed(() => { const q=this.query().trim().toLocaleLowerCase(); return this.options().filter(o => !q || (o.label+' '+(o.detail??'')).toLocaleLowerCase().includes(q)); });
  readonly pageCount = computed(() => Math.ceil(this.filtered().length / this.pageSize));
  readonly visible = computed(() => this.filtered().slice(this.page()*this.pageSize,(this.page()+1)*this.pageSize));
  show(){ this.previousFocus=document.activeElement as HTMLElement; this.query.set(''); this.page.set(0); this.opened.set(true); setTimeout(()=>document.querySelector<HTMLElement>('.choice-dialog .choice-close')?.focus()); }
  close(){ this.opened.set(false); this.previousFocus?.focus(); }
  choose(option:VisualOption){ if(!option.disabled){this.valueChange.emit(option.value);this.close();} }
  @HostListener('document:keydown.escape') onEscape(){if(this.opened())this.close();}
  @HostListener('document:keydown.tab', ['$event']) onTab(rawEvent:Event){
    if(!this.opened())return;
    const event=rawEvent as KeyboardEvent;
    const items=Array.from(document.querySelectorAll<HTMLElement>('.choice-dialog button:not(:disabled), .choice-dialog input'));
    if(!items.length)return;
    const index=items.indexOf(document.activeElement as HTMLElement);
    if(event.shiftKey && index<=0){event.preventDefault();items[items.length-1].focus();}
    else if(!event.shiftKey && (index===-1||index===items.length-1)){event.preventDefault();items[0].focus();}
  }
}
