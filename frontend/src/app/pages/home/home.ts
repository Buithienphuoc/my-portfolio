import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { catchError, map, of, tap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { MarkdownPipe } from '../../shared/markdown.pipe';
import { SeoService } from '../../shared/seo.service';

@Component({
  selector: 'app-home',
  imports: [RouterLink, MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './home.html',
  styleUrl: './home.scss',
})
export class HomePage {
  private api = inject(ApiService);
  private seo = inject(SeoService);

  readonly page = toSignal(this.api.page('home').pipe(
    tap(p => this.seo.set('Home', p.metaDescription)), catchError(() => of(null))));
  readonly resume = toSignal(this.api.resume().pipe(catchError(() => of(null))));
  private readonly allProjects = toSignal(this.api.projects().pipe(map(r => r.projects), catchError(() => of([]))), { initialValue: [] });
  readonly featured = computed(() => this.allProjects().filter(p => p.isFeatured));
  readonly posts = toSignal(this.api.posts().pipe(map(p => p.slice(0, 3)), catchError(() => of([]))), { initialValue: [] });

  readonly work = computed(() => this.resume()?.experience.filter(e => e.kind === 'WORK') ?? []);
  readonly other = computed(() => this.resume()?.experience.filter(e => e.kind !== 'WORK') ?? []);
  readonly stats = computed(() => {
    const r = this.resume();
    if (!r) return [];
    const bosch = r.experience.find(e => e.current && e.kind === 'WORK');
    const years = bosch ? Math.floor((Date.now() - new Date(bosch.startDate).getTime()) / (365.25 * 864e5)) : 0;
    return [
      { value: `${years}+`, label: 'Years at Bosch' },
      { value: `${r.education.length}`, label: 'RMIT Degrees' },
      { value: `${this.allProjects().length}`, label: 'Projects' },
      { value: `${r.skills.reduce((n, c) => n + c.skills.length, 0)}`, label: 'Skills' },
    ];
  });
}
