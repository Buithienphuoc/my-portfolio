import { Injectable, inject } from '@angular/core';
import { Meta, Title } from '@angular/platform-browser';

@Injectable({ providedIn: 'root' })
export class SeoService {
  private title = inject(Title);
  private meta = inject(Meta);

  set(title: string, description?: string) {
    this.title.setTitle(`${title} · Phuoc Bui`);
    if (description) this.meta.updateTag({ name: 'description', content: description });
  }
}
