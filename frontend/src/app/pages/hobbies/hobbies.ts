import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { catchError, of, tap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { MarkdownPipe } from '../../shared/markdown.pipe';
import { SeoService } from '../../shared/seo.service';

@Component({
  selector: 'app-hobbies',
  imports: [MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './hobbies.html',
  styleUrl: './hobbies.scss',
})
export class HobbiesPage {
  private api = inject(ApiService);
  private seo = inject(SeoService);
  readonly page = toSignal(this.api.page('hobbies').pipe(tap(p => this.seo.set(p.title, p.metaDescription)), catchError(() => of(null))));
  readonly hobbies = toSignal(this.api.hobbies().pipe(catchError(() => of([]))));
}
