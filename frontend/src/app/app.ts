import { Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { GridBackground } from './layout/grid-background';
import { SiteHeader } from './layout/site-header';
import { SiteFooter } from './layout/site-footer';
import { ChatWidget } from './layout/chat-widget';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, GridBackground, SiteHeader, SiteFooter, ChatWidget],
  template: `
    <app-grid-background />
    <app-site-header />
    <main><router-outlet /></main>
    <app-site-footer />
    <app-chat-widget />
  `,
})
export class App {}
