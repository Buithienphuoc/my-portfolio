import { Pipe, PipeTransform, inject } from '@angular/core';
import { DomSanitizer, SafeHtml } from '@angular/platform-browser';
import DOMPurify from 'dompurify';
import { marked } from 'marked';

/** Renders Markdown from the database to sanitized HTML. */
@Pipe({ name: 'markdown' })
export class MarkdownPipe implements PipeTransform {
  private sanitizer = inject(DomSanitizer);

  transform(md: string | null | undefined): SafeHtml {
    const html = marked.parse(md ?? '', { async: false, gfm: true, breaks: false }) as string;
    const clean = DOMPurify.sanitize(html, { ADD_ATTR: ['target'] });
    return this.sanitizer.bypassSecurityTrustHtml(clean);
  }
}
