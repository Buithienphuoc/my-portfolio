import { ChangeDetectionStrategy, Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { SourceRef } from '../core/models';
import { MarkdownPipe } from '../shared/markdown.pipe';

interface Bubble { role: 'user' | 'bot'; text: string; sources?: SourceRef[]; trace?: string[]; error?: boolean; }

const SUGGESTIONS = [
  'Who is Phuoc?',
  'What did Phuoc research in his thesis?',
  'Phước có kinh nghiệm gì với Spring Boot?',
  'Which projects use LangGraph?',
  'What book about equations did Phuoc read?',
];

/** Floating AI assistant. Answers come from the backend's LangGraph + Ollama RAG pipeline. */
@Component({
  selector: 'app-chat-widget',
  imports: [FormsModule, RouterLink, MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <button class="launcher" (click)="toggle()" [class.on]="open()" [attr.aria-label]="open() ? 'Close assistant' : 'Ask my AI assistant'">
      <span class="ring"></span><span class="core">{{ open() ? '×' : 'AI' }}</span>
    </button>

    @if (open()) {
      <section class="window" role="dialog" aria-label="AI assistant">
        <header>
          <div>
            <div class="title">GRID ASSISTANT</div>
            <div class="sub mono">LangGraph · LangChain · Ollama</div>
          </div>
          <button class="btn small ghost" (click)="reset()" title="New conversation">RESET</button>
        </header>

        <div class="log" #log>
          <div class="msg bot">
            <div class="bubble">Hi! I'm Phuoc's assistant. Ask me anything about his experience, studies or projects, in English or Vietnamese.</div>
          </div>
          @for (m of messages(); track $index) {
            <div class="msg" [class.user]="m.role === 'user'" [class.bot]="m.role === 'bot'">
              <div class="bubble" [class.error]="m.error">
                @if (m.role === 'bot') { <div class="prose" [innerHTML]="m.text | markdown"></div> } @else { {{ m.text }} }
              </div>
              @if (m.sources?.length) {
                <div class="sources">
                  @for (s of m.sources; track s.title) {
                    @if (s.url) { <a [routerLink]="routePath(s.url)" [fragment]="routeFragment(s.url)" class="tag">{{ s.title }}</a> }
                    @else { <span class="tag">{{ s.title }}</span> }
                  }
                </div>
              }
              @if (m.trace?.length) { <div class="trace mono">graph: {{ m.trace!.join(' → ') }}</div> }
            </div>
          }
          @if (busy()) { <div class="msg bot"><div class="bubble thinking"><span></span><span></span><span></span></div></div> }
        </div>

        @if (!messages().length) {
          <div class="suggest">
            @for (s of suggestions; track s) { <button class="tag" (click)="send(s)">{{ s }}</button> }
          </div>
        }

        <form (ngSubmit)="send(draft())">
          <input name="q" [ngModel]="draft()" (ngModelChange)="draft.set($event)" placeholder="Ask about Phuoc…" maxlength="1000"
                 autocomplete="off" [disabled]="busy()" />
          <button class="btn small" type="submit" [disabled]="busy() || !draft().trim()">SEND</button>
        </form>
      </section>
    }
  `,
  styles: `
    :host { position: fixed; right: 1.4rem; bottom: 1.4rem; z-index: 50; }
    .launcher {
      width: 64px; height: 64px; border-radius: 50%; border: none; cursor: pointer; background: var(--void); position: relative;
      box-shadow: var(--glow);
    }
    .ring { position: absolute; inset: 0; border-radius: 50%; border: 2px solid var(--cyan);
      background: conic-gradient(from 0deg, transparent 0 70%, rgba(47,125,255,.7) 85%, transparent 100%); animation: spin 3s linear infinite; }
    .core { position: absolute; inset: 9px; border-radius: 50%; display: grid; place-items: center; border: 2px solid var(--orange);
      background: var(--void); color: var(--orange); font-family: var(--font-display); font-weight: 900; letter-spacing: .1em; box-shadow: var(--glow-orange); }
    @keyframes spin { to { transform: rotate(360deg); } }

    .window {
      position: absolute; right: 0; bottom: 80px; width: min(410px, calc(100vw - 2rem)); height: min(600px, calc(100vh - 140px));
      display: flex; flex-direction: column; background: rgba(2, 10, 14, .97); border: 1px solid var(--cyan-dim);
      box-shadow: 0 0 40px rgba(47, 125, 255, .18);
      clip-path: polygon(16px 0, 100% 0, 100% calc(100% - 16px), calc(100% - 16px) 100%, 0 100%, 0 16px);
      animation: rise .3s ease-out both;
    }
    @keyframes rise { from { opacity: 0; transform: translateY(12px); } }
    header { display: flex; justify-content: space-between; align-items: center; padding: .9rem 1.1rem; border-bottom: 1px solid var(--cyan-faint); }
    .title { font-family: var(--font-display); font-weight: 700; letter-spacing: .2em; color: var(--cyan); text-shadow: var(--glow); font-size: .9rem; }
    .sub { font-size: .7rem; color: var(--muted); }
    .log { flex: 1; overflow-y: auto; padding: 1rem; display: flex; flex-direction: column; gap: .9rem; }
    .msg { display: flex; flex-direction: column; max-width: 92%; }
    .msg.user { align-self: flex-end; align-items: flex-end; }
    .bubble { padding: .65rem .85rem; font-size: .93rem; line-height: 1.55; border: 1px solid var(--cyan-faint); background: rgba(47, 125, 255, .05); }
    .bubble :is(p, ul) { margin: 0 0 .5em; } .bubble :is(p, ul):last-child { margin-bottom: 0; }
    .user .bubble { border-color: var(--orange-dim); background: rgba(255, 154, 46, .08); }
    .bubble.error { border-color: var(--danger); }
    .sources { display: flex; flex-wrap: wrap; gap: .35rem; margin-top: .45rem; }
    .sources .tag { font-size: .66rem; }
    .trace { font-size: .64rem; color: var(--muted); margin-top: .3rem; opacity: .8; }
    .thinking { display: flex; gap: .3rem; }
    .thinking span { width: 7px; height: 7px; background: var(--cyan); box-shadow: var(--glow); animation: pulse 1s infinite; }
    .thinking span:nth-child(2) { animation-delay: .15s; } .thinking span:nth-child(3) { animation-delay: .3s; }
    @keyframes pulse { 50% { opacity: .2; } }
    .suggest { display: flex; flex-wrap: wrap; gap: .4rem; padding: 0 1rem .8rem; }
    .suggest .tag { cursor: pointer; text-transform: none; font-size: .74rem; }
    .suggest .tag:hover { border-color: var(--cyan); color: #fff; }
    form { display: flex; gap: .5rem; padding: .8rem; border-top: 1px solid var(--cyan-faint); }
    form input { padding: .6rem .75rem; }
    @media (max-width: 520px) { :host { right: .8rem; bottom: .8rem; } }
  `,
})
export class ChatWidget {
  private api = inject(ApiService);
  private logEl = viewChild<ElementRef<HTMLElement>>('log');

  readonly suggestions = SUGGESTIONS;
  readonly open = signal(false);
  readonly busy = signal(false);
  readonly draft = signal('');
  readonly messages = signal<Bubble[]>([]);
  private sessionId: string | null = localStorage.getItem('chatSession');

  constructor() {
    if (this.sessionId) {
      this.api.chatHistory(this.sessionId).subscribe({
        next: turns => this.messages.set(turns.map(t => ({ role: t.role === 'USER' ? 'user' : 'bot', text: t.content }))),
        error: () => this.reset(),
      });
    }
  }

  toggle() { this.open.update(o => !o); this.scroll(); }

  reset() {
    this.sessionId = null;
    localStorage.removeItem('chatSession');
    this.messages.set([]);
  }

  send(text: string) {
    const q = text.trim();
    if (!q || this.busy()) return;
    this.messages.update(m => [...m, { role: 'user', text: q }]);
    this.draft.set('');
    this.busy.set(true);
    this.scroll();
    this.api.chat(q, this.sessionId).subscribe({
      next: a => {
        this.sessionId = a.sessionId;
        localStorage.setItem('chatSession', a.sessionId);
        this.messages.update(m => [...m, { role: 'bot', text: a.answer, sources: a.sources, trace: a.trace }]);
        this.busy.set(false);
        this.scroll();
      },
      error: e => {
        const msg = e?.status === 429 ? 'Too many questions in a short time. Please wait a minute.' : 'The assistant is unreachable right now. Please try again later.';
        this.messages.update(m => [...m, { role: 'bot', text: msg, error: true }]);
        this.busy.set(false);
        this.scroll();
      },
    });
  }

  routePath(url: string) { return url.split('#')[0] || '/'; }
  routeFragment(url: string) { return url.includes('#') ? url.split('#')[1] : undefined; }

  private scroll() {
    setTimeout(() => { const el = this.logEl()?.nativeElement; if (el) el.scrollTop = el.scrollHeight; });
  }
}
