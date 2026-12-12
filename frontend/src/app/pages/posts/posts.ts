import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, tap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { SeoService } from '../../shared/seo.service';

@Component({
  selector: 'app-posts',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="container page">
      @if (page(); as p) {
        <header class="rise">
          <div class="mono accent">// SYSTEM LOGS</div>
          <h1>{{ p.title }}</h1>
          <p class="muted mono">{{ p.subtitle }}</p>
        </header>
      }
      @if (posts(); as list) {
        <div class="list">
          @for (p of list; track p.slug; let i = $index) {
            <a class="panel row rise" [style.animation-delay.ms]="i * 80" [routerLink]="['/posts', p.slug]">
              <div class="date mono">
                <span class="d">{{ p.publishedAt?.slice(8, 10) }}</span>
                <span>{{ p.publishedAt?.slice(0, 7) }}</span>
              </div>
              <div>
                <h3>{{ p.title }}</h3>
                <p class="muted">{{ p.excerpt }}</p>
                <div class="tags">
                  <span class="tag orange">{{ p.readingMinutes }} min read</span>
                  @for (t of p.tags; track t.slug) { <span class="tag">{{ t.name }}</span> }
                </div>
              </div>
            </a>
          } @empty { <p class="muted">No logs yet.</p> }
        </div>
      } @else { <div class="loader">Reading logs</div> }
    </div>
  `,
  styles: `
    header { margin-bottom: 2.5rem; }
    .list { display: grid; gap: 1.2rem; max-width: 900px; }
    .row { display: grid; grid-template-columns: 90px 1fr; gap: 1.5rem; color: var(--text); transition: border-color .2s, transform .2s; }
    .row:hover { border-color: var(--cyan); transform: translateX(6px); text-shadow: none; }
    .date { display: flex; flex-direction: column; align-items: center; justify-content: center; border-right: 1px solid var(--cyan-faint); color: var(--muted); font-size: .8rem; }
    .date .d { font-family: var(--font-display); font-size: 2rem; color: var(--orange); text-shadow: var(--glow-orange); }
    h3 { margin: 0 0 .3rem; } p { margin: 0 0 .8rem; font-size: .95rem; }
    @media (max-width: 600px) { .row { grid-template-columns: 1fr; } .date { flex-direction: row; gap: .6rem; border: none; justify-content: flex-start; } }
  `,
})
export class PostsPage {
  private api = inject(ApiService);
  private seo = inject(SeoService);
  readonly page = toSignal(this.api.page('posts').pipe(tap(p => this.seo.set(p.title, p.metaDescription)), catchError(() => of(null))));
  readonly posts = toSignal(this.api.posts().pipe(catchError(() => of([]))));
}
