import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { toObservable, toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, of, switchMap, tap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { MarkdownPipe } from '../../shared/markdown.pipe';
import { SeoService } from '../../shared/seo.service';

@Component({
  selector: 'app-post-detail',
  imports: [RouterLink, MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="container page narrow">
      <a routerLink="/posts" class="mono back">← /logs</a>
      @if (post(); as p) {
        @if (p === 'missing') { <h1>Log not found</h1> }
        @else {
          <article class="rise">
            <div class="mono muted">{{ p.publishedAt?.slice(0, 10) }} · {{ p.readingMinutes }} min read</div>
            <h1>{{ p.title }}</h1>
            <div class="tags">@for (t of p.tags; track t.slug) { <span class="tag">{{ t.name }}</span> }</div>
            @if (p.coverUrl) { <img class="cover" [src]="p.coverUrl" alt="" /> }
            <div class="trail"></div>
            <div class="prose body" [innerHTML]="p.bodyMd | markdown"></div>
          </article>
        }
      } @else { <div class="loader">Loading log</div> }
    </div>
  `,
  styles: `
    .narrow { max-width: 820px; }
    .back { display: inline-block; margin-bottom: 1.5rem; letter-spacing: .15em; }
    h1 { font-size: clamp(1.6rem, 4vw, 2.4rem); text-transform: none; margin: .5rem 0 1rem; }
    .cover { margin-top: 1.5rem; border: 1px solid var(--cyan-dim); }
    .body { font-size: 1.05rem; }
  `,
})
export class PostDetailPage {
  private api = inject(ApiService);
  private seo = inject(SeoService);
  readonly slug = input.required<string>();
  readonly post = toSignal(toObservable(this.slug).pipe(
    switchMap(s => this.api.post(s).pipe(tap(p => this.seo.set(p.title, p.excerpt)), catchError(() => of('missing' as const)))),
  ));
}
