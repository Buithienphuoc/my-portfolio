import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, switchMap, tap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { Project } from '../../core/models';
import { MarkdownPipe } from '../../shared/markdown.pipe';
import { SeoService } from '../../shared/seo.service';

@Component({
  selector: 'app-project-detail',
  imports: [RouterLink, MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="container page">
      <a routerLink="/projects" class="mono back">← /programs</a>
      @if (project(); as p) {
        @if (p === 'missing') {
          <h1>Program not found</h1>
        } @else {
          <div class="layout">
            <article class="rise">
              <div class="mono accent">{{ p.category }} · {{ p.primaryLanguage }}</div>
              <h1>{{ p.name }}</h1>
              <p class="tagline">{{ p.tagline }}</p>
              <div class="trail"></div>
              <div class="prose" [innerHTML]="p.summaryMd | markdown"></div>
            </article>
            <aside class="rise" style="animation-delay:.15s">
              <div class="panel">
                <dl>
                  <dt class="mono">Repository</dt><dd><a [href]="p.repoUrl" target="_blank" rel="noopener">{{ p.repoFullName }} ↗</a></dd>
                  @if (p.context) { <dt class="mono">Context</dt><dd>{{ p.context }}</dd> }
                  @if (p.periodLabel) { <dt class="mono">Period</dt><dd>{{ p.periodLabel }}</dd> }
                  @if (p.myRole) { <dt class="mono">My role</dt><dd>{{ p.myRole }}</dd> }
                  @if (p.isFork) { <dt class="mono">Note</dt><dd>Forked as a study reference</dd> }
                </dl>
                <a class="btn" [href]="p.repoUrl" target="_blank" rel="noopener">Open on GitHub</a>
              </div>
              @if (p.highlights.length) {
                <div class="panel orange">
                  <h3 class="accent">Highlights</h3>
                  <ul>@for (h of p.highlights; track h) { <li>{{ h }}</li> }</ul>
                </div>
              }
              <div class="panel"><h3>Stack</h3><div class="tags">@for (t of p.tags; track t.slug) { <span class="tag">{{ t.name }}</span> }</div></div>
            </aside>
          </div>
        }
      } @else { <div class="loader">Decompiling</div> }
    </div>
  `,
  styles: `
    .back { display: inline-block; margin-bottom: 1.5rem; letter-spacing: .15em; }
    .layout { display: grid; grid-template-columns: 1fr 340px; gap: 2.5rem; align-items: start; }
    @media (max-width: 900px) { .layout { grid-template-columns: 1fr; } }
    h1 { font-size: clamp(1.7rem, 4vw, 2.6rem); margin: .4rem 0; }
    .tagline { font-family: var(--font-mono); color: var(--cyan-soft); font-size: 1.05rem; }
    aside { display: grid; gap: 1.1rem; position: sticky; top: 90px; }
    dl { margin: 0 0 1.2rem; } dt { font-size: .72rem; letter-spacing: .18em; text-transform: uppercase; color: var(--muted); }
    dd { margin: 0 0 .8rem; } ul { padding-left: 1.1rem; margin: 0; } li { margin-bottom: .5rem; font-size: .93rem; } li::marker { color: var(--orange); }
  `,
})
export class ProjectDetailPage {
  private api = inject(ApiService);
  private seo = inject(SeoService);
  readonly slug = input.required<string>();
  readonly project = toSignal(toObservable(this.slug).pipe(
    switchMap(s => this.api.project(s).pipe(
      tap(p => this.seo.set(p.name, p.tagline)),
      catchError(() => of('missing' as const)))),
  ));
}
