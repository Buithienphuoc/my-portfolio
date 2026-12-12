import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { catchError, of } from 'rxjs';
import { ApiService } from '../core/api.service';
import { NavItem } from '../core/models';

const FALLBACK: NavItem[] = [
  { slug: 'home', label: 'Home' }, { slug: 'projects', label: 'Projects' },
  { slug: 'posts', label: 'Logs' }, { slug: 'hobbies', label: 'Hobbies' }, { slug: 'mailbox', label: 'Mailbox' },
];

@Component({
  selector: 'app-site-header',
  imports: [RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header>
      <div class="container bar">
        <a routerLink="/" class="brand" (click)="open.set(false)">
          <span class="disc"></span>
          <span class="name">PHUOC<span class="accent">.</span>BUI</span>
        </a>
        <button class="burger" (click)="open.set(!open())" [attr.aria-expanded]="open()" aria-label="Menu">
          <span></span><span></span><span></span>
        </button>
        <nav [class.open]="open()">
          @for (item of nav(); track item.slug) {
            <a [routerLink]="item.slug === 'home' ? '/' : '/' + item.slug" routerLinkActive="active"
               [routerLinkActiveOptions]="{ exact: item.slug === 'home' }" (click)="open.set(false)">
              {{ item.label }}
            </a>
          }
        </nav>
      </div>
    </header>
  `,
  styles: `
    header {
      position: fixed; top: 0; left: 0; right: 0; z-index: 20;
      background: linear-gradient(180deg, rgba(1, 5, 8, .95), rgba(1, 5, 8, .6));
      backdrop-filter: blur(8px);
      border-bottom: 1px solid var(--cyan-faint);
    }
    header::after {
      content: ''; position: absolute; left: 0; right: 0; bottom: -1px; height: 1px;
      background: linear-gradient(90deg, transparent, var(--cyan), transparent); opacity: .6;
    }
    .bar { display: flex; align-items: center; justify-content: space-between; height: 68px; }
    .brand { display: flex; align-items: center; gap: .7rem; color: var(--text); }
    .brand:hover { text-shadow: none; }
    .disc {
      width: 26px; height: 26px; border-radius: 50%; border: 2px solid var(--cyan); box-shadow: var(--glow), inset var(--glow);
      position: relative;
    }
    .disc::after { content: ''; position: absolute; inset: 5px; border-radius: 50%; border: 2px solid var(--orange); box-shadow: var(--glow-orange); }
    .name { font-family: var(--font-display); font-weight: 900; letter-spacing: .25em; font-size: .95rem; }
    nav { display: flex; gap: .4rem; }
    nav a {
      font-family: var(--font-display); font-size: .74rem; letter-spacing: .22em; text-transform: uppercase;
      color: var(--muted); padding: .55rem .9rem; position: relative;
    }
    nav a::after {
      content: ''; position: absolute; left: .9rem; right: .9rem; bottom: .2rem; height: 2px;
      background: var(--cyan); box-shadow: var(--glow); transform: scaleX(0); transition: transform .25s;
    }
    nav a:hover, nav a.active { color: var(--cyan); }
    nav a.active::after, nav a:hover::after { transform: scaleX(1); }
    .burger { display: none; background: none; border: 1px solid var(--cyan-dim); padding: .5rem; cursor: pointer; }
    .burger span { display: block; width: 20px; height: 2px; background: var(--cyan); margin: 4px 0; box-shadow: var(--glow); }
    @media (max-width: 760px) {
      .burger { display: block; }
      nav {
        position: absolute; top: 68px; left: 0; right: 0; flex-direction: column; padding: 1rem 1.2rem;
        background: rgba(1, 6, 9, .97); border-bottom: 1px solid var(--cyan-dim); display: none;
      }
      nav.open { display: flex; }
    }
  `,
})
export class SiteHeader {
  private api = inject(ApiService);
  readonly open = signal(false);
  readonly nav = toSignal(this.api.navigation().pipe(catchError(() => of(FALLBACK))), { initialValue: FALLBACK });
}
