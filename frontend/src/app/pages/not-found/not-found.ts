import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <div class="container page center">
      <div class="mono accent">ERROR 404</div>
      <h1>Signal lost</h1>
      <p class="muted">This sector of the grid does not exist.</p>
      <a class="btn" routerLink="/">Return home</a>
    </div>
  `,
  styles: `.center { text-align: center; min-height: 70vh; display: flex; flex-direction: column; align-items: center; justify-content: center; }`,
})
export class NotFoundPage {}
