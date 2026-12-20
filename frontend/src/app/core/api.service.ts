import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import {
  ChatAnswer, ChatTurn, Hobby, GuestMessage, IndexReport, KnowledgeStatus, NavItem, NewMessage, Page, Post, PostDraft,
  Project, ProjectList, Resume, MessageStatus,
} from './models';

/** The only class that knows the backend's URLs. */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private base = '/api';

  /** Admin bearer token, kept for the browser session only. */
  readonly adminToken = signal<string | null>(sessionStorage.getItem('adminToken'));

  setAdminToken(token: string | null) {
    token ? sessionStorage.setItem('adminToken', token) : sessionStorage.removeItem('adminToken');
    this.adminToken.set(token);
  }

  private get admin() { return { headers: new HttpHeaders({ Authorization: `Bearer ${this.adminToken() ?? ''}` }) }; }

  navigation() { return this.http.get<NavItem[]>(`${this.base}/navigation`); }
  page(slug: string) { return this.http.get<Page>(`${this.base}/pages/${slug}`); }
  resume() { return this.http.get<Resume>(`${this.base}/profile`); }

  projects(category?: string, tag?: string) {
    let params = new HttpParams();
    if (category) params = params.set('category', category);
    if (tag) params = params.set('tag', tag);
    return this.http.get<ProjectList>(`${this.base}/projects`, { params });
  }
  project(slug: string) { return this.http.get<Project>(`${this.base}/projects/${slug}`); }

  posts(tag?: string) { return this.http.get<Post[]>(`${this.base}/posts`, { params: tag ? { tag } : {} }); }
  post(slug: string) { return this.http.get<Post>(`${this.base}/posts/${slug}`); }

  hobbies() { return this.http.get<Hobby[]>(`${this.base}/hobbies`); }

  sendMessage(m: NewMessage) { return this.http.post<{ id: number; message: string }>(`${this.base}/mailbox`, m); }

  chat(message: string, sessionId?: string | null) {
    return this.http.post<ChatAnswer>(`${this.base}/chat`, { message, sessionId: sessionId ?? undefined });
  }
  chatHistory(sessionId: string) { return this.http.get<ChatTurn[]>(`${this.base}/chat/${sessionId}`); }
  chatbotStatus() { return this.http.get<KnowledgeStatus>(`${this.base}/chatbot/status`); }

  // ---- admin
  inbox(status?: MessageStatus) {
    return this.http.get<{ unread: number; messages: GuestMessage[] }>(`${this.base}/admin/mailbox`, { ...this.admin, params: status ? { status } : {} });
  }
  markMessage(id: number, status: MessageStatus) { return this.http.put<void>(`${this.base}/admin/mailbox/${id}`, { status }, this.admin); }
  deleteMessage(id: number) { return this.http.delete<void>(`${this.base}/admin/mailbox/${id}`, this.admin); }
  adminPosts() { return this.http.get<Post[]>(`${this.base}/admin/posts`, this.admin); }
  createPost(d: PostDraft) { return this.http.post<Post>(`${this.base}/admin/posts`, d, this.admin); }
  updatePost(id: number, d: PostDraft) { return this.http.put<Post>(`${this.base}/admin/posts/${id}`, d, this.admin); }
  deletePost(id: number) { return this.http.delete<void>(`${this.base}/admin/posts/${id}`, this.admin); }
  reindex() { return this.http.post<IndexReport>(`${this.base}/admin/chatbot/reindex`, {}, this.admin); }
}
