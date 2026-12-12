import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-site-footer',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <footer>
      <div class="container row">
        <span class="mono">© {{ year }} PHUOC BUI · TRANSMISSION COMPLETE</span>
        <span class="mono muted">Angular · Play Framework · PostgreSQL · LangGraph · Ollama</span>
      </div>
    </footer>
  `,
  styles: `
    footer { position: relative; z-index: 1; border-top: 1px solid var(--cyan-faint); background: rgba(1, 5, 8, .85); padding: 1.6rem 0; }
    .row { display: flex; flex-wrap: wrap; gap: .6rem 2rem; justify-content: space-between; font-size: .8rem; letter-spacing: .12em; }
    .row span:first-child { color: var(--cyan); }
  `,
})
export class SiteFooter {
  readonly year = new Date().getFullYear();
}
