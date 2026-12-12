import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../core/api.service';
import { ApiError, GuestMessage, IndexReport, KnowledgeStatus, MessageStatus, Post, PostDraft } from '../../core/models';
import { MarkdownPipe } from '../../shared/markdown.pipe';

type Tab = 'inbox' | 'posts' | 'assistant';
const EMPTY: PostDraft = { title: '', slug: '', excerpt: '', bodyMd: '', status: 'DRAFT', tags: [] };

/** Owner console: read the mailbox, write posts, re-index the assistant. Protected by the ADMIN_TOKEN. */
@Component({
  selector: 'app-admin',
  imports: [FormsModule, DatePipe, MarkdownPipe],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './admin.html',
  styleUrl: './admin.scss',
})
export class AdminPage {
  private api = inject(ApiService);
  readonly token = this.api.adminToken;
  tokenInput = '';
  readonly tab = signal<Tab>('inbox');
  readonly error = signal<string | null>(null);

  readonly messages = signal<GuestMessage[]>([]);
  readonly unread = signal(0);
  readonly filter = signal<MessageStatus | ''>('');

  readonly posts = signal<Post[]>([]);
  readonly editingId = signal<number | null>(null);
  draft: PostDraft = { ...EMPTY };
  tagsText = '';
  readonly fieldErrors = signal<Record<string, string>>({});
  readonly preview = signal(false);

  readonly status = signal<KnowledgeStatus | null>(null);
  readonly report = signal<IndexReport | null>(null);
  readonly busy = signal(false);

  constructor() { if (this.token()) this.loadAll(); }

  login() {
    this.api.setAdminToken(this.tokenInput.trim());
    this.tokenInput = '';
    this.loadAll();
  }
  logout() { this.api.setAdminToken(null); }

  private fail = (e: { status?: number }) => {
    if (e?.status === 401) { this.api.setAdminToken(null); this.error.set('Wrong admin token.'); }
    else this.error.set('Request failed.');
  };

  loadAll() { this.error.set(null); this.loadInbox(); this.loadPosts(); this.loadStatus(); }

  loadInbox() {
    this.api.inbox(this.filter() || undefined).subscribe({ next: r => { this.messages.set(r.messages); this.unread.set(r.unread); }, error: this.fail });
  }
  mark(m: GuestMessage, s: MessageStatus) { this.api.markMessage(m.id, s).subscribe({ next: () => this.loadInbox(), error: this.fail }); }
  remove(m: GuestMessage) { if (confirm(`Delete the message from ${m.senderName}?`)) this.api.deleteMessage(m.id).subscribe({ next: () => this.loadInbox(), error: this.fail }); }

  loadPosts() { this.api.adminPosts().subscribe({ next: p => this.posts.set(p), error: this.fail }); }
  edit(p: Post) {
    this.editingId.set(p.id);
    this.draft = { title: p.title, slug: p.slug, excerpt: p.excerpt, bodyMd: p.bodyMd ?? '', coverSlug: p.coverSlug, status: p.status, tags: p.tags.map(t => t.slug) };
    this.tagsText = this.draft.tags.join(', ');
    this.fieldErrors.set({});
  }
  newPost() { this.editingId.set(0); this.draft = { ...EMPTY }; this.tagsText = ''; this.fieldErrors.set({}); }
  cancel() { this.editingId.set(null); }
  save() {
    const d: PostDraft = { ...this.draft, slug: this.draft.slug || undefined, tags: this.tagsText.split(',').map(t => t.trim()).filter(Boolean) };
    const id = this.editingId();
    const req = id ? this.api.updatePost(id, d) : this.api.createPost(d);
    this.busy.set(true);
    req.subscribe({
      next: () => { this.busy.set(false); this.editingId.set(null); this.loadPosts(); },
      error: e => { this.busy.set(false); const b = e?.error as ApiError; b?.fields ? this.fieldErrors.set(b.fields) : this.fail(e); },
    });
  }
  removePost(p: Post) { if (confirm(`Delete "${p.title}"?`)) this.api.deletePost(p.id).subscribe({ next: () => this.loadPosts(), error: this.fail }); }

  loadStatus() { this.api.chatbotStatus().subscribe({ next: s => this.status.set(s) }); }
  reindex() {
    this.busy.set(true);
    this.api.reindex().subscribe({
      next: r => { this.report.set(r); this.busy.set(false); this.loadStatus(); },
      error: e => { this.busy.set(false); this.fail(e); },
    });
  }
}
