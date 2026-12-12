import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, tap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { MarkdownPipe } from '../../shared/markdown.pipe';
import { SeoService } from '../../shared/seo.service';

@Component({
  selector: 'app-projects',
  imports: [RouterLink, MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="container page">
      @if (page(); as p) {
        <header class="head rise">
          <div class="mono accent">// DIRECTORY /PROGRAMS</div>
          <h1>{{ p.title }}</h1>
          <p class="muted sub">{{ p.subtitle }}</p>
          <div class="prose" [innerHTML]="p.bodyMd | markdown"></div>
        </header>
      }

      @if (data(); as d) {
        <div class="filters">
          <button class="tag" [class.active]="!category()" (click)="category.set(null)">ALL · {{ d.projects.length }}</button>
          @for (c of d.categories; track c) {
            <button class="tag" [class.active]="category() === c" (click)="category.set(c)">{{ c }}</button>
          }
        </div>
        <div class="grid">
          @for (p of visible(); track p.slug; let i = $index) {
            <a class="panel card rise" [class.orange]="p.isFeatured" [style.animation-delay.ms]="i * 60" [routerLink]="['/projects', p.slug]">
              <div class="top mono">
                <span class="accent">{{ p.category }}</span>
                <span class="muted">{{ p.primaryLanguage }}</span>
              </div>
              <h3>{{ p.name }}</h3>
              <div class="repo mono muted">{{ p.repoFullName }} @if (p.isFork) { <span class="tag">fork</span> }</div>
              <p>{{ p.tagline }}</p>
              @if (p.context) { <div class="ctx mono muted">{{ p.context }}</div> }
              <div class="tags">@for (t of p.tags; track t.slug) { <span class="tag">{{ t.name }}</span> }</div>
              <span class="open mono">ACCESS →</span>
            </a>
          }
        </div>
      } @else {
        <div class="loader">Scanning repositories</div>
      }
    </div>
  `,
  styles: `
    .head { max-width: 760px; margin-bottom: 2.5rem; } .sub { font-family: var(--font-mono); }
    .filters { display: flex; flex-wrap: wrap; gap: .5rem; margin-bottom: 2rem; }
    .filters .tag { cursor: pointer; padding: .4rem .8rem; }
    .filters .tag.active, .filters .tag:hover { background: var(--cyan); color: var(--void); border-color: var(--cyan); box-shadow: var(--glow); }
    .grid { display: grid; gap: 1.3rem; grid-template-columns: repeat(auto-fill, minmax(min(100%, 340px), 1fr)); }
    .card { display: flex; flex-direction: column; gap: .5rem; color: var(--text); transition: transform .25s, border-color .25s; }
    .card:hover { transform: translateY(-5px); border-color: var(--cyan); text-shadow: none; }
    .top { display: flex; justify-content: space-between; font-size: .78rem; letter-spacing: .14em; text-transform: uppercase; }
    h3 { margin: .2rem 0 0; font-size: 1.05rem; }
    .repo { font-size: .78rem; display: flex; gap: .5rem; align-items: center; overflow-wrap: anywhere; }
    p { margin: .3rem 0; font-size: .95rem; flex: 1; }
    .ctx { font-size: .78rem; }
    .open { color: var(--cyan); font-size: .75rem; letter-spacing: .25em; margin-top: .4rem; }
  `,
})
export class ProjectsPage {
  private api = inject(ApiService);
  private seo = inject(SeoService);
  readonly category = signal<string | null>(null);
  readonly page = toSignal(this.api.page('projects').pipe(tap(p => this.seo.set(p.title, p.metaDescription)), catchError(() => of(null))));
  readonly data = toSignal(this.api.projects().pipe(catchError(() => of(null))));
  readonly visible = computed(() => (this.data()?.projects ?? []).filter(p => !this.category() || p.category === this.category()));
}
