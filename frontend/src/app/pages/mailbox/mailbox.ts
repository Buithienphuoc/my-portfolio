import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { catchError, of, tap } from 'rxjs';
import { ApiService } from '../../core/api.service';
import { ApiError, NewMessage } from '../../core/models';
import { MarkdownPipe } from '../../shared/markdown.pipe';
import { SeoService } from '../../shared/seo.service';

const EMAIL = /^[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}$/;
const FACEBOOK = /^https?:\/\/(www\.|m\.|web\.)?(facebook\.com|fb\.com|fb\.me)\/.+/i;

@Component({
  selector: 'app-mailbox',
  imports: [FormsModule, MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="container page">
      <div class="layout">
        <section class="rise">
          <div class="mono accent">// OPEN CHANNEL</div>
          @if (page(); as p) {
            <h1>{{ p.title }}</h1>
            <p class="mono muted">{{ p.subtitle }}</p>
            <div class="prose" [innerHTML]="p.bodyMd | markdown"></div>
          }
          <div class="beacon"><span></span><span></span><span></span></div>
        </section>

        <section class="panel rise" style="animation-delay:.15s">
          @if (sent()) {
            <div class="done">
              <div class="check">✓</div>
              <h2>Transmission received</h2>
              <p>Thank you, {{ form.senderName }}! I'll reply to <strong>{{ form.email }}</strong> soon.</p>
              <button class="btn" (click)="again()">Send another</button>
            </div>
          } @else {
            <form (ngSubmit)="submit()" novalidate>
              <div class="row">
                <div class="field">
                  <label for="name">Your name *</label>
                  <input id="name" name="name" [(ngModel)]="form.senderName" maxlength="120" [class.invalid]="errors()['senderName']" />
                  @if (errors()['senderName']; as e) { <span class="error">{{ e }}</span> }
                </div>
                <div class="field">
                  <label for="email">Email *</label>
                  <input id="email" name="email" type="email" [(ngModel)]="form.email" maxlength="255" [class.invalid]="errors()['email']" />
                  @if (errors()['email']; as e) { <span class="error">{{ e }}</span> }
                </div>
              </div>
              <div class="field">
                <label for="fb">Facebook link</label>
                <input id="fb" name="fb" [(ngModel)]="form.facebookUrl" placeholder="https://facebook.com/your.profile" maxlength="300" [class.invalid]="errors()['facebookUrl']" />
                @if (errors()['facebookUrl']; as e) { <span class="error">{{ e }}</span> }
              </div>
              <div class="field">
                <label for="subject">Subject</label>
                <input id="subject" name="subject" [(ngModel)]="form.subject" maxlength="200" />
              </div>
              <div class="field">
                <label for="content">Message *</label>
                <textarea id="content" name="content" [(ngModel)]="form.content" maxlength="5000" rows="7" [class.invalid]="errors()['content']"></textarea>
                <span class="mono muted count">{{ form.content.length }}/5000</span>
                @if (errors()['content']; as e) { <span class="error">{{ e }}</span> }
              </div>
              <!-- honeypot: hidden from people, filled in by bots -->
              <input class="hp" name="website" [(ngModel)]="form.website" tabindex="-1" autocomplete="off" aria-hidden="true" />
              @if (failure()) { <p class="error mono">{{ failure() }}</p> }
              <button class="btn orange" type="submit" [disabled]="busy()">{{ busy() ? 'Transmitting…' : 'Transmit message' }}</button>
            </form>
          }
        </section>
      </div>
    </div>
  `,
  styles: `
    .layout { display: grid; grid-template-columns: 1fr 1.25fr; gap: 3rem; align-items: start; }
    @media (max-width: 900px) { .layout { grid-template-columns: 1fr; } }
    .row { display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; } @media (max-width: 600px) { .row { grid-template-columns: 1fr; } }
    .count { font-size: .72rem; align-self: flex-end; }
    .hp { position: absolute; left: -9999px; width: 1px; height: 1px; opacity: 0; }
    .error { color: var(--danger); }
    .beacon { position: relative; width: 180px; height: 180px; margin: 2.5rem auto 0; }
    .beacon span { position: absolute; inset: 0; border: 2px solid var(--cyan); border-radius: 50%; animation: ping 3s ease-out infinite; opacity: 0; }
    .beacon span:nth-child(2) { animation-delay: 1s; border-color: var(--orange); } .beacon span:nth-child(3) { animation-delay: 2s; }
    @keyframes ping { 0% { transform: scale(.2); opacity: 1; } 100% { transform: scale(1); opacity: 0; } }
    .done { text-align: center; padding: 2rem 0; }
    .check { font-size: 3rem; color: var(--cyan); text-shadow: var(--glow); width: 90px; height: 90px; margin: 0 auto 1rem; border: 2px solid var(--cyan); border-radius: 50%; display: grid; place-items: center; box-shadow: var(--glow); }
  `,
})
export class MailboxPage {
  private api = inject(ApiService);
  private seo = inject(SeoService);
  readonly page = toSignal(this.api.page('mailbox').pipe(tap(p => this.seo.set(p.title, p.metaDescription)), catchError(() => of(null))));

  form: Required<Pick<NewMessage, 'senderName' | 'email' | 'content'>> & { facebookUrl: string; subject: string; website: string } =
    { senderName: '', email: '', facebookUrl: '', subject: '', content: '', website: '' };
  readonly errors = signal<Record<string, string>>({});
  readonly busy = signal(false);
  readonly sent = signal(false);
  readonly failure = signal<string | null>(null);

  private validate(): Record<string, string> {
    const e: Record<string, string> = {};
    if (!this.form.senderName.trim()) e['senderName'] = 'Please tell me your name';
    if (!EMAIL.test(this.form.email.trim())) e['email'] = 'Please enter a valid email address';
    if (this.form.facebookUrl.trim() && !FACEBOOK.test(this.form.facebookUrl.trim())) e['facebookUrl'] = 'Please enter a facebook.com link';
    if (!this.form.content.trim()) e['content'] = 'Please write a message';
    return e;
  }

  submit() {
    const e = this.validate();
    this.errors.set(e);
    this.failure.set(null);
    if (Object.keys(e).length) return;
    this.busy.set(true);
    const f = this.form;
    this.api.sendMessage({
      senderName: f.senderName, email: f.email, content: f.content, website: f.website || undefined,
      facebookUrl: f.facebookUrl.trim() || undefined, subject: f.subject.trim() || undefined,
    }).subscribe({
      next: () => { this.busy.set(false); this.sent.set(true); },
      error: err => {
        this.busy.set(false);
        const body = err?.error as ApiError | undefined;
        if (body?.fields) this.errors.set(body.fields);
        else if (err?.status === 429) this.failure.set('Too many messages from your network. Please try again later.');
        else this.failure.set('Could not send right now. Please try again in a moment.');
      },
    });
  }

  again() {
    this.form = { senderName: this.form.senderName, email: this.form.email, facebookUrl: this.form.facebookUrl, subject: '', content: '', website: '' };
    this.sent.set(false);
  }
}
