import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Fixed backdrop: a glowing horizon and a perspective grid floor that scrolls toward the viewer. */
@Component({
  selector: 'app-grid-background',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="sky"></div>
    <div class="horizon"></div>
    <div class="floor"><div class="lines"></div></div>
    <div class="scan"></div>
  `,
  styles: `
    :host { position: fixed; inset: 0; z-index: 0; pointer-events: none; overflow: hidden; background: var(--void); }
    .sky {
      position: absolute; inset: 0;
      background:
        radial-gradient(ellipse 70% 40% at 50% 62%, rgba(47, 125, 255, .08), transparent 70%),
        radial-gradient(ellipse 40% 25% at 82% 15%, rgba(255, 154, 46, .03), transparent 70%),
        linear-gradient(180deg, #000102 0%, #020611 60%, #000102 100%);
    }
    .sky::after {               /* faint vertical data rain */
      content: ''; position: absolute; inset: 0;
      background: repeating-linear-gradient(90deg, transparent 0 119px, rgba(47, 125, 255, .035) 119px 120px);
      mask-image: linear-gradient(180deg, #000 0%, transparent 60%);
    }
    .horizon {
      position: absolute; left: -10%; right: -10%; top: 62%; height: 2px;
      background: linear-gradient(90deg, transparent, var(--cyan) 20%, #9cc2ff 50%, var(--cyan) 80%, transparent);
      box-shadow: 0 0 16px 3px rgba(47, 125, 255, .35), 0 0 60px 8px rgba(47, 125, 255, .12);
      opacity: .45;
    }
    .floor { position: absolute; left: -50%; right: -50%; top: 62%; bottom: -10%; perspective: 340px; perspective-origin: 50% 0; }
    .lines {
      position: absolute; inset: 0 0 -100% 0; transform-origin: 50% 0; transform: rotateX(72deg);
      background-image:
        linear-gradient(rgba(47, 125, 255, .22) 1px, transparent 1px),
        linear-gradient(90deg, rgba(47, 125, 255, .22) 1px, transparent 1px);
      background-size: 70px 70px;
      animation: drive 3.2s linear infinite;
      mask-image: linear-gradient(180deg, transparent 0%, #000 8%, #000 55%, transparent 90%);
    }
    @keyframes drive { to { background-position: 0 70px, 0 0; } }
    .scan {
      position: absolute; inset: 0;
      background: repeating-linear-gradient(180deg, rgba(0, 0, 0, .18) 0 1px, transparent 1px 3px);
      opacity: .35;
    }
  `,
})
export class GridBackground {}
